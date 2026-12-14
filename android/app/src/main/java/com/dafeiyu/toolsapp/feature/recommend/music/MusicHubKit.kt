package com.dafeiyu.toolsapp.feature.recommend.music

import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * 音乐：Meting / GDStudio 聚合接口（多源自动降级）。
 *
 * 为什么不用官方源：
 *   - 网易云 `song/media/outer/url`：VIP 曲只回 30 秒试听（就是「每首 29 秒」的根因）；
 *   - 酷我 `antiserver`：VIP 曲回的是 11 秒片段（181KB）；
 *
 * 现在走的是 METING 协议的公益聚合接口 `music-api.gdstudio.xyz`：
 *   搜索  ?types=search&source=netease&name=<关键词>&count=40
 *   直链  ?types=url&source=netease&id=<url_id>&br=128|320|999
 *   歌词  ?types=lyric&source=netease&id=<lyric_id>
 *   封面  ?types=pic&source=netease&id=<pic_id>
 *
 * 它服务端自己持有会员凭证，返回的是**整首**文件的直链（320k 约 6–13MB，
 * 无损 FLAC 更大），不是试听片段；实测 8/8 首热门歌都能拿到完整版。
 * 少数平台独占曲仍可能返回空 URL，这时按 999 → 320 → 128 逐级降级再试。
 */
object MusicHubKit {
    const val TITLE = "音乐"
    const val LOADING = "加载中…"
    const val PLAY = "播放"
    const val PAUSE = "暂停"
    const val PREV = "上一首"
    const val NEXT = "下一首"
    const val CONNECT_FAIL = "暂时没有找到相关歌曲，换个关键词试试"
    const val EMPTY = "暂无数据"
    const val RESOLVING = "正在解析完整音源…"
    const val RESOLVE_FAIL = "这首歌暂时没有可用音源，换一首试试"
    const val PLATFORM_DESC = "多源聚合 · 自动匹配最佳音质"
    const val SEARCH_HINT = "搜歌名 / 歌手"

    private const val BASE = "https://music-api.gdstudio.xyz/api.php"
    private const val SOURCE = "netease"

    /**
     * 三个互不相同的音源（都按网易云 songId 取直链）：
     *   gd  GDStudio 聚合接口，返回 JSON（可判空，优先用）
     *   m1  Meting 实例一（302 直接跳 mp3）
     *   m2  Meting 实例二（302 直接跳 mp3）
     * 一个挂了自动换下一个，播放出错也会继续往后试。
     */
    data class Source(val code: String, val label: String)

    val SOURCES = listOf(
        Source("gd", "聚合A"),
        Source("m1", "源B"),
        Source("m2", "源C"),
    )

    /** 音质档位 → 接口 br 参数（128 标准 / 320 高品质 / 999 无损） */
    private const val BR_STD = 128
    private const val BR_HQ = 320
    private const val BR_LOSSLESS = 999

    val TAG_LABELS = listOf("推荐", "热歌", "新歌", "华语", "欧美", "日语", "韩语", "粤语")

    /** 榜单标签对应的搜索词：公益接口没有官方榜单，用高热关键词近似。 */
    private val TAG_KEYWORDS = listOf(
        "热歌",
        "热门歌曲",
        "新歌",
        "华语流行",
        "欧美 流行",
        "日语 热门",
        "韩语 热门",
        "粤语 经典",
    )

    data class Song(
        val rid: Long,
        val name: String,
        val artist: String,
        val album: String,
        val duration: Int = 0,
        val pic: String = "",
        val urlId: String = "",
        val lyricId: String = "",
        val picId: String = "",
    )

    data class Quality(val code: String, val label: String)

    val QUALITIES = listOf(
        Quality("128k", "标准"),
        Quality("320k", "高品质"),
        Quality("flac", "无损"),
    )

    fun qualityOf(code: String): Quality = QUALITIES.firstOrNull { it.code == code } ?: QUALITIES[1]

    /** 音质代码 → 接口 br 值。 */
    fun brOf(code: String): Int = when (code) {
        "128k" -> BR_STD
        "flac" -> BR_LOSSLESS
        else -> BR_HQ
    }

    /** 无损拿不到时的降级顺序。 */
    fun brChain(code: String): List<Int> = when (code) {
        "flac" -> listOf(BR_LOSSLESS, BR_HQ, BR_STD)
        "128k" -> listOf(BR_STD, BR_HQ)
        else -> listOf(BR_HQ, BR_STD)
    }

    // ------------------------------------------------------------ 请求构造

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    fun searchUrl(keyword: String, count: Int = 40): String =
        "$BASE?types=search&source=$SOURCE&name=${enc(keyword)}&count=$count&pages=1"

    fun songsUrl(pid: Long): String =
        searchUrl(TAG_KEYWORDS.getOrElse(pid.toInt()) { TAG_KEYWORDS[0] })

    fun playUrl(urlId: String, br: Int): String = "$BASE?types=url&source=$SOURCE&id=$urlId&br=$br"

    /** Meting 实例：直接 302 到 mp3，播放器会跟随跳转。 */
    fun metingUrl(code: String, urlId: String, br: Int): String {
        val host = when (code) {
            "m1" -> "https://api.qijieya.cn/meting/"
            else -> "https://api.injahow.cn/meting/"
        }
        return host + "?server=netease&type=url&id=" + urlId + "&br=" + (br * 1000)
    }

    fun lyricUrl(lyricId: String): String = "$BASE?types=lyric&source=$SOURCE&id=$lyricId"

    fun picUrl(picId: String): String = "$BASE?types=pic&source=$SOURCE&id=$picId"

    // ------------------------------------------------------------ 解析

    fun parseSongs(json: String): List<Song> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val out = ArrayList<Song>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            val artist = when (val a: Any? = o.opt("artist")) {
                is JSONArray -> (0 until a.length())
                    .map { a.optString(it) }
                    .filter { it.isNotBlank() }
                    .joinToString("、")
                is String -> a
                else -> ""
            }
            val urlId = o.optString("url_id").ifBlank { o.optString("id") }
            val rid = urlId.toLongOrNull() ?: 0L
            out.add(
                Song(
                    rid = rid,
                    name = name,
                    artist = artist,
                    album = o.optString("album"),
                    duration = o.optInt("duration", 0),
                    picId = o.optString("pic_id"),
                    urlId = urlId,
                    lyricId = o.optString("lyric_id").ifBlank { urlId },
                ),
            )
        }
        return out
    }

    /** types=url 返回 {"url":"https://…","br":320,"size":…}，没有可用链接时 url 为空串。 */
    fun parsePlayUrl(body: String): String? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val url = root.optString("url")
        return if (url.startsWith("http")) url else null
    }

    /** types=pic 返回 {"url":"https://…"}。 */
    fun parsePic(body: String): String? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val url = root.optString("url")
        return if (url.startsWith("http")) url else null
    }

    fun durationText(seconds: Int): String {
        if (seconds <= 0) return ""
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }

    // ------------------------------------------------------------ 歌词

    data class LrcLine(val timeMs: Long, val text: String)

    private val lrcCache = ConcurrentHashMap<Long, List<LrcLine>>()
    private val picCache = ConcurrentHashMap<Long, String>()

    private val LRC_STAMP = Regex("\\[(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")

    /** 解析 LRC：保留同一行的多时间戳，过滤空行，按时间排序。 */
    fun parseLrc(lrcText: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        lrcText.lineSequence().forEach { line ->
            val stamps = LRC_STAMP.findAll(line).toList()
            if (stamps.isEmpty()) return@forEach
            val text = line.substring(stamps.last().range.last + 1).trim()
            if (text.isEmpty()) return@forEach
            stamps.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = m.groupValues[2].toLongOrNull() ?: return@forEach
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.toLong()
                }
                out.add(LrcLine(min * 60_000 + sec * 1000 + ms, text))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    /** 取歌词：走公益接口的 lyric_id，失败返回空（不影响播放）。 */
    fun findLyrics(song: Song): List<LrcLine> {
        if (song.lyricId.isBlank()) return emptyList()
        lrcCache[song.rid]?.let { return it }
        var lines = emptyList<LrcLine>()
        NewsNet.get(lyricUrl(song.lyricId)).onSuccess { body ->
            val text = runCatching {
                JSONObject(body).optString("lyric").ifBlank { JSONObject(body).optString("tlyric") }
            }.getOrDefault("")
            val parsed = parseLrc(text)
            if (parsed.isNotEmpty()) {
                lrcCache[song.rid] = parsed
                lines = parsed
            }
        }
        return lines
    }

    /** 已经拉过的封面（最近播放列表用，避免再发一次请求）。 */
    fun cachedCover(rid: Long): String = picCache[rid].orEmpty()

    /** 取封面：走 pic_id，列表里不预拉（40 首 = 40 次请求），只在播放时取一次。 */
    fun findCover(song: Song): String {
        if (song.picId.isBlank()) return ""
        picCache[song.rid]?.let { return it }
        var cover = ""
        NewsNet.get(picUrl(song.picId)).onSuccess { body ->
            parsePic(body)?.let {
                picCache[song.rid] = it
                cover = it
            }
        }
        return cover
    }

    /**
     * 解析完整直链：先按音质档位降级试「聚合A」，再退到两个 Meting 实例。
     * 返回 (直链, 实际 br, 音源标签)；全空则返回 null。
     */
    fun resolve(song: Song, qualityCode: String, only: String = "auto"): Triple<String, Int, String>? {
        if (song.urlId.isBlank()) return null
        val order = if (only == "auto") SOURCES else SOURCES.filter { it.code == only }
        for (src in order) {
            if (src.code == "gd") {
                for (br in brChain(qualityCode)) {
                    val body = NewsNet.get(playUrl(song.urlId, br), readTimeoutMs = 25_000)
                        .getOrNull() ?: continue
                    val url = parsePlayUrl(body)
                    if (url != null) return Triple(url, br, src.label)
                }
            } else {
                // 302 源无法预判有没有货，交给播放器；播不出来会继续走下一个源
                return Triple(metingUrl(src.code, song.urlId, brOf(qualityCode)), brOf(qualityCode), src.label)
            }
        }
        return null
    }

    /** 播放失败后要换的下一个音源；没有则 null。 */
    fun nextSource(current: String): Source? {
        val i = SOURCES.indexOfFirst { it.label == current }
        return SOURCES.getOrNull(i + 1)
    }

    fun brLabel(br: Int): String = when {
        br >= BR_LOSSLESS -> "无损"
        br >= BR_HQ -> "320k"
        else -> "128k"
    }

// ---------------------------------------------------------------- 首页数据

/**
 * 首页榜单 / 推荐歌单用的搜索词。
 * 首页与启动预热共用同一份，保证缓存键一致（缓存 map 的 key 就是这里的搜索词）。
 */
val HOME_KEYWORDS = listOf(
    // 排行榜
    "热门歌曲", "飙升", "新歌", "抖音 热歌", "华语 经典",
    // 推荐歌单
    "伤感 情歌", "校园 青春", "华语 青春", "K-POP 热门", "英文 放松", "粤语 经典",
)

/** 一首歌的 JSON 往返（首页缓存用，字段与最近播放一致）。 */
private fun songToJson(s: Song): JSONObject = JSONObject().apply {
    put("id", s.rid)
    put("name", s.name)
    put("artist", s.artist)
    put("album", s.album)
    put("duration", s.duration)
    put("pic", s.pic)
    put("urlId", s.urlId)
    put("lyricId", s.lyricId)
    put("picId", s.picId)
}

private fun songFromJson(o: JSONObject): Song {
    val id = o.optString("id")
    return Song(
        rid = id.toLongOrNull() ?: 0L,
        name = o.optString("name"),
        artist = o.optString("artist"),
        album = o.optString("album"),
        duration = o.optInt("duration", 0),
        pic = o.optString("pic"),
        urlId = o.optString("urlId").ifBlank { id },
        lyricId = o.optString("lyricId").ifBlank { id },
        picId = o.optString("picId"),
    )
}

/**
 * 首页榜单缓存：进工具时先用本地这份立刻画出榜单名次与封面，
 * 后台再刷新；首次运行才会短暂等待。
 */
object HomeCache {
    private const val PREFS = "music_hub"
    private const val KEY = "home_board_v1"
    private const val KEY_STAMP = "home_board_at"
    private const val KEY_COVER = "cover_"      // cover_<picId> = 封面直链
    private const val FRESH_MS = 30 * 60_000L   // 30 分钟内不必重拉
    private const val RETRY_MS = 10 * 60_000L   // 缺封面的重试间隔

    fun load(context: android.content.Context): Map<String, List<Song>> {
        val raw = context.getSharedPreferences(PREFS, 0).getString(KEY, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            root.keys().asSequence().associateWith { kw ->
                val arr = root.optJSONArray(kw) ?: JSONArray()
                (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { songFromJson(it) }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun savedAt(context: android.content.Context): Long =
        context.getSharedPreferences(PREFS, 0).getLong(KEY_STAMP, 0L)

    /**
     * 是否需要重新拉一遍首页榜单：
     * - 没缓存 → 是；
     * - 超过 30 分钟 → 是；
     * - 有榜单首曲没有封面 → 10 分钟后重试（封面接口会限流，别每次进工具都打）。
     */
    fun needsRefresh(context: android.content.Context): Boolean {
        val board = load(context)
        if (board.isEmpty()) return true
        val age = System.currentTimeMillis() - savedAt(context)
        if (age > FRESH_MS) return true
        val missing = board.values.any { it.firstOrNull()?.pic.isNullOrBlank() }
        return missing && age > RETRY_MS
    }

    fun save(context: android.content.Context, tops: Map<String, List<Song>>) {
        val root = JSONObject()
        tops.forEach { (kw, list) ->
            val arr = JSONArray()
            list.take(3).forEach { arr.put(songToJson(it)) }
            root.put(kw, arr)
        }
        context.getSharedPreferences(PREFS, 0).edit()
            .putString(KEY, root.toString())
            .putLong(KEY_STAMP, System.currentTimeMillis())
            .apply()
    }

    private fun coverKey(picId: String) = KEY_COVER + picId

    private fun cachedCover(context: android.content.Context, picId: String): String {
        if (picId.isBlank()) return ""
        return context.getSharedPreferences(PREFS, 0).getString(coverKey(picId), "").orEmpty()
    }

    /** 封面直链按 picId 长期记住，刷新时能省掉一半接口调用。 */
    private fun rememberCover(context: android.content.Context, picId: String, url: String) {
        if (picId.isBlank() || url.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS, 0)
        val editor = prefs.edit().putString(coverKey(picId), url)
        val old = prefs.all.keys.filter { it.startsWith(KEY_COVER) }
        if (old.size > 120) old.take(old.size - 100).forEach { editor.remove(it) }
        editor.apply()
    }

    /**
     * 拉每个榜单/歌单的前三首，并给首曲补上封面直链。
     *
     * 聚合接口按 IP 限流：11 个搜索一次性并发会有几个直接返回空/1015，
     * 所以按 4 个一批、批间留间隔；空的再补搜一次。
     * 封面同理（`types=pic` 更容易触发），串行 + 1.5 秒间隔最稳。
     */
    suspend fun refresh(context: android.content.Context, keywords: List<String>): Map<String, List<Song>> {
        val lists = LinkedHashMap<String, List<Song>>()
        for (batch in keywords.chunked(4)) {
            val part = coroutineScope {
                batch.map { kw -> async(Dispatchers.IO) { kw to searchTop(kw) } }.awaitAll()
            }
            part.forEach { (kw, list) -> lists[kw] = list }
            delay(700L)
        }
        // 空榜补搜：限流是短时窗口，隔几秒通常会恢复
        for (kw in lists.filterValues { it.isEmpty() }.keys.toList()) {
            delay(1_500L)
            val again = searchTop(kw)
            if (again.isNotEmpty()) lists[kw] = again
        }

        val picIds = lists.values.mapNotNull { it.firstOrNull()?.picId?.takeIf(String::isNotBlank) }
            .distinct()
        val covers = HashMap<String, String>()
        picIds.forEach { id ->
            val hit = cachedCover(context, id)
            if (hit.isNotBlank()) covers[id] = hit
        }
        for (id in picIds) {
            if (covers.containsKey(id)) continue
            val url = fetchCover(id)
            if (url.isNotBlank()) {
                covers[id] = url
                rememberCover(context, id, url)
            }
            delay(1_500L)
        }

        return lists.mapValues { (_, list) ->
            list.mapIndexed { i, s -> if (i == 0) s.copy(pic = covers[s.picId].orEmpty()) else s }
        }
    }

    private fun searchTop(keyword: String): List<Song> =
        NewsNet.get(searchUrl(keyword, 3), readTimeoutMs = 20_000)
            .getOrNull()?.let { parseSongs(it) }.orEmpty()

    private suspend fun fetchCover(picId: String): String {
        repeat(3) { attempt ->
            val url = NewsNet.get(picUrl(picId), readTimeoutMs = 12_000)
                .getOrNull()?.let { parsePic(it) }.orEmpty()
            if (url.isNotBlank()) return url
            delay(6_000L * (attempt + 1))
        }
        return ""
    }
}
}
