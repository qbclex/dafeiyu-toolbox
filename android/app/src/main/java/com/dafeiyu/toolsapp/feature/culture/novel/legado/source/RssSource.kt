package com.dafeiyu.toolsapp.feature.culture.novel.legado.source

import org.json.JSONObject

/**
 * Legado 订阅源（RSS 订阅）。与书源（BookSource）是两类实体：
 * - 书源：bookSourceName / bookSourceUrl + ruleSearch（搜索找书）
 * - 订阅源：sourceName / sourceUrl + ruleArticles（订阅 RSS 列表看文章）
 *
 * 订阅源有三种形态：
 * 1. 标准 RSS：只有 sourceName + sourceUrl，用默认 RSS 规则解析
 * 2. 有列表规则 + 描述规则：ruleArticles / ruleTitle / ruleLink / ruleDescription
 * 3. 有列表规则无描述规则：ruleArticles / ruleTitle / ruleLink / ruleContent
 */
data class RssSource(
    val name: String,
    val url: String,
    val icon: String,
    val group: String,
    val order: Int,
    val ruleArticles: String,
    val ruleTitle: String,
    val ruleLink: String,
    val rulePubDate: String,
    val ruleDescription: String,
    val ruleContent: String,
    val ruleImage: String,
    val header: String,
    val raw: JSONObject,
) {
    val key: String get() = url.ifBlank { name }

    /** 是否标准 RSS（只填了 sourceName + sourceUrl，没有自定义规则）。 */
    val isPlainRss: Boolean get() = ruleArticles.isBlank() && ruleTitle.isBlank()

    companion object {
        /**
         * 判断一个 JSON 对象是不是订阅源：有 sourceName/sourceUrl，
         * 且不是书源（无 bookSourceName、无 ruleSearch 搜索规则）。
         * 这样改编版书源即使把 bookSourceName 简写成 sourceName，只要还带 ruleSearch 仍按书源处理。
         */
        fun isRss(o: JSONObject): Boolean {
            val name = o.optString("sourceName").isNotBlank()
            val url = o.optString("sourceUrl").isNotBlank()
            val hasBookName = o.optString("bookSourceName").isNotBlank()
            val hasSearch = o.has("ruleSearch")
            return name && url && !hasBookName && !hasSearch
        }

        fun from(o: JSONObject): RssSource? {
            val name = o.optString("sourceName").trim()
            val url = o.optString("sourceUrl").trim()
            if (name.isEmpty() || url.isEmpty()) return null
            return RssSource(
                name = name,
                url = url,
                icon = o.optString("sourceIcon"),
                group = o.optString("sourceGroup"),
                order = o.optInt("customOrder"),
                ruleArticles = o.optString("ruleArticles"),
                ruleTitle = o.optString("ruleTitle"),
                ruleLink = o.optString("ruleLink"),
                rulePubDate = o.optString("rulePubDate"),
                ruleDescription = o.optString("ruleDescription"),
                ruleContent = o.optString("ruleContent"),
                ruleImage = o.optString("ruleImage"),
                header = o.optString("header"),
                raw = o,
            )
        }
    }
}
