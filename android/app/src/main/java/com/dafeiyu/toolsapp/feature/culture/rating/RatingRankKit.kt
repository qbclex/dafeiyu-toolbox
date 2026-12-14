package com.dafeiyu.toolsapp.feature.culture.rating

import org.json.JSONArray
import org.json.JSONObject

/** 影视评分榜（uapis.cn/api/v1/misc/movie-rating-rank；模型 RatingGroup 来自 m5d 证据）。 */
object RatingRankKit {
    const val TITLE = "影视评分榜"
    const val URL = "https://uapis.cn/api/v1/misc/movie-rating-rank"
    const val EMPTY = "暂无排行数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"

    data class Item(val rank: Int, val name: String, val metric: String, val metricRate: String, val release: String, val link: String)
    data class Group(val channel: String, val desc: String, val metricLabel: String, val items: List<Item>)

    private fun first(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val v = obj.optString(key)
            if (v.isNotBlank()) return v
        }
        return ""
    }

    fun parse(body: String): List<Group> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val data = root.opt("data") ?: return emptyList()
        val array: JSONArray? = data as? JSONArray ?: (data as? JSONObject)?.optJSONArray("list")
        if (array == null) return emptyList()
        val groups = ArrayList<Group>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val items = ArrayList<Item>()
            val list = obj.optJSONArray("list")
            if (list != null) {
                for (j in 0 until list.length()) {
                    val item = list.optJSONObject(j) ?: continue
                    items.add(
                        Item(
                            rank = item.optInt("rank", j + 1),
                            name = first(item, "name", "title"),
                            metric = first(item, "metric", "score", "value"),
                            metricRate = first(item, "metric_rate", "rate", "change"),
                            release = first(item, "release_info", "release"),
                            link = first(item, "detail_url", "url"),
                        )
                    )
                }
            }
            groups.add(
                Group(
                    channel = first(obj, "channel", "name"),
                    desc = first(obj, "channelDesc", "channel_desc", "name"),
                    metricLabel = first(obj, "metricLabel", "metric_label", "metric"),
                    items = items,
                )
            )
        }
        return groups.filter { it.items.isNotEmpty() }
    }
}
