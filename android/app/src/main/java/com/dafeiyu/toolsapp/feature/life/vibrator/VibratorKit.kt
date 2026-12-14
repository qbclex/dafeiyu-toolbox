package com.dafeiyu.toolsapp.feature.life.vibrator

data class VibePattern(
    val id: String,
    val name: String,
    val desc: String,
    val timings: LongArray,
    val repeat: Boolean = false,
)

object VibratorKit {
    const val TITLE = "震动器"
    const val UNSUPPORTED = "不支持此功能"
    const val INTENSITY = "震动强度"
    const val CURRENT = "当前 "
    const val NO_AMPLITUDE = "设备不支持幅度调节，将使用默认强度"

    const val ENDLESS_TITLE = "无尽模式"
    const val ENDLESS_DESC = "持续震动直到手动停止"
    const val ENDLESS_NOTE = "适合找手机、按摩提示等场景。请注意电池与发热。"
    const val ENDLESS_ACTIVE = "无尽震动中"
    const val START_ENDLESS = "开始无尽震动"

    const val RHYTHM_TITLE = "节奏预设"
    const val RHYTHM_DESC = "一键体验不同震动节奏"
    const val START_TIMED = "开始定时震动"
    const val START_FREQ = "开始频率震动"
    const val STOP = "停止"

    const val TIMED_TITLE = "按秒震动"
    const val TIMED_DESC = "拖动选择时长后点击开始"
    const val FREQ_TITLE = "按频率震动"
    const val FREQ_DESC = "脉冲频率与占空比可调，循环播放"

    val PATTERNS = listOf(
        VibePattern(
            "sos", "SOS 节奏", "SOS 求救 · 三短 · 三长 · 三短",
            longArrayOf(0, 100, 100, 100, 100, 100, 300, 300, 100, 300, 100, 300, 100, 100, 100, 100, 100),
        ),
        VibePattern(
            "heartbeat", "心跳节奏", "心跳 · 双跳 + 停顿",
            longArrayOf(0, 80, 120, 120, 500),
        ),
        VibePattern(
            "alarm", "急促警报", "短脉冲连发",
            longArrayOf(0, 60, 60, 60, 60, 60, 60),
        ),
        VibePattern(
            "wave", "波浪节奏", "波浪 · 由短到长再回落",
            longArrayOf(0, 50, 60, 90, 60, 130, 60, 170, 60, 130, 60, 90, 60, 50),
        ),
        VibePattern(
            "morse_hi", "摩斯 Hi", "摩斯「Hi」···· ·· 示意",
            longArrayOf(0, 80, 80, 80, 80, 80, 80, 80, 200, 80, 80, 80, 80),
        ),
        VibePattern(
            "tap3", "轻敲三下", "短促提醒（不循环）",
            longArrayOf(0, 60, 120, 60, 120, 60),
        ),
    )

    fun pattern(id: String): VibePattern? = PATTERNS.firstOrNull { it.id == id }

    fun durationMillis(pattern: VibePattern): Long = pattern.timings.sum()

    fun timedPattern(seconds: Int): LongArray = longArrayOf(0, seconds * 1000L)

    fun frequencyPattern(frequencyHz: Int, dutyPercent: Int, cycleMillis: Long = 4000L): LongArray {
        val hz = frequencyHz.coerceIn(1, 20)
        val period = 1000L / hz
        val on = (period * dutyPercent / 100).coerceAtLeast(20)
        val off = (period - on).coerceAtLeast(20)
        val pairs = (cycleMillis / (on + off)).toInt().coerceAtLeast(1)
        val timings = LongArray(pairs * 2 + 1)
        timings[0] = 0
        for (i in 0 until pairs) {
            timings[i * 2 + 1] = on
            timings[i * 2 + 2] = off
        }
        return timings
    }

    fun intensityPercent(level: Int): Int = (level * 100 / 255).coerceIn(1, 100)
}
