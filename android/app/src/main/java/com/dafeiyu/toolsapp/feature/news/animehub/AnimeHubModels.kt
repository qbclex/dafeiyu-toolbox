package com.dafeiyu.toolsapp.feature.news.animehub

import com.dafeiyu.toolsapp.feature.news.OfflineContent
import org.json.JSONArray
import org.json.JSONObject

/**
 * AnimeHub —— `qu`：抓取 animehub.wiki 首页与季度日历页面内嵌的 `__NEXT_DATA__` JSON。
 * 站点无公开 API，按 Next.js 数据块提取条目（标题/链接/封面）。
 */
object AnimeHubKit {
    data class Entry(val title: String, val link: String, val cover: String, val section: String)

    const val TITLE = "AnimeHub"
    const val HOME_URL = "https://www.animehub.wiki/zh"
    const val CALENDAR_URL = "https://www.animehub.wiki/zh/season/calendar"
    const val TAB_HOME = "首页"
    const val TAB_CALENDAR = "新番时间表"
    const val OPEN = "打开"
    const val FAIL = "服务器连接失败"
    const val EMPTY = "暂无数据"
    const val LOADING = "加载中..."

    /** 站点改版/接口不可达时的离线示例番剧表。 */
    fun offline(tab: Int = 0): List<Entry> {
        val names = listOf(
            "夜色下的旅人", "星海食堂", "剑与齿轮", "春日回声",
            "深蓝信号", "山间书房", "疾风球场上",
        )
        val section = if (tab == 0) TAB_HOME else TAB_CALENDAR
        return names.mapIndexed { i, n ->
            Entry(
                title = n,
                link = "https://www.animehub.wiki/zh",
                cover = OfflineContent.PICTURES[i % OfflineContent.PICTURES.size],
                section = section,
            )
        }
    }

    fun extractNextData(html: String): String? {
        val marker = "id=\"__NEXT_DATA__\""
        val at = html.indexOf(marker)
        if (at < 0) return null
        val start = html.indexOf('>', at)
        val end = html.indexOf("</script>", start + 1)
        if (start < 0 || end < 0) return null
        return html.substring(start + 1, end).trim()
    }

    fun parse(html: String, limit: Int = 80): List<Entry> {
        val json = extractNextData(html) ?: return emptyList()
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val out = LinkedHashMap<String, Entry>()
        fun firstString(o: JSONObject, keys: List<String>): String {
            for (k in keys) {
                val v = o.optString(k, "")
                if (v.isNotBlank()) return v
            }
            return ""
        }
        fun walk(value: Any?, section: String) {
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i), section)
                is JSONObject -> {
                    val title = firstString(value, listOf("name_cn", "name", "title", "name_zh", "zh"))
                    val link = firstString(value, listOf("href", "url", "slug", "link"))
                    if (title.isNotBlank() && title.length in 1..80 && link.isNotBlank()) {
                        val full = when {
                            link.startsWith("http") -> link
                            link.startsWith("/") -> "https://www.animehub.wiki" + link
                            else -> "https://www.animehub.wiki/zh/" + link
                        }
                        out.putIfAbsent(
                            title,
                            Entry(title, full, firstString(value, listOf("image", "cover", "img", "coverUrl", "poster")), section),
                        )
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) walk(value.opt(keys.next()), section)
                }
            }
        }
        walk(root, "")
        return out.values.take(limit)
    }
}
