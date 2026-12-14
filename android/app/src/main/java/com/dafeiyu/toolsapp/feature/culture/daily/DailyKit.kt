package com.dafeiyu.toolsapp.feature.culture.daily

import org.json.JSONArray
import org.json.JSONObject

object DailyBriefKit {
    const val TITLE = "每日简报"
    const val URL = "https://api.zxki.cn/api/mrzb"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val WEIYU = "微语"

    data class Brief(val date: String, val items: List<String>, val weiyu: String)

    private val indexPrefix = Regex("^\\s*\\d+\\s*[、,，.．]\\s*")

    fun parse(body: String): Brief {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return Brief("", emptyList(), "")
        val data = root.optJSONObject("data") ?: root
        val date = data.optString("date").ifBlank { data.optString("time") }
        val news = data.opt("news") ?: data.opt("list")
        val items = ArrayList<String>()
        when (news) {
            is JSONArray -> for (i in 0 until news.length()) {
                val value = news.opt(i)
                val raw = when (value) {
                    is String -> value
                    is JSONObject -> listOf("content", "title", "text", "desc").firstNotNullOfOrNull { key ->
                        value.optString(key).takeIf { it.isNotBlank() }
                    }.orEmpty()
                    else -> ""
                }
                val line = raw.replace(indexPrefix, "").trim()
                if (line.isNotBlank()) items.add(line)
            }
            is String -> news.split('\n').forEach { raw ->
                val line = raw.replace(indexPrefix, "").trim()
                if (line.isNotBlank()) items.add(line)
            }
        }
        val weiyu = data.optString("weiyu").ifBlank { data.optString("tip") }
        return Brief(date, items, weiyu)
    }

    /** 接口不可用时展示的离线示例简报。 */
    fun offline(): Brief = Brief(
        date = "离线示例 · 每日简报",
        items = listOf(
            "各地冬季供暖保障工作有序开展，能源库存处于合理区间。",
            "多场行业展会集中开幕，新技术与新产品陆续亮相。",
            "气象部门发布降温提示，提醒公众关注临近预报。",
            "冬季文旅产品密集上线，冰雪主题线路受到欢迎。",
            "多项年度重点任务进入收官阶段，相关成效陆续发布。",
            "校园期末季来临，图书馆与自习空间使用率上升。",
        ),
        weiyu = "把每一件小事做好，就是对抗不确定性的最好方式。",
    )
}

/** 每天 60 秒读懂世界（mt60s）。 */
object DailyNewsKit {
    const val TITLE = "每日早报图"
    const val SUBTITLE = "每天 60 秒读懂世界"
    const val URL = "https://api.zxki.cn/api/mt60s"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"

    fun parse(body: String): List<String> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val data = root.opt("data") ?: return emptyList()
        val out = ArrayList<String>()
        fun addText(text: String) {
            text.split('\n').forEach { raw ->
                val line = raw.replace(Regex("^\\s*\\d+\\s*[、,，.．]\\s*"), "").trim()
                if (line.isNotBlank()) out.add(line)
            }
        }
        when (data) {
            is String -> addText(data)
            is JSONArray -> for (i in 0 until data.length()) {
                val value = data.opt(i)
                when (value) {
                    is String -> addText(value)
                    is JSONObject -> listOf("content", "title", "text").firstNotNullOfOrNull { key ->
                        value.optString(key).takeIf { it.isNotBlank() }
                    }?.let(::addText)
                }
            }
            is JSONObject -> {
                val inner = data.opt("news") ?: data.opt("list") ?: data.optString("content")
                when (inner) {
                    is String -> addText(inner)
                    is JSONArray -> for (i in 0 until inner.length()) {
                        val v = inner.opt(i)
                        if (v is String) addText(v)
                        if (v is JSONObject) listOf("content", "title", "text").firstNotNullOfOrNull { key ->
                            v.optString(key).takeIf { it.isNotBlank() }
                        }?.let(::addText)
                    }
                }
            }
        }
        return out
    }

    /** 接口不可用时展示的离线示例早报条目（每天 60 秒读懂世界）。 */
    fun offline(): List<String> = listOf(
        "离线示例：各地冬季供暖保障工作有序开展，能源库存处于合理区间。",
        "多场行业展会集中开幕，新技术与新产品陆续亮相。",
        "气象部门发布降温提示，提醒公众关注临近预报与出行安全。",
        "冬季文旅产品密集上线，冰雪主题线路与民俗体验受到欢迎。",
        "多项年度重点任务进入收官阶段，相关成效将通过官方渠道发布。",
        "国产科技新品发布，配置与定价引发广泛讨论。",
        "体育赛事赛季收官，季后赛席位争夺进入最后阶段。",
        "校园期末季来临，时间管理与作息安排成为热门话题。",
        "健康科普：规律作息、适度运动与均衡饮食。",
        "影视新片集中定档，类型覆盖剧情、动画与纪录片。",
    )
}
