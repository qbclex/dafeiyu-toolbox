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
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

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
 *
 * 2026-12 更新（旧聚合接口 gdstudio 返回 521、单靠它搜索/歌词/封面全部失效）：
 *   - 搜索/歌词/封面 改为网易云官方公开接口（cloudsearch/pc、song/lyric、song/detail），
 *     返回结果直接带专辑封面，不再依赖公益聚合；
 *   - 下线的聚合接口不再作为可选音源；现有 3 个可用音源：
 *       Meting 1（api.qijieya.cn，实测返回整首 FLAC）、
 *       Meting 2（api.injahow.cn，整首 320k，部分会员曲只给试听片段）、
 *       长青（175.27.166.236，来自用户提供的 LX 音源脚本，standard/exhigh 整首）。
 *   - 每个 302 源先探测跳转并过滤 `musicrep-ts` 试听片段，避免播放 30 秒试听；
 *   - 自动模式按所选音质挑顺序：无损先 Meting 1（FLAC），标准/高品质先长青，再依次降级。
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
    private const val NETEASE = "https://music.163.com/api"
    private const val CHANGQING_WY = "http://175.27.166.236/wy1/wy.php"

    /**
     * 三个可用音源（都按网易云 songId 取直链）：
     *   m1  Meting 实例一（qijieya，实测返回整首 FLAC）
     *   m2  Meting 实例二（injahow，整首 320k，部分会员曲是试听片段会被过滤）
     *   cq  长青 SVIP（175.27.166.236，标准/高品质整首）
     * 一个挂了自动换下一个，播放出错也会继续往后试。
     */
    data class Source(val code: String, val label: String)

    val SOURCES = listOf(
        Source("m1", "Meting 1"),
        Source("m2", "Meting 2"),
        Source("cq", "长青"),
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

    /** 旧聚合搜索（仅作备用，2026-12 实测 521）。 */
    fun searchUrl(keyword: String, count: Int = 40): String =
        "$BASE?types=search&source=$SOURCE&name=${enc(keyword)}&count=$count&pages=1"

    /** 网易云官方云搜索：一次请求同时拿到歌手、时长、专辑名与封面。 */
    fun cloudSearchUrl(keyword: String, count: Int = 40): String =
        "$NETEASE/cloudsearch/pc?s=${enc(keyword)}&type=1&limit=${count.coerceIn(1, 50)}&offset=0"

    fun neteaseLyricUrl(songId: String): String = "$NETEASE/song/lyric?id=$songId&lv=1&kv=1&tv=-1"

    /** 新版歌词接口：同时返回 lrc（行级）与 yrc（逐字/逐词时间轴） */
    fun neteaseLyricV2Url(songId: String): String =
        "https://interface.music.163.com/api/song/lyric/v1?id=$songId&cp=1&lv=1&kv=1&tv=1&yv=1&ytv=1&yrv=1"

    fun neteaseDetailUrl(songId: String): String = "$NETEASE/song/detail?ids=[$songId]"

    /** 歌手完整简介（含 briefDesc，作为目录内简介的补全）。 */
    fun artistIntroUrl(id: Long): String = "$NETEASE/v1/artist/$id"

    fun parseArtistIntro(json: String): String = runCatching {
        JSONObject(json).optJSONObject("artist")?.optString("briefDesc").orEmpty().trim()
            .replace("中国台湾", "台湾").replace("台湾", "中国台湾")
            .replace("中国香港", "香港").replace("香港", "中国香港")
            .replace("中国澳门", "澳门").replace("澳门", "中国澳门")
    }.getOrDefault("")

    /** 长青 SVIP 直链：level = standard(128k) / exhigh(320k) / lossless(无损)。 */
    fun changqingUrl(urlId: String, level: String): String =
        "$CHANGQING_WY?type=mp3&id=${enc(urlId)}&level=$level"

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

    /** 网易云云搜索返回：result.songs[]（ar / al / dt / id）。 */
    fun parseCloudSearch(json: String): List<Song> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONObject("result")?.optJSONArray("songs") ?: return emptyList()
        val out = ArrayList<Song>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            val id = o.optLong("id", 0L)
            val idText = if (id > 0) id.toString() else o.optString("id")
            val artist = buildString {
                val ar = o.optJSONArray("ar")
                if (ar != null) {
                    for (j in 0 until ar.length()) {
                        val n = ar.optJSONObject(j)?.optString("name").orEmpty().trim()
                        if (n.isNotEmpty()) {
                            if (isNotEmpty()) append("、")
                            append(n)
                        }
                    }
                }
            }
            val al = o.optJSONObject("al")
            val pic = al?.optString("picUrl").orEmpty().let {
                if (it.startsWith("http://")) "https://" + it.substring(7) else it
            }
            out.add(
                Song(
                    rid = id,
                    name = name,
                    artist = artist,
                    album = al?.optString("name").orEmpty(),
                    duration = (o.optLong("dt", 0L) / 1000L).toInt(),
                    pic = pic,
                    urlId = idText,
                    lyricId = idText,
                    picId = al?.optString("picId").orEmpty(),
                ),
            )
        }
        return out
    }

    /**
     * 搜歌：优先网易云官方云搜索（带封面）；失败再退旧聚合接口。
     * 同步阻塞调用，调用方放在 IO 线程。
     */
    fun search(keyword: String, count: Int = 40): List<Song> {
        val kw = keyword.trim()
        if (kw.isEmpty()) return emptyList()
        val fromOfficial = NewsNet.get(cloudSearchUrl(kw, count), readTimeoutMs = 8_000)
            .getOrNull()?.let { parseCloudSearch(it) }.orEmpty()
        if (fromOfficial.isNotEmpty()) return fromOfficial
        return NewsNet.get(searchUrl(kw, count), readTimeoutMs = 8_000)
            .getOrNull()?.let { parseSongs(it) }.orEmpty()
    }

    /**
     * 用 MusicFree 插件搜索（插件自带 search + getMediaSource，是独立音源）。
     * 把插件返回的歌曲转成 Song（urlId = 插件歌曲 id，播放时再交回插件取直链）。
     */
    fun searchMusicFree(keyword: String, count: Int = 40): List<Song> {
        val kw = keyword.trim()
        if (kw.isEmpty()) return emptyList()
        return MusicFreeRuntime.search(kw).take(count).map { mf ->
            Song(
                rid = 0L,
                name = mf.title,
                artist = mf.artist,
                album = mf.album,
                duration = mf.duration,
                pic = mf.artwork,
                urlId = mf.id,
                lyricId = "",
                picId = "",
            )
        }
    }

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

    /** 逐字/逐词时间片：开始时间、持续时长、对应文字（通常一个字一个片，也兼容整词）。 */
    data class LrcWord(val timeMs: Long, val durationMs: Long, val text: String)

    /**
     * 一行歌词。[words] 非空时为逐字歌词（KTV 逐字点亮用），为空时只有行级时间，
     * 此时用 [durationMs]（或下一行开始时间）按字均匀插值做逐字填充。
     */
    data class LrcLine(
        val timeMs: Long,
        val text: String,
        val durationMs: Long = 0L,
        val words: List<LrcWord> = emptyList(),
    )

    private val lrcCache = ConcurrentHashMap<Long, List<LrcLine>>()
    private val picCache = ConcurrentHashMap<Long, String>()

    private val LRC_STAMP = Regex("\\[(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
    private val YRC_LINE = Regex("^\\[(\\d+),(\\d+)](.*)$")
    private val YRC_MARK = Regex("\\((\\d+),(\\d+)(?:,[-\\d]+)?\\)")

    /** 歌词正文里混入的署名/版权行（作词、作曲、编曲、制作人、词版权管理方等），不属于演唱内容。 */
    private val CREDIT_ROLE = "(?:作词|作曲|编曲|编曲人|编曲制作|填词|谱曲|词曲|制作人|联合制作人|音乐制作人|执行制作人|音乐制作|制作公司|制作统筹|制作|监制|总监制|音乐总监|混音|混音师|混音工程师|混音室|母带|母带工程师|母带处理|母带室|录音|录音师|录音工程师|录音棚|录音室|配唱|配唱制作人|人声编辑|人声|音频编辑|后期|后期制作|和声|和声编写|和声演唱|弦乐|弦乐编写|小提琴|中提琴|大提琴|钢琴|吉他|吉他手|贝斯|贝斯手|鼓|鼓手|打击乐|键盘|合成器|口琴|二胡|古筝|笛子|箫|出品人|出品方|出品公司|出品|发行公司|发行|企划|策划|统筹|项目统筹|宣发|宣传|营销|推广|封面设计|封面|设计|视觉|摄影|导演|MV导演|MV|经纪|艺人统筹|词版权管理方|曲版权管理方|版权管理方|词版权|曲版权|版权方|版权|OP|SP|A&R|词|曲)"
    private val CREDIT_PREFIX = Regex("^\\s*" + CREDIT_ROLE + "\\s*[:：]")
    private val CREDIT_BY = Regex(
        "^\\s*(?:produced|written|composed|arranged|mixed|mastered|recorded|lyrics?|music|vocal|guitars?|piano|strings?)\\s*(?:by|:)\\s*",
        RegexOption.IGNORE_CASE,
    )
    private val CREDIT_EXACT = Regex("^\\s*" + CREDIT_ROLE + "\\s*$")
    private val CREDIT_ANY = Regex(CREDIT_ROLE)
    private val CREDIT_NOTE = Regex("^\\s*(?:未经(?:许可|授权)|本歌曲(?:版权|著作权)|版权归).{0,40}$")

    /** 是否是署名/版权类说明行。 */
    fun isCreditText(raw: String): Boolean {
        val t = raw.trim()
        if (t.isEmpty() || t.length > 60) return false
        if (CREDIT_PREFIX.containsMatchIn(t)) return true
        if (CREDIT_BY.containsMatchIn(t)) return true
        if (CREDIT_EXACT.matches(t)) return true
        if (CREDIT_NOTE.containsMatchIn(t)) return true
        // 「视觉设计：…」「营销企划：…」「联合出品：…」等组合署名（冒号前缀里含有职能词）
        val ci = t.indexOfFirst { it == '：' || it == ':' }
        if (ci in 1..10) {
            val pre = t.substring(0, ci).trim()
            if (pre.isNotEmpty() && CREDIT_ANY.containsMatchIn(pre)) return true
        }
        // 「词版权管理方：北京梦织音…」「曲版权管理方：…」等长说明（冒号可能为全角或半角）
        return t.length <= 48 && (t.contains("版权管理方") || t.contains("词版权") || t.contains("曲版权"))
    }

    private fun stripCredits(lines: List<LrcLine>): List<LrcLine> =
        if (lines.none { isCreditText(it.text) }) lines else lines.filterNot { isCreditText(it.text) }

    /** 把歌词行重新拼成标准 LRC 文本（写进音频标签或导出用）。 */
    fun toLrcText(lines: List<LrcLine>): String = lines.joinToString("\n") { l ->
        val ms = l.timeMs.coerceAtLeast(0L)
        val min = ms / 60_000
        val sec = (ms % 60_000) / 1000
        val cs = (ms % 1000) / 10
        "[%02d:%02d.%02d]%s".format(min, sec, cs, l.text)
    }

    /** 解析单行 JSON 歌词（新版接口 lrc 前几行是 {"t":0,"c":[{"tx":"作词: "}...]} 结构）。 */
    private fun parseJsonLrcLine(line: String): LrcLine? {
        return try {
            val o = JSONObject(line)
            val t = o.optLong("t", -1L)
            if (t < 0L) return null
            val c = o.optJSONArray("c") ?: return null
            val sb = StringBuilder()
            for (i in 0 until c.length()) sb.append(c.optJSONObject(i)?.optString("tx").orEmpty())
            val text = sb.toString().trim()
            if (text.isEmpty()) null else LrcLine(t, text)
        } catch (_: Throwable) {
            null
        }
    }

    /** 解析新版接口的逐字歌词 yrc：[行开始,行时长](片开始,片时长,0)字... */
    fun parseYrc(yrcText: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (raw in yrcText.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val m = YRC_LINE.find(line)
            if (m != null) {
                val start = m.groupValues[1].toLongOrNull() ?: continue
                val dur = m.groupValues[2].toLongOrNull() ?: 0L
                val body = m.groupValues[3]
                val marks = YRC_MARK.findAll(body).toList()
                val words = ArrayList<LrcWord>(marks.size)
                for (i in marks.indices) {
                    val mk = marks[i]
                    val ws = mk.groupValues[1].toLongOrNull() ?: continue
                    val wd = mk.groupValues[2].toLongOrNull() ?: 0L
                    val end = if (i + 1 < marks.size) marks[i + 1].range.first else body.length
                    val wt = body.substring(mk.range.last + 1, end)
                    if (wt.isNotEmpty()) words.add(LrcWord(ws, wd, wt))
                }
                if (words.isNotEmpty()) {
                    val text = words.joinToString("") { it.text }.trim()
                    if (text.isNotEmpty() && !isCreditText(text)) out.add(LrcLine(start, text, dur, words))
                }
            } else if (line.startsWith("{")) {
                parseJsonLrcLine(line)?.takeIf { !isCreditText(it.text) }?.let { out.add(it) }
            }
        }
        return out.sortedBy { it.timeMs }
    }

    /** 解析 LRC：兼容标准 [mm:ss.xx] 多时间戳、新版 JSON 行；过滤空行与署名行，按时间排序。 */
    fun parseLrc(lrcText: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        lrcText.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            if (line.startsWith("{")) {
                parseJsonLrcLine(line)?.takeIf { !isCreditText(it.text) }?.let { out.add(it) }
                return@forEach
            }
            val stamps = LRC_STAMP.findAll(line).toList()
            if (stamps.isEmpty()) return@forEach
            val text = line.substring(stamps.last().range.last + 1).trim()
            if (text.isEmpty() || isCreditText(text)) return@forEach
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

    /** 只有行级歌词（没有逐字时间）时，尝试从酷狗 KRC / QQ QRC 补上真实逐字时间轴；失败则原样返回。 */
    private fun withWordFallback(song: Song, base: List<LrcLine>): List<LrcLine> {
        if (base.isEmpty() || base.any { it.words.isNotEmpty() }) return base
        val timed = runCatching { WordLyricSource.fetch(song, base) }.getOrNull()
        return if (!timed.isNullOrEmpty()) timed else base
    }

    /** 取歌词：优先网易云新版歌词接口（带 yrc 逐字时间轴）；没有 yrc 时用酷狗 KRC / QQ QRC 补逐字时间；再退回旧接口与旧聚合接口；失败返回空（不影响播放）。 */
    fun findLyrics(song: Song): List<LrcLine> {
        if (song.rid <= 0L && song.lyricId.isBlank()) return emptyList()
        lrcCache[song.rid]?.let { return it }
        var lines = emptyList<LrcLine>()
        val sid = if (song.rid > 0L) song.rid.toString() else song.lyricId
        // 1) 新版接口：yrc 逐字优先，没有 yrc 时用同行级 lrc
        runCatching {
            NewsNet.get(
                neteaseLyricV2Url(sid),
                headers = mapOf("Referer" to "https://music.163.com/"),
                readTimeoutMs = 8_000,
            ).onSuccess { body ->
                val root = runCatching { JSONObject(body) }.getOrNull()
                val yrcText = root?.optJSONObject("yrc")?.optString("lyric").orEmpty()
                val lrcText = root?.optJSONObject("lrc")?.optString("lyric").orEmpty()
                val fromYrc = if (yrcText.isNotBlank()) parseYrc(yrcText) else emptyList()
                val parsed = if (fromYrc.isNotEmpty()) fromYrc else parseLrc(lrcText)
                if (parsed.isNotEmpty()) lines = withWordFallback(song, parsed)
            }
        }
        if (lines.isNotEmpty()) {
            lrcCache[song.rid] = lines
            return lines
        }
        // 2) 旧官方接口兜底
        NewsNet.get(neteaseLyricUrl(sid), readTimeoutMs = 8_000).onSuccess { body ->
            val text = runCatching {
                JSONObject(body).optJSONObject("lrc")?.optString("lyric").orEmpty()
            }.getOrDefault("")
            val parsed = withWordFallback(song, parseLrc(text))
            if (parsed.isNotEmpty()) lines = parsed
        }
        if (lines.isNotEmpty()) {
            lrcCache[song.rid] = lines
            return lines
        }
        if (song.lyricId.isBlank()) return lines
        // 3) 旧聚合接口兜底
        NewsNet.get(lyricUrl(song.lyricId), readTimeoutMs = 8_000).onSuccess { body ->
            val text = runCatching {
                JSONObject(body).optString("lyric").ifBlank { JSONObject(body).optString("tlyric") }
            }.getOrDefault("")
            val parsed = withWordFallback(song, parseLrc(text))
            if (parsed.isNotEmpty()) {
                lrcCache[song.rid] = parsed
                lines = parsed
            }
        }
        return lines
    }

    /** 已经拉过的封面（最近播放列表用，避免再发一次请求）。 */
    fun cachedCover(rid: Long): String = picCache[rid].orEmpty()

    /** 取封面：搜索结果已带图直接用；缺图时查网易云歌曲详情；最后才退回旧聚合接口。 */
    fun findCover(song: Song): String {
        if (song.pic.isNotBlank()) {
            picCache[song.rid] = song.pic
            return song.pic
        }
        picCache[song.rid]?.let { return it }
        var cover = ""
        val sid = if (song.rid > 0L) song.rid.toString() else song.picId
        if (sid.isNotBlank()) {
            NewsNet.get(neteaseDetailUrl(sid), readTimeoutMs = 8_000).onSuccess { body ->
                val u = runCatching {
                    JSONObject(body).optJSONArray("songs")?.optJSONObject(0)
                        ?.optJSONObject("album")?.optString("picUrl").orEmpty()
                }.getOrDefault("")
                if (u.startsWith("http")) {
                    val fixed = if (u.startsWith("http://")) "https://" + u.substring(7) else u
                    picCache[song.rid] = fixed
                    cover = fixed
                }
            }
        }
        if (cover.isNotBlank() || song.picId.isBlank()) return cover
        NewsNet.get(picUrl(song.picId), readTimeoutMs = 8_000).onSuccess { body ->
            parsePic(body)?.let {
                picCache[song.rid] = it
                cover = it
            }
        }
        return cover
    }

    /**
     * 探测一个会 302 跳转的解析接口：有可用跳转返回最终地址，空壳/报错返回 null。
     * 很多接口对无版权/会员曲会返回 200 空页面或 JSON 错误，直接交给播放器会白等一次报错。
     * 另外网易云对只能试听的会员曲会跳到路径带 `musicrep-ts` 的 30 秒片段（约 480KB），
     * 这类地址一律当作不可用跳过，避免「每首歌只放 29 秒」。
     */
    private fun probeRedirect(
        url: String,
        connectTimeoutMs: Int = 5_000,
        readTimeoutMs: Int = 8_000,
    ): String? {
        var conn: java.net.HttpURLConnection? = null
        return try {
            conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", NewsNet.UA_MOBILE)
                setRequestProperty("Accept", "*/*")
            }
            val code = conn.responseCode
            val loc = conn.getHeaderField("Location")
            if (code !in 300..399 || loc == null || !loc.startsWith("http")) return null
            if (loc.contains("musicrep-ts")) null else loc
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    /** 从最终直链推断实际音质：.flac / 无损 = 999，mp3 高品质 = 320，标准 = 128。 */
    private fun brFromLocation(loc: String): Int {
        val lower = loc.lowercase()
        return when {
            lower.contains(".flac") || lower.contains("level=lossless") || lower.contains("level=hires") -> BR_LOSSLESS
            lower.contains("level=standard") -> BR_STD
            lower.contains("level=exhigh") || lower.contains(".mp3") -> BR_HQ
            else -> 0
        }
    }

    /**
     * 自动模式按所选音质挑音源顺序：
     *   无损   → Meting 1（整首 FLAC）→ 长青（lossless，失败退回 exhigh）→ Meting 2；
     *   其它   → 长青（标准/高品质整首）→ Meting 2 → Meting 1（FLAC 兜底）。
     * 显式选单个音源时只试该源。
     */
    private fun autoOrder(qualityCode: String): List<Source> {
        val codes = if (qualityCode == "flac") listOf("m1", "cq", "m2") else listOf("cq", "m2", "m1")
        return codes.mapNotNull { c -> SOURCES.firstOrNull { it.code == c } }
    }

    /**
     * 解析完整直链：
     *   m1  Meting 1（qijieya）：忽略 br，直接给整首 FLAC；
     *   m2  Meting 2（injahow）：整首 320k，部分会员曲是 30 秒试听会被 probeRedirect 过滤；
     *   cq  长青（175.27.166.236）：standard 128k / exhigh 320k，lossless 有的歌回 FLAC、
     *       有的歌回 exhigh 或试听片段，所以按档位依次尝试，试听片段自动跳到下一档。
     * 返回 (直链, 实际 br, 音源标签)；全空返回 null。
     */
    fun resolve(song: Song, qualityCode: String, only: String = "auto"): Triple<String, Int, String>? {
        val id = song.urlId.ifBlank { if (song.rid > 0L) song.rid.toString() else "" }
        if (id.isBlank()) return null
        if (only == "lx") return resolveLx(id, qualityCode)
        if (only == "mf") return resolveMusicFree(song, qualityCode)
        val order = if (only == "auto") autoOrder(qualityCode) else SOURCES.filter { it.code == only }
        for (src in order) {
            when (src.code) {
                "m1", "m2" -> {
                    val loc = probeRedirect(metingUrl(src.code, id, brOf(qualityCode))) ?: continue
                    return Triple(loc, brFromLocation(loc), src.label)
                }
                "cq" -> {
                    val levels = when (qualityCode) {
                        "flac" -> listOf("lossless", "exhigh")
                        "128k" -> listOf("standard", "exhigh")
                        else -> listOf("exhigh", "standard")
                    }
                    for (level in levels) {
                        val loc = probeRedirect(changqingUrl(id, level)) ?: continue
                        return Triple(loc, brFromLocation(loc), src.label)
                    }
                }
            }
        }
        // 自动模式下，洛雪脚本兜底（用户导入了洛雪音源时）
        if (only == "auto" && LxRuntime.isLoaded()) {
            resolveLx(id, qualityCode)?.let { return it }
        }
        return null
    }

    /**
     * 用洛雪脚本解析播放直链：以网易云 songmid 作为 musicInfo（现有搜索返回的正是网易云 songId），
     * 走脚本的 musicUrl action（source=wy）拿整首直链。失败返回 null。
     */
    private fun resolveLx(id: String, qualityCode: String): Triple<String, Int, String>? {
        val url = LxRuntime.musicUrl("wy", """{"songmid":"$id"}""", qualityCode)
        return if (url != null && url.startsWith("http")) {
            Triple(url, brOf(qualityCode), "洛雪")
        } else null
    }

    /**
     * 用 MusicFree 插件取播放直链：把 Song 还原成插件的 musicItem，交给 getMediaSource。
     * MusicFree 音质档：low(128k) / standard / high(320k) / super(无损)。
     */
    private fun resolveMusicFree(song: Song, qualityCode: String): Triple<String, Int, String>? {
        val id = song.urlId.ifBlank { "" }
        if (id.isBlank()) return null
        val item = JSONObject().apply {
            put("id", id)
            put("title", song.name)
            put("artist", song.artist)
            put("album", song.album)
            put("artwork", song.pic)
            put("duration", song.duration)
        }.toString()
        val mfQuality = when (qualityCode) {
            "flac" -> "super"
            "128k" -> "low"
            else -> "high"
        }
        val url = MusicFreeRuntime.getMediaSource(item, mfQuality)
        return if (url != null && url.startsWith("http")) {
            Triple(url, brOf(qualityCode), "MusicFree")
        } else null
    }

    // ---- 切歌快速解析：短超时 + 并发抢通 + 短时缓存，避免上一首/下一首卡在网络探测 ----
    private val fastResolveExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "music-fast-resolve").apply { isDaemon = true }
    }
    private data class CachedLink(val value: Triple<String, Int, String>, val at: Long)
    private val resolveCache = ConcurrentHashMap<String, CachedLink>()
    private val resolveInFlight = ConcurrentHashMap<String, CompletableFuture<Triple<String, Int, String>?>>()
    private const val RESOLVE_TTL_MS = 5 * 60_000L

    private fun resolveKey(song: Song, qualityCode: String, only: String): String =
        "${song.urlId.ifBlank { if (song.rid > 0L) song.rid.toString() else "" }}|$qualityCode|$only"

    private fun candidates(song: Song, qualityCode: String, only: String): List<Pair<String, String>> {
        val id = song.urlId.ifBlank { if (song.rid > 0L) song.rid.toString() else "" }
        if (id.isBlank()) return emptyList()
        val order = if (only == "auto") autoOrder(qualityCode) else SOURCES.filter { it.code == only }
        val out = mutableListOf<Pair<String, String>>()
        for (src in order) {
            when (src.code) {
                "m1", "m2" -> out += metingUrl(src.code, id, brOf(qualityCode)) to src.label
                "cq" -> {
                    val levels = when (qualityCode) {
                        "flac" -> listOf("lossless", "exhigh")
                        "128k" -> listOf("standard", "exhigh")
                        else -> listOf("exhigh", "standard")
                    }
                    for (level in levels) out += changqingUrl(id, level) to src.label
                }
            }
        }
        return out
    }

    /** 已缓存的直链（5 分钟内有效），切歌/预加载都会先读这里。 */
    fun cachedResolve(
        song: Song,
        qualityCode: String,
        only: String = "auto",
    ): Triple<String, Int, String>? {
        val key = resolveKey(song, qualityCode, only)
        val hit = resolveCache[key] ?: return null
        if (System.currentTimeMillis() - hit.at > RESOLVE_TTL_MS) {
            resolveCache.remove(key, hit)
            return null
        }
        return hit.value
    }

    /** 播放报错换源时清掉旧直链，避免继续命中失效地址。 */
    fun invalidateResolve(song: Song, qualityCode: String, only: String = "auto") {
        resolveCache.remove(resolveKey(song, qualityCode, only))
    }

    /**
     * 切歌专用解析：所有候选地址同时探测，谁先返回可用直链就立刻起播；
     * 单个请求最多等 [connectTimeoutMs] + [readTimeoutMs] 毫秒，全部失败也立即结束。
     */
    fun resolveFast(
        song: Song,
        qualityCode: String,
        only: String = "auto",
        connectTimeoutMs: Int = 2_500,
        readTimeoutMs: Int = 3_500,
    ): Triple<String, Int, String>? {
        cachedResolve(song, qualityCode, only)?.let { return it }
        val key = resolveKey(song, qualityCode, only)
        // 同一首歌正在解析（预载与点击同时触发）时共用一次任务，避免重复探测与互相等待
        resolveInFlight[key]?.let { running ->
            return try {
                running.get(6_000L, TimeUnit.MILLISECONDS)
            } catch (_: Exception) {
                null
            }
        }
        val promise = CompletableFuture<Triple<String, Int, String>?>()
        val existing = resolveInFlight.putIfAbsent(key, promise)
        if (existing != null) {
            return try {
                existing.get(6_000L, TimeUnit.MILLISECONDS)
            } catch (_: Exception) {
                null
            }
        }
        try {
            val list = candidates(song, qualityCode, only)
            if (list.isEmpty()) {
                promise.complete(null)
                return null
            }
            val winner = CompletableFuture<Triple<String, Int, String>>()
            val tasks = list.map { (url, label) ->
                CompletableFuture.runAsync({
                    if (winner.isDone) return@runAsync
                    val loc = probeRedirect(url, connectTimeoutMs, readTimeoutMs)
                    if (loc != null) winner.complete(Triple(loc, brFromLocation(loc), label))
                }, fastResolveExecutor)
            }
            CompletableFuture.allOf(*tasks.toTypedArray()).whenComplete { _, _ -> winner.complete(null) }
            val result = try {
                winner.get(readTimeoutMs + 1_500L, TimeUnit.MILLISECONDS)
            } catch (_: Exception) {
                null
            }
            tasks.forEach { it.cancel(true) }
            if (result != null) {
                resolveCache[key] = CachedLink(result, System.currentTimeMillis())
            }
            promise.complete(result)
            return result
        } catch (t: Throwable) {
            promise.complete(null)
            return null
        } finally {
            resolveInFlight.remove(key, promise)
        }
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
    "热门歌曲", "新歌", "飙升", "抖音 热歌", "华语 经典",
    // 推荐歌单
    "韩语 热歌", "热门 歌曲", "车载 DJ", "伤感 情歌", "粤语 伤感",
    "DJ 热歌", "英文 情歌", "古风", "校园 青春", "英文 治愈",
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
    private const val KEY = "home_board_v5"
    private const val KEY_STAMP = "home_board_at"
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

    /**
     * 拉每个榜单/歌单的前三首（搜索结果自带封面，无需再逐首补图）。
     * 分 4 个一批并发、批间留间隔，空的隔 1.5 秒补搜一次，避免触发风控。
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
        for (kw in lists.filterValues { it.isEmpty() }.keys.toList()) {
            delay(1_500L)
            val again = searchTop(kw)
            if (again.isNotEmpty()) lists[kw] = again
        }
        return lists
    }

    private fun searchTop(keyword: String): List<Song> = search(keyword, 3)
}
}
