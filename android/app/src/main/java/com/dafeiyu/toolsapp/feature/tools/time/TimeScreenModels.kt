package com.dafeiyu.toolsapp.feature.tools.time

/** 时间屏幕的 10 个时钟模板 —— `n6c` 的 `template` / `clock_style` 两键，样式名为推断。 */
data class ClockTemplate(
    val id: String,
    val label: String,
    val pattern: String,
    val showAmPm: Boolean,
    val useSeconds: Boolean,
    val datePattern: String,
)

/** 时间屏幕的世界时钟表 —— `l6c` 的 30 个时区。 */
data class ClockZone(val zoneId: String, val label: String)

object TimeScreenData {
    const val PREFS = "time_screen_prefs"
    const val KEY_TEMPLATE = "template"
    const val KEY_COLOR_TONE = "color_tone"
    const val KEY_CLOCK_STYLE = "clock_style"
    const val KEY_USE_24H_SET = "use_24_hour_set"
    const val KEY_USE_24H = "use_24_hour"
    const val KEY_SHOW_SECONDS = "show_seconds"
    const val KEY_SHOW_DATE = "show_date"
    const val KEY_SHOW_WORLD_CLOCKS = "show_world_clocks"
    const val KEY_WORLD_CLOCK_ZONE_IDS = "world_clock_zone_ids"
    const val KEY_ACTIVE_WORLD_ZONE = "active_world_clock_zone_id"
    const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    const val KEY_CUSTOM_BRIGHTNESS = "custom_brightness"
    const val KEY_BRIGHTNESS = "brightness"
    const val KEY_BURN_IN = "burn_in_protection"
    const val KEY_BURN_IN_DELAY = "burn_in_delay_minutes"
    const val KEY_BURN_IN_AUTO_DIM = "burn_in_auto_dim"

    const val BURN_IN_ACTIVE = "点阵保护中"
    const val BURN_IN_OFF = "保护已关闭"
    const val DEFAULT_DELAY_MINUTES = 5

    fun burnInPendingText(minutes: Int): String = "$minutes 分钟后启用"

    val templates: List<ClockTemplate> = listOf(
        ClockTemplate("digital", "标准数字", "HH:mm", false, true, "yyyy年M月d日 EEEE"),
        ClockTemplate("minimal", "极简", "H:mm", false, false, "M月d日 EEE"),
        ClockTemplate("bold", "大字", "HH:mm", false, false, "yyyy年M月d日"),
        ClockTemplate("mono", "等宽", "HH:mm:ss", false, true, "yyyy-MM-dd EEE"),
        ClockTemplate("meridiem", "十二小时", "hh:mm", true, false, "M/d EEE"),
        ClockTemplate("neon", "霓虹", "HH:mm", false, true, "EEEE"),
        ClockTemplate("block", "块状", "HH:mm", false, false, "yyyy M月 d日"),
        ClockTemplate("orbit", "轨道", "HH:mm", false, true, "yyyy年M月d日 EEEE"),
        ClockTemplate("dot", "圆点", "HH:mm", false, false, "M月d日 EEE"),
        ClockTemplate("flip", "翻转", "HH:mm", false, true, "yyyy年M月d日 EEEE"),
    )

    val zones: List<ClockZone> = listOf(
        ClockZone("Africa/Cairo", "开罗"),
        ClockZone("Africa/Johannesburg", "约翰内斯堡"),
        ClockZone("America/Chicago", "芝加哥"),
        ClockZone("America/Denver", "丹佛"),
        ClockZone("America/Los_Angeles", "洛杉矶"),
        ClockZone("America/Mexico_City", "墨西哥城"),
        ClockZone("America/New_York", "纽约"),
        ClockZone("America/Sao_Paulo", "圣保罗"),
        ClockZone("America/Toronto", "多伦多"),
        ClockZone("America/Vancouver", "温哥华"),
        ClockZone("Asia/Bangkok", "曼谷"),
        ClockZone("Asia/Dubai", "迪拜"),
        ClockZone("Asia/Hong_Kong", "香港"),
        ClockZone("Asia/Jakarta", "雅加达"),
        ClockZone("Asia/Kolkata", "加尔各答"),
        ClockZone("Asia/Seoul", "首尔"),
        ClockZone("Asia/Shanghai", "上海"),
        ClockZone("Asia/Singapore", "新加坡"),
        ClockZone("Asia/Taipei", "台北"),
        ClockZone("Asia/Tokyo", "东京"),
        ClockZone("Australia/Sydney", "悉尼"),
        ClockZone("Europe/Berlin", "柏林"),
        ClockZone("Europe/Istanbul", "伊斯坦布尔"),
        ClockZone("Europe/London", "伦敦"),
        ClockZone("Europe/Madrid", "马德里"),
        ClockZone("Europe/Moscow", "莫斯科"),
        ClockZone("Europe/Paris", "巴黎"),
        ClockZone("Pacific/Auckland", "奥克兰"),
        ClockZone("Pacific/Honolulu", "檀香山"),
    )

    fun zoneLabel(zoneId: String): String = zones.firstOrNull { it.zoneId == zoneId }?.label ?: zoneId

    /** `l6c` 的 UTC 偏移格式：`UTC+8` / `UTC−5:30`（用全角减号）。 */
    fun utcOffsetText(offsetMillis: Int): String {
        val minutesTotal = offsetMillis / 60000
        val sign = if (minutesTotal < 0) "−" else "+"
        val abs = kotlin.math.abs(minutesTotal)
        val hours = abs / 60
        val minutes = abs % 60
        return if (minutes == 0) "UTC$sign$hours" else "UTC$sign$hours:$minutes"
    }
}
