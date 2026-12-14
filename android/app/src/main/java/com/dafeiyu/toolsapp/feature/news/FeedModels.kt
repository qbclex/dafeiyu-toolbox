package com.dafeiyu.toolsapp.feature.news

import org.json.JSONArray
import org.json.JSONObject

/** 组 I 共用：信息流条目与通用 JSON 提取。 */
data class FeedRow(
    val title: String,
    val summary: String = "",
    val body: String = "",
    val source: String = "",
    val time: String = "",
    val link: String = "",
)

object FeedParse {
    private val titleKeys = listOf("title", "name", "headline", "topic", "word")
    private val summaryKeys = listOf("summary", "desc", "description", "digest", "abstract")
    private val bodyKeys = listOf("body", "content", "text", "article")
    private val sourceKeys = listOf("source", "author", "media", "from", "site")
    private val timeKeys = listOf("time", "date", "publishTime", "createTime", "updated")
    private val linkKeys = listOf("url", "link", "href")

    private fun first(o: JSONObject, keys: List<String>): String {
        for (k in keys) {
            val v = o.optString(k, "")
            if (v.isNotBlank()) return v.trim()
        }
        return ""
    }

    fun generic(payload: String, limit: Int = 60): List<FeedRow> {
        val root = runCatching { JSONObject(payload) }.getOrNull()
        val array = runCatching { JSONArray(payload) }.getOrNull()
        val out = LinkedHashMap<String, FeedRow>()
        fun walk(value: Any?) {
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
                is JSONObject -> {
                    val title = first(value, titleKeys)
                    if (title.length in 2..120) {
                        out.putIfAbsent(
                            title,
                            FeedRow(
                                title = title,
                                summary = first(value, summaryKeys).take(300),
                                body = first(value, bodyKeys).take(4000),
                                source = first(value, sourceKeys).take(60),
                                time = first(value, timeKeys).take(40),
                                link = first(value, linkKeys),
                            ),
                        )
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) walk(value.opt(keys.next()))
                }
            }
        }
        if (array != null) walk(array) else if (root != null) walk(root)
        return out.values.take(limit)
    }

    /** 无标题条目的摘要兜底：取首个非空摘要/正文文本。 */
    fun summaryOnly(payload: String): String {
        val root = runCatching { JSONObject(payload) }.getOrNull()
        val array = runCatching { JSONArray(payload) }.getOrNull()
        if (root == null && array == null) return ""
        var found = ""
        fun walk(value: Any?) {
            if (found.isNotBlank()) return
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
                is JSONObject -> {
                    found = first(value, summaryKeys).ifBlank { first(value, bodyKeys) }.take(300)
                    if (found.isBlank()) {
                        val keys = value.keys()
                        while (keys.hasNext()) walk(value.opt(keys.next()))
                    }
                }
            }
        }
        if (array != null) walk(array) else walk(root)
        return found
    }

    private val anchor = Regex("""<a\s[^>]*href\s*=\s*["']([^"']+)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
    private val tag = Regex("<[^>]+>")

    fun stripTags(html: String): String = html
        .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
        .replace(tag, " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** 站点首页锚点提取：按标题去重，过滤过短与导航类链接。 */
    fun anchors(html: String, base: String, limit: Int = 60): List<FeedRow> {
        val out = LinkedHashMap<String, FeedRow>()
        for (m in anchor.findAll(html)) {
            val href = m.groupValues[1].trim()
            val title = stripTags(m.groupValues[2])
            if (title.length < 6 || title.length > 120) continue
            if (listOf("登录", "注册", "首页", "更多", "下载", "关于").any { title == it }) continue
            val link = when {
                href.startsWith("http") -> href
                href.startsWith("/") -> base.trimEnd('/') + href
                href.isBlank() || href.startsWith("#") || href.startsWith("javascript") -> continue
                else -> base.trimEnd('/') + "/" + href
            }
            out.putIfAbsent(title, FeedRow(title = title, link = link, source = base))
            if (out.size >= limit) break
        }
        return out.values.toList()
    }
}
