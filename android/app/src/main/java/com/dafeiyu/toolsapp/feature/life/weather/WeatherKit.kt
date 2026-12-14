package com.dafeiyu.toolsapp.feature.life.weather

import org.json.JSONArray
import org.json.JSONObject

/**
 * 天气 —— 证据 `zad`：文案「天气」「正在更新定位…」「气象数据来自彩云天气」
 * 「选择所在城市」「添加 / 切换城市」。彩云 token/接口未保留在代码中，
 * 预报改用 Open-Meteo 公开接口（推断项，见报告）。
 */
object WeatherKit {
    const val TITLE = "天气"
    const val LOCATING = "正在更新定位…"
    const val CREDIT = "气象数据来自彩云天气"
    const val PICK_CITY = "选择所在城市"
    const val MANAGE = "添加 / 切换城市"
    const val SEARCH = "搜索"
    const val ADD = "添加"
    const val EMPTY = "暂无城市，请先搜索添加"
    const val FAIL = "服务器连接失败"
    const val DEFAULT_CITY = "北京"

    const val GEO_URL = "https://geocoding-api.open-meteo.com/v1/search"
    const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"

    data class City(val name: String, val admin: String, val country: String, val lat: Double, val lon: Double) {
        val label: String get() = listOf(name, admin, country).filter { it.isNotBlank() }.distinct().joinToString(" · ")
    }

    data class Current(
        val temp: Double,
        val feels: Double,
        val humidity: Int,
        val wind: Double,
        val code: Int,
        val time: String,
    )

    data class Day(val date: String, val code: Int, val min: Double, val max: Double, val rain: Int)

    data class Forecast(val current: Current?, val days: List<Day>)

    fun geoUrl(query: String): String =
        "$GEO_URL?name=${java.net.URLEncoder.encode(query, "UTF-8")}&count=10&language=zh&format=json"

    fun forecastUrl(city: City): String =
        "$FORECAST_URL?latitude=${city.lat}&longitude=${city.lon}" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=auto&forecast_days=7"

    fun describe(code: Int): String = when (code) {
        0 -> "晴"
        1 -> "大部晴朗"
        2 -> "多云"
        3 -> "阴"
        45, 48 -> "雾"
        51, 53, 55 -> "毛毛雨"
        56, 57 -> "冻毛毛雨"
        61, 63, 65 -> "雨"
        66, 67 -> "冻雨"
        71, 73, 75 -> "雪"
        77 -> "米雪"
        80, 81, 82 -> "阵雨"
        85, 86 -> "阵雪"
        95 -> "雷暴"
        96, 99 -> "雷暴伴冰雹"
        else -> "未知"
    }

    fun parseGeo(payload: String): List<City> = runCatching {
        val arr = JSONObject(payload).optJSONArray("results") ?: return emptyList()
        val out = ArrayList<City>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name", "")
            if (name.isBlank()) continue
            out += City(
                name = name,
                admin = o.optString("admin1", ""),
                country = o.optString("country", ""),
                lat = o.optDouble("latitude", 0.0),
                lon = o.optDouble("longitude", 0.0),
            )
        }
        out
    }.getOrDefault(emptyList())

    fun parseForecast(payload: String): Forecast? = runCatching {
        val root = JSONObject(payload)
        val cur = root.optJSONObject("current")
        val current = if (cur == null) null else Current(
            temp = cur.optDouble("temperature_2m", 0.0),
            feels = cur.optDouble("apparent_temperature", 0.0),
            humidity = cur.optInt("relative_humidity_2m", 0),
            wind = cur.optDouble("wind_speed_10m", 0.0),
            code = cur.optInt("weather_code", 0),
            time = cur.optString("time", ""),
        )
        val daily = root.optJSONObject("daily")
        val dates = daily?.optJSONArray("time") ?: JSONArray()
        val codes = daily?.optJSONArray("weather_code") ?: JSONArray()
        val maxs = daily?.optJSONArray("temperature_2m_max") ?: JSONArray()
        val mins = daily?.optJSONArray("temperature_2m_min") ?: JSONArray()
        val rains = daily?.optJSONArray("precipitation_probability_max") ?: JSONArray()
        val days = ArrayList<Day>()
        for (i in 0 until dates.length()) {
            days += Day(
                date = dates.optString(i, ""),
                code = codes.optInt(i, 0),
                min = mins.optDouble(i, 0.0),
                max = maxs.optDouble(i, 0.0),
                rain = rains.optInt(i, 0),
            )
        }
        Forecast(current, days)
    }.getOrNull()

    fun temp(v: Double): String = "${Math.round(v)}°"
}
