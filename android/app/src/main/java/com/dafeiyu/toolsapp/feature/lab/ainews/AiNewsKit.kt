package com.dafeiyu.toolsapp.feature.lab.ainews

import org.json.JSONObject

/**
 * AI 时讯（ke 证据：aihot.virxact.com mode=all，items[] 字段
 * id/title/url/source/publishedAt/summary/category/score）。
 * 热点与最新共用同一接口，最新页按 category 分栏（未分类兜底）。
 */
object AiNewsKit {
    const val TITLE_HOT = "AI热点新闻"
    const val TITLE_LATEST = "AI最新时讯"
    // 旧接口 aihot.virxact.com/api/public/items 已于 2026-10-31 停服，官方迁移到 v1
    const val URL = "https://aihot.news/api/v1/items?mode=all"
    const val ALL = "全部"
    const val UNCATEGORIZED = "未分类"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val REFRESH = "刷新"
    const val UA = "Mozilla/5.0 (Linux; Android 14; SM-G991B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    val HEADERS = mapOf(
        "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,image/apng,*/*;q=0.8",
        "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
        "Cache-Control" to "no-cache",
    )

    data class Item(
        val score: Int,
        val id: String,
        val title: String,
        val url: String,
        val source: String,
        val publishedAt: String,
        val summary: String,
        val category: String,
    )

    fun parse(body: String): List<Item>? {
        val root = JSONObject(body)
        val items = root.optJSONArray("items") ?: return null
        if (items.length() == 0) return null
        val out = ArrayList<Item>(items.length())
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val title = o.optString("title")
            if (title.isBlank()) continue
            out.add(
                Item(
                    score = o.optInt("score", 0),
                    id = o.optString("id"),
                    title = title,
                    url = o.optJSONObject("links")?.optString("original").orEmpty()
                        .ifBlank { o.optString("url") },
                    source = o.optJSONObject("source")?.optString("name").orEmpty()
                        .ifBlank { o.optString("source") },
                    publishedAt = o.optString("publishedAt"),
                    summary = o.optString("summary"),
                    category = o.optString("category"),
                )
            )
        }
        return out
    }

    fun tabs(items: List<Item>): List<String> {
        val set = LinkedHashSet<String>()
        var blank = false
        items.forEach {
            if (it.category.isNotBlank()) set.add(it.category) else blank = true
        }
        return listOf(ALL) + set.toList() + if (blank) listOf(UNCATEGORIZED) else emptyList()
    }

    fun filter(items: List<Item>, tab: String): List<Item> = when (tab) {
        ALL -> items
        UNCATEGORIZED -> items.filter { it.category.isBlank() }
        else -> items.filter { it.category == tab }
    }

    fun date(text: String): String = text.replace('T', ' ').take(16)
}
