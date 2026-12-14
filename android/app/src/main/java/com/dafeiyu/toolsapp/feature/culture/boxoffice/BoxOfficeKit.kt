package com.dafeiyu.toolsapp.feature.culture.boxoffice

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 实时票房（piaofang.maoyan.com/dashboard-ajax/movie，字段来自 t1/qu 证据）。 */
object BoxOfficeKit {
    const val TITLE = "实时票房"
    const val URL = "https://piaofang.maoyan.com/dashboard-ajax/movie"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val NATIONAL = "全国票房"
    const val RANK_PREFIX = "票房 NO."

    data class Nation(
        val box: String,
        val splitBox: String,
        val showCount: String,
        val viewCount: String,
        val updateTime: String,
    )

    data class Movie(
        val rank: Int,
        val name: String,
        val release: String,
        val box: String,
        val splitBox: String,
        val sumBox: String,
        val sumSplitBox: String,
        val boxRate: String,
        val splitBoxRate: String,
        val showCount: String,
        val showCountRate: String,
        val avgShowView: String,
        val avgSeatView: String,
    )

    data class Payload(val nation: Nation, val movies: List<Movie>)

    private fun unit(obj: JSONObject?): String {
        if (obj == null) return ""
        val num = obj.optString("num")
        val unit = obj.optString("unit")
        return if (num.isNotEmpty()) num + unit else ""
    }

    fun parse(body: String): Payload {
        val root = JSONObject(body)
        val list = root.optJSONObject("movieList") ?: JSONObject()
        val nationObj = list.optJSONObject("nationBoxInfo")
        val update = list.optJSONObject("updateInfo")
        val timestamp = update?.optLong("updateTimestamp", 0L) ?: 0L
        val time = if (timestamp > 0) SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date(timestamp)) else ""
        val nation = Nation(
            box = unit(nationObj?.optJSONObject("nationBoxSplitUnit")).ifEmpty { "--" },
            splitBox = unit(nationObj?.optJSONObject("nationSplitBoxSplitUnit")).ifEmpty { "--" },
            showCount = nationObj?.optString("showCountDesc").orEmpty().ifEmpty { "--" },
            viewCount = nationObj?.optString("viewCountDesc").orEmpty().ifEmpty { "--" },
            updateTime = time,
        )
        val movies = ArrayList<Movie>()
        val array: JSONArray? = list.optJSONArray("list")
        if (array != null) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val info = item.optJSONObject("movieInfo") ?: continue
                val boxRaw = unit(item.optJSONObject("boxSplitUnit"))
                val box = boxRaw.ifEmpty {
                    val value = item.optLong("box", 0L)
                    if (value > 0) String.format(Locale.US, "%.2f万", value / 1_000_000.0) else "--"
                }
                movies.add(
                    Movie(
                        rank = i + 1,
                        name = info.optString("movieName").ifEmpty { "--" },
                        release = info.optString("releaseInfo"),
                        box = box,
                        splitBox = unit(item.optJSONObject("splitBoxSplitUnit")).ifEmpty { "--" },
                        sumBox = item.optString("sumBoxDesc").ifEmpty { "--" },
                        sumSplitBox = item.optString("sumSplitBoxDesc").ifEmpty { "--" },
                        boxRate = item.optString("boxRate").ifEmpty { "--" },
                        splitBoxRate = item.optString("splitBoxRate").ifEmpty { "--" },
                        showCount = item.optString("showCount").ifEmpty { "0" },
                        showCountRate = item.optString("showCountRate").ifEmpty { "--" },
                        avgShowView = item.optString("avgShowView").ifEmpty { "--" },
                        avgSeatView = item.optString("avgSeatView").ifEmpty { "--" },
                    )
                )
            }
        }
        return Payload(nation, movies)
    }
}
