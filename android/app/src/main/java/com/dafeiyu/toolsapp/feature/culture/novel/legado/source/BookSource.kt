package com.dafeiyu.toolsapp.feature.culture.novel.legado.source

import org.json.JSONObject

/**
 * 标准 Legado 书源。字段保持原始名称，解析逻辑只依赖这里声明的键。
 * 不筛选书源：站点给出的全部书源都会进入列表，是否启用由用户自行决定。
 */
data class BookSource(
    val name: String,
    val url: String,
    /** legado 书源类型：0=文本小说，1=音频，2=漫画图片，3=视频。小说搜索只保留 0。 */
    val type: Int,
    val group: String,
    val order: Int,
    val weight: Int,
    val searchUrl: String,
    val header: String,
    val loginUrl: String,
    val bookUrlPattern: String,
    val ruleSearch: Map<String, String>,
    val ruleBookInfo: Map<String, String>,
    val ruleToc: Map<String, String>,
    val ruleContent: Map<String, String>,
    val raw: JSONObject,
) {
    val key: String get() = url.ifBlank { name }

    companion object {
        fun from(o: JSONObject): BookSource? {
            val name = o.optString("bookSourceName").trim()
            val url = o.optString("bookSourceUrl").trim()
            if (name.isEmpty() || url.isEmpty()) return null
            return BookSource(
                name = name,
                url = url,
                type = o.optInt("bookSourceType", 0),
                group = o.optString("bookSourceGroup"),
                order = o.optInt("customOrder"),
                weight = o.optInt("weight"),
                searchUrl = o.optString("searchUrl"),
                header = o.optString("header"),
                loginUrl = o.optString("loginUrl"),
                bookUrlPattern = o.optString("bookUrlPattern"),
                ruleSearch = strings(o.optJSONObject("ruleSearch")),
                ruleBookInfo = strings(o.optJSONObject("ruleBookInfo")),
                ruleToc = strings(o.optJSONObject("ruleToc")),
                ruleContent = strings(o.optJSONObject("ruleContent")),
                raw = o,
            )
        }

        private fun strings(o: JSONObject?): Map<String, String> {
            if (o == null) return emptyMap()
            val out = LinkedHashMap<String, String>()
            o.keys().forEach { key ->
                val v = o.opt(key)
                if (v is String) out[key] = v
                else if (v is Number || v is Boolean) out[key] = v.toString()
            }
            return out
        }
    }
}
