package com.dafeiyu.toolsapp.feature.tools.time

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** 常用城市表 —— `cid.a` 的 10 行。 */
data class WorldCity(val name: String, val zoneId: String)

/** 世界时间接口响应 —— `mt3` 解析的 `gid` 字段。 */
data class WorldTimeResponse(
    val query: String,
    val timezone: String,
    val datetime: String,
    val weekday: String,
    val timestampUnix: Long,
    val offsetSeconds: Int,
    val offsetString: String,
)

object WorldTimeData {
    const val ENDPOINT = "https://uapis.cn/api/v1/misc/worldtime?city="
    const val CACHE_FILE = "world_time_cache.json"
    const val ERROR_REQUEST = "请求失败"
    const val ERROR_NO_ZONE = "没有这个时区"
    const val ERROR_MISMATCH = "返回的时区与查询不一致"
    const val ERROR_INCOMPLETE = "时间数据不完整"
    const val SECTION_CITIES = "常用城市"
    const val CITIES_HINT = "选择城市以重新校准当地时间"
    const val SEARCH_PLACEHOLDER = "例如 Europe/London"
    const val CALIBRATED = "已校准"
    const val STALE = "使用上次校准时间"

    val cities: List<WorldCity> = listOf(
        WorldCity("上海", "Asia/Shanghai"),
        WorldCity("东京", "Asia/Tokyo"),
        WorldCity("迪拜", "Asia/Dubai"),
        WorldCity("新德里", "Asia/Kolkata"),
        WorldCity("伦敦", "Europe/London"),
        WorldCity("巴黎", "Europe/Paris"),
        WorldCity("纽约", "America/New_York"),
        WorldCity("洛杉矶", "America/Los_Angeles"),
        WorldCity("悉尼", "Australia/Sydney"),
        WorldCity("奥克兰", "Pacific/Auckland"),
    )

    fun urlFor(city: String): String = ENDPOINT + city

    fun zoneOf(city: String): TimeZone = TimeZone.getTimeZone(city)

    /** `iid` 的三个格式串与两个徽标。 */
    fun clockText(millis: Long, zoneId: String): String = format(millis, zoneId, "HH:mm")
    fun secondsText(millis: Long, zoneId: String): String = format(millis, zoneId, "ss")
    fun dateText(millis: Long, zoneId: String): String = format(millis, zoneId, "yyyy年M月d日 EEEE")

    private fun format(millis: Long, zoneId: String, pattern: String): String {
        val formatter = SimpleDateFormat(pattern, Locale.CHINA)
        formatter.timeZone = TimeZone.getTimeZone(zoneId)
        return formatter.format(Date(millis))
    }

    /** 时区偏移串，如 UTC+08:00。 */
    fun offsetText(offsetSeconds: Int): String {
        val sign = if (offsetSeconds < 0) "-" else "+"
        val abs = kotlin.math.abs(offsetSeconds)
        return String.format(Locale.US, "UTC%s%02d:%02d", sign, abs / 3600, (abs % 3600) / 60)
    }

    /** 是否白天（6:00–18:00），用于昼夜图标。 */
    fun isDaytime(millis: Long, zoneId: String): Boolean {
        val formatter = SimpleDateFormat("H", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone(zoneId)
        return formatter.format(Date(millis)).toInt() in 6..17
    }
}

/** `hid` 的三种状态：加载中 `jid.A`、失败 `jid.v`、成功 `jid.G`。 */
sealed interface WorldTimeState {
    data object Loading : WorldTimeState
    data class Failed(val message: String) : WorldTimeState
    data class Loaded(val response: WorldTimeResponse, val calibratedAt: Long, val fromCache: Boolean) : WorldTimeState
}
