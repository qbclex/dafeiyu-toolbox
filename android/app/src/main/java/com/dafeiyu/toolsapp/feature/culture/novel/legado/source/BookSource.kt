package com.dafeiyu.toolsapp.feature.culture.novel.legado.source

import org.json.JSONObject

/**
 * 标准 Legado 书源。字段保持原始名称，解析逻辑只依赖这里声明的键。
 * 部分站点（如 Yiove 新源）会把规则对象再序列化成字符串，这里统一兼容。
 */
data class BookSource(
    val name: String,
    val url: String,
    /** legado 书源类型：0=文本，1=音频/有声书，2=漫画图片，3=文件，4=视频/短剧。 */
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

    /** 实际搜索/播放类型：部分短剧源仍标 type=0，只能靠名称/分组识别为视频类。 */
    val mediaKind: Int get() = when {
        type == 1 -> 1
        type == 4 -> 4
        type == 2 || type == 3 -> type
        else -> {
            val text = name + " " + group + " " + raw.optString("bookSourceComment")
            if (VIDEO_HINT.containsMatchIn(text) && !TEXT_OVERRIDE.containsMatchIn(name)) 4 else 0
        }
    }

    val typeLabel: String get() = when (mediaKind) {
        1 -> "听书"
        2 -> "漫画"
        3 -> "文件"
        4 -> "短剧"
        else -> "小说"
    }

    /** 源内携带的公共 JS 库（Legado 的 jsLib 字段），执行规则脚本前注入。 */
    val jsLib: String get() = raw.optString("jsLib")

    companion object {
        private val VIDEO_HINT = Regex("短剧|影视|电影|视频|追剧|剧场|影院|动漫|漫剧|看剧")
        private val TEXT_OVERRIDE = Regex("小说|文学|书源|阅读|听书|有声")

        fun from(o: JSONObject): BookSource? {
            // 兼容改编版字段变体：部分 legado 分支把 bookSourceName 简写成 sourceName，
            // 只要还带 ruleSearch 就仍按书源处理（订阅源由 RssSource 另行识别）。
            val name = o.optString("bookSourceName").ifBlank { o.optString("sourceName") }.trim()
            val url = o.optString("bookSourceUrl").ifBlank { o.optString("sourceUrl") }.trim()
            if (name.isEmpty() || url.isEmpty()) return null
            return BookSource(
                name = name,
                url = url,
                type = o.optInt("bookSourceType", o.optInt("sourceType", 0)),
                group = o.optString("bookSourceGroup").ifBlank { o.optString("sourceGroup") },
                order = o.optInt("customOrder"),
                weight = o.optInt("weight"),
                searchUrl = o.optString("searchUrl"),
                header = o.optString("header"),
                loginUrl = o.optString("loginUrl"),
                bookUrlPattern = o.optString("bookUrlPattern"),
                ruleSearch = rules(o.opt("ruleSearch")),
                ruleBookInfo = rules(o.opt("ruleBookInfo")),
                ruleToc = rules(o.opt("ruleToc")),
                ruleContent = rules(o.opt("ruleContent")),
                raw = o,
            )
        }

        /** 规则既可能是 JSONObject，也可能是被序列化后的 JSON 字符串。 */
        private fun rules(value: Any?): Map<String, String> {
            val obj: JSONObject = when (value) {
                is JSONObject -> value
                is String -> runCatching { JSONObject(value) }.getOrNull()
                else -> null
            } ?: return emptyMap()
            val out = LinkedHashMap<String, String>()
            obj.keys().forEach { key ->
                val v = obj.opt(key)
                if (v is String) out[key] = v
                else if (v is Number || v is Boolean) out[key] = v.toString()
            }
            return out
        }
    }
}