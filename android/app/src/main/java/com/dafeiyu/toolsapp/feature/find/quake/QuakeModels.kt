package com.dafeiyu.toolsapp.feature.find.quake

import org.json.JSONArray

/**
 * 地震数据 —— `qld.s` 屏；数据源 `http://www.ceic.ac.cn/data/data.json`。
 * 列表只保留近一个月 3 级以上事件；等级说明取自 `rj3` 文案。
 */

data class QuakeItem(
    val id: String,
    val time: String,
    val latitude: Double,
    val longitude: Double,
    val depthKm: Double,
    val magnitude: Double,
    val location: String,
)

object QuakeKit {
    const val TITLE = "地震数据"
    const val URL = "http://www.ceic.ac.cn/data/data.json"
    const val SOURCE = "● 中国地震台网 CEIC"
    const val EMPTY = "暂无地震数据"
    const val EMPTY_FILTER = "当前筛选下暂无地震记录"
    const val DETERMINED = "中国地震台网测定"
    const val BRIEF_PREFIX = "【中国地震台网速报】M"
    const val TIME_LABEL = "发震时刻："
    const val DEPTH_LABEL = "震源深度："
    const val COORD_LABEL = " · 坐标："
    const val MIN_MAGNITUDE = 3.0

    fun level(magnitude: Double): String = when {
        magnitude >= 7.0 -> "大地震（≥7.0级）· 波及范围广，震中破坏力极强"
        magnitude >= 6.0 -> "强震（6.0–6.9级）· 震中区域有明显破坏感"
        magnitude >= 4.5 -> "中强震（4.5–5.9级）· 震中附近普遍有明显震感"
        magnitude >= 3.0 -> "有感地震（3.0–4.4级）· 静止室内或高层有感"
        else -> "弱震 / 微震（<3.0级）· 一般仅专业地震仪记录"
    }

    fun parse(text: String): List<QuakeItem> {
        val array = JSONArray(text)
        val items = mutableListOf<QuakeItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val magnitude = obj.optDouble("magnitude", 0.0)
            if (magnitude < MIN_MAGNITUDE) continue
            items += QuakeItem(
                id = obj.optString("id"),
                time = obj.optString("time"),
                latitude = obj.optDouble("latitude", 0.0),
                longitude = obj.optDouble("longitude", 0.0),
                depthKm = obj.optDouble("depth", 0.0),
                magnitude = magnitude,
                location = obj.optString("location"),
            )
        }
        return items.sortedByDescending { it.time }
    }

    fun coordinate(item: QuakeItem): String = "%.2f, %.2f".format(item.latitude, item.longitude)

    fun depthText(item: QuakeItem): String = "%.0f km".format(item.depthKm)

    fun magnitudeText(item: QuakeItem): String = "M%.1f".format(item.magnitude)

    fun brief(item: QuakeItem): String = "$BRIEF_PREFIX${magnitudeText(item)} · ${item.location}"
}
