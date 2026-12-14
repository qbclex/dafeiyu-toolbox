package com.dafeiyu.toolsapp.feature.parse

import org.json.JSONObject

/**
 * 解析工具：BiliParse 使用 APK 中保留的公开接口
 * （x/web-interface/view + x/player/playurl，fnval=4048 取 DASH）；
 * 解析1–11 / 抖音解析 的接口未保留，提供直链识别与页面 mp4 提取兜底。
 */
object ParseKit {
    const val VIEW_URL = "https://api.bilibili.com/x/web-interface/view?bvid="
    const val PLAY_URL = "https://api.bilibili.com/x/player/playurl?bvid=%s&cid=%s&fnval=4048&fnver=0&fourk=1"

    const val INPUT_LABEL = "视频链接"
    const val INPUT_HINT = "粘贴分享链接或视频地址"
    const val START = "开始解析"
    const val COPY = "复制直链"
    const val OPEN = "打开视频"
    const val FETCHING = "正在获取视频地址..."
    const val NOT_FOUND = "未找到视频地址"
    const val BAD_LINK = "视频地址不可用，请更换线路或源"
    const val EMPTY = "请先粘贴视频链接"
    const val COPIED = "已复制直链"

    data class Video(
        val title: String,
        val author: String,
        val cover: String,
        val desc: String,
        val durationSec: Int,
        val cid: Long,
        val playUrl: String,
        val audioUrl: String,
    )

    private val bvidRegex = Regex("""BV[0-9A-Za-z]{10}""")
    private val mp4Regex = Regex("""https?://[^"'\s\\]+?\.mp4[^"'\s\\]*""")

    fun bvidOf(text: String): String? = bvidRegex.find(text)?.value

    fun durationText(seconds: Int): String {
        if (seconds <= 0) return ""
        val h = seconds / 3600
        val m = seconds % 3600 / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    fun parseView(json: String): Video? = runCatching {
        val root = JSONObject(json)
        if (root.optInt("code", -1) != 0) return null
        val data = root.optJSONObject("data") ?: return null
        val owner = data.optJSONObject("owner")
        Video(
            title = data.optString("title"),
            author = owner?.optString("name").orEmpty(),
            cover = data.optString("pic"),
            desc = data.optString("desc"),
            durationSec = data.optInt("duration"),
            cid = data.optLong("cid"),
            playUrl = "",
            audioUrl = "",
        )
    }.getOrNull()

    /** DASH 优先取首条视频/音频 baseUrl；老接口回退 durl[0]。 */
    fun parsePlay(json: String): Pair<String, String> = runCatching {
        val root = JSONObject(json)
        if (root.optInt("code", -1) != 0) return "" to ""
        val dash = root.optJSONObject("data")?.optJSONObject("dash")
        val video = dash?.optJSONArray("video")?.optJSONObject(0)?.optString("baseUrl").orEmpty()
        val audio = dash?.optJSONArray("audio")?.optJSONObject(0)?.optString("baseUrl").orEmpty()
        if (video.isNotBlank()) return video to audio
        val durl = root.optJSONObject("data")?.optJSONArray("durl")?.optJSONObject(0)?.optString("url").orEmpty()
        durl to ""
    }.getOrDefault("" to "")

    fun playUrl(bvid: String, cid: Long): String = PLAY_URL.format(bvid, cid)

    fun directFromHtml(html: String): String? = mp4Regex.find(html)?.value

    suspend fun parseBili(link: String): Result<Video> = runCatching {
        val bvid = bvidOf(link) ?: error(BAD_LINK)
        val view = httpGet(VIEW_URL + bvid) ?: error(NOT_FOUND)
        val base = parseView(view) ?: error(NOT_FOUND)
        val playJson = httpGet(playUrl(bvid, base.cid))
        val (video, audio) = if (playJson != null) parsePlay(playJson) else "" to ""
        if (video.isBlank()) error(BAD_LINK)
        base.copy(playUrl = video, audioUrl = audio)
    }

    suspend fun parseGeneric(link: String): Result<Video> = runCatching {
        val direct = if (link.endsWith(".mp4", true)) link else {
            val html = httpGet(link) ?: error(NOT_FOUND)
            directFromHtml(html) ?: error(NOT_FOUND)
        }
        Video(
            title = link.substringAfterLast('/').substringBefore('?').ifBlank { "视频" },
            author = "",
            cover = "",
            desc = "",
            durationSec = 0,
            cid = 0L,
            playUrl = direct,
            audioUrl = "",
        )
    }

    private suspend fun httpGet(url: String): String? =
        com.dafeiyu.toolsapp.feature.news.NewsNet
            .get(url, userAgent = com.dafeiyu.toolsapp.feature.news.NewsNet.UA_MOBILE)
            .getOrNull()
}
