package com.dafeiyu.toolsapp.feature.find.highway

/**
 * 高速路况 —— `qy4.q` 屏 + `sy4` 分区，数据来自 guoqiangai.com 页面抓取。
 * 目录锚点 `/road/…`、`/point/…`；路况卡片 class `traffic-card category-…`，
 * 文本区 `traffic-text`，时间在 `traffic-meta time`。
 */

data class HighwayLink(
    val id: String,
    val path: String,
    val title: String,
    val isPoint: Boolean,
)

data class TrafficCard(
    val category: String,
    val time: String,
    val text: String,
)

object HighwayKit {
    const val BASE = "https://guoqiangai.com"
    const val TITLE = "高速路况"
    const val OVERVIEW = "概览"
    const val PROVINCES = "各省高速"
    const val NATIONAL = "国家高速"
    const val TOLLS = "收费站"
    const val AREAS = "服务区"
    const val SEARCH_HINT = "搜索高速、收费站、服务区或路况"
    const val DIRECTORY = "高速目录"
    const val EMPTY_DIRECTORY = "暂无目录数据"
    const val RETRY = "点击刷新重试"
    const val NO_DATA = "暂无高速路况数据"
    const val NO_IMPORTANT = "暂无重要播报，可搜索具体高速或站点"
    const val RELATED = "相关高速与站点"
    const val SOURCE_NOTE = "数据来源于 guoqiangai.com，可能存在延迟或缺失，仅供出行参考。"
    const val LOAD_FAIL = "高速路况数据加载失败"
    const val FETCH_FAIL = "无法获取高速路况数据"
    const val COUNT_SUFFIX = " 条"
    const val PAGE_PREFIX = "第 "
    const val PAGE_SUFFIX = " 页"
    const val ROAD_PREFIX = "收费站资料与近48小时路况"
    const val POINT_PREFIX = "服务区资料与近48小时路况"
    const val NATIONAL_SUBTITLE = "国家高速 · 按近24小时路况数量浏览"
    const val PROVINCE_SUBTITLE = "按省份进入当地高速和最新路况"

    /** 卡片 class 后缀 → 中文标签；`recovery` 为恢复信息。 */
    val cardCategories: Map<String, String> = linkedMapOf(
        "accident" to "事故",
        "construction" to "施工",
        "traffic_delay" to "拥堵",
        "traffic_control" to "管制",
        "recovery" to "恢复",
        "other" to "其他",
    )

    val filters: List<String> = listOf("事故", "施工", "拥堵", "管制", "封闭")

    fun searchUrl(query: String): String =
        "$BASE/search?q=" + java.net.URLEncoder.encode(query.trim(), "UTF-8")

    fun absolute(path: String): String =
        if (path.startsWith("http")) path else BASE + path

    fun parseLinks(html: String, pointOnly: Boolean? = null): List<HighwayLink> {
        val pattern = Regex("<a\\b[^>]*href=\"(/(?:road|point)/[^\"]+)\"[^>]*>([\\s\\S]*?)</a>", RegexOption.IGNORE_CASE)
        val seen = LinkedHashSet<String>()
        return pattern.findAll(html).mapNotNull { match ->
            val path = match.groupValues[1]
            val isPoint = path.startsWith("/point/")
            if (pointOnly != null && pointOnly != isPoint) return@mapNotNull null
            if (!seen.add(path)) return@mapNotNull null
            val title = clean(match.groupValues[2])
            if (title.isBlank()) return@mapNotNull null
            HighwayLink(id = path.substringAfterLast('/'), path = path, title = title, isPoint = isPoint)
        }.toList()
    }

    fun parseCards(html: String): List<TrafficCard> {
        val pattern = Regex(
            "<article class=\"traffic-card category-([a-z_]+)\">[\\s\\S]*?" +
                "<span class=\"category\">([\\s\\S]*?)</span>[\\s\\S]*?<time>([\\s\\S]*?)</time>" +
                "[\\s\\S]*?<div class=\"traffic-text\">([\\s\\S]*?)</div>",
            RegexOption.IGNORE_CASE,
        )
        return pattern.findAll(html).map { match ->
            TrafficCard(
                category = cardCategories[match.groupValues[1]] ?: clean(match.groupValues[2]),
                time = clean(match.groupValues[3]),
                text = clean(match.groupValues[4]),
            )
        }.toList()
    }

    fun filterCards(cards: List<TrafficCard>, keyword: String, category: String?): List<TrafficCard> {
        val q = keyword.trim()
        return cards.filter { card ->
            (category == null || card.category == category) &&
                (q.isEmpty() || card.text.contains(q) || card.category.contains(q))
        }
    }

    fun sectionOf(html: String, id: String): String {
        val start = html.indexOf("id=\"$id\"")
        if (start < 0) return ""
        val next = html.indexOf("id=\"", start + 5)
        return html.substring(start, if (next > start) next else html.length)
    }

    fun countText(raw: String): String = raw

    private fun clean(html: String): String = html
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("\\s+"), " ")
        .trim()
}
