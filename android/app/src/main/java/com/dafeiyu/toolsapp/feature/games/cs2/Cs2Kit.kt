package com.dafeiyu.toolsapp.feature.games.cs2

import org.json.JSONObject

/** CS2道具助手 —— `ys0`：cs2ai.cn 投掷物接口（GrenadePage(list,total,page,pageSize)）。 */
object Cs2Kit {
    const val TITLE = "CS2道具助手"
    const val BASE = "https://cs2ai.cn/api/public/grenades?"
    const val FAIL = "道具数据获取失败"
    const val EMPTY = "暂无道具数据"

    data class Grenade(
        val id: String,
        val type: String,
        val positionName: String,
        val targetName: String,
        val click: String,
        val jump: String,
        val image: String?,
        val videoUrl: String,
        val aimImage: String?,
    )

    fun pageUrl(page: Int, pageSize: Int = 20): String = BASE + "page=$page&pageSize=$pageSize"

    fun parse(body: String): List<Grenade> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val data = root.optJSONObject("data") ?: root
        val array = data.optJSONArray("list") ?: data.optJSONArray("records") ?: return emptyList()
        val out = mutableListOf<Grenade>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            out += Grenade(
                id = o.optString("id", i.toString()),
                type = o.optString("grenadeType"),
                positionName = o.optString("positionName"),
                targetName = o.optString("targetName"),
                click = o.optString("click"),
                jump = o.optString("jump"),
                image = o.optString("image").takeIf { it.isNotBlank() },
                videoUrl = o.optString("videoUrl"),
                aimImage = o.optString("aimImage").takeIf { it.isNotBlank() },
            )
        }
        return out
    }

    fun hasMore(body: String, page: Int, pageSize: Int = 20): Boolean {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return false
        val data = root.optJSONObject("data") ?: root
        val total = data.optInt("total", -1)
        if (total >= 0) return page * pageSize < total
        return parse(body).size >= pageSize
    }

    fun actionText(click: String, jump: String): String {
        val parts = mutableListOf<String>()
        if (click.isNotBlank() && click != "false") parts += "左键"
        if (jump.isNotBlank() && jump != "false") parts += "跳投"
        return if (parts.isEmpty()) "站立投掷" else parts.joinToString(" + ")
    }
}
