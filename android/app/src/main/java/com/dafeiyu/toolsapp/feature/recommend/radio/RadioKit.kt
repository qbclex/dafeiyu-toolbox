package com.dafeiyu.toolsapp.feature.recommend.radio

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** 电台（UI 文案有证据；数据源为 radio-browser 开放接口，推断实现）。 */
object RadioKit {
    const val TITLE = "电台"
    const val BASE = "https://de1.api.radio-browser.info"
    const val ALL = "全部电台"
    const val FAVORITE = "收藏"
    const val UNFAVORITED = "已取消收藏"
    const val FAVORITED = "已加入收藏"
    const val CONNECTING = "正在连接电台…"
    const val NO_STREAM = "该电台暂无可用直播流"
    const val NO_MATCH = "没有匹配的电台"
    const val TRY_OTHER = "换个关键词再试试"
    const val NO_FAVORITE = "暂无收藏电台"
    const val FAVORITE_TIP = "在全部列表点星标即可收藏"
    const val FAIL = "服务器连接失败，请检查网络后重试"
    const val SEARCH_HINT = "搜索电台名称"

    fun topUrl(limit: Int = 40): String = "$BASE/json/stations/topclick/$limit"

    fun searchUrl(keyword: String, limit: Int = 40): String =
        "$BASE/json/stations/search?limit=$limit&order=clickcount&reverse=true&name=${URLEncoder.encode(keyword, "UTF-8")}"

    data class Station(
        val id: String,
        val name: String,
        val country: String,
        val tags: String,
        val stream: String,
        val icon: String,
    )

    fun parse(body: String): List<Station> {
        val out = ArrayList<Station>()
        runCatching {
            val array = JSONArray(body)
            for (i in 0 until array.length()) {
                val obj: JSONObject = array.optJSONObject(i) ?: continue
                val stream = obj.optString("url_resolved").ifBlank { obj.optString("url") }
                if (stream.isBlank()) continue
                out.add(
                    Station(
                        id = obj.optString("stationuuid"),
                        name = obj.optString("name").ifBlank { "未命名电台" },
                        country = obj.optString("country"),
                        tags = obj.optString("tags").replace(",", " · "),
                        stream = stream,
                        icon = obj.optString("favicon"),
                    )
                )
            }
        }
        return out
    }

    /** 电台接口响应偏慢时首屏先展示的内置示例，保证一览就有可浏览内容。 */
    fun offline(): List<Station> = listOf(
        Station("offline-1", "Classic Vinyl HD（离线示例）", "United States", "jazz · classic hits · vinyl", "", ""),
        Station("offline-2", "城市午后 · 轻音乐（离线示例）", "China", "easy listening · instrumental", "", ""),
        Station("offline-3", "海岸线 Chill（离线示例）", "Japan", "chill · lo-fi · ambient", "", ""),
        Station("offline-4", "深夜爵士吧（离线示例）", "France", "jazz · late night", "", ""),
        Station("offline-5", "晨间新闻台（离线示例）", "China", "news · talk", "", ""),
        Station("offline-6", "电子脉冲（离线示例）", "Germany", "electronic · dance", "", ""),
        Station("offline-7", "古典频道（离线示例）", "United Kingdom", "classical · orchestral", "", ""),
        Station("offline-8", "民谣小站（离线示例）", "Canada", "folk · acoustic", "", ""),
    )
}
