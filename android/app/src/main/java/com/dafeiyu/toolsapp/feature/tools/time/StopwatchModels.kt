package com.dafeiyu.toolsapp.feature.tools.time

import java.util.Locale

/** 秒表状态，逐条对齐 `vp5.m` 的显示格式与 `vp5.u` 的计次格式。 */
data class StopwatchState(
    val elapsedMillis: Long = 0L,
    val running: Boolean = false,
    val laps: List<Long> = emptyList(),
) {
    val statusText: String
        get() = when {
            running -> "计时中"
            elapsedMillis > 0L -> "已暂停"
            else -> "准备就绪"
        }
}

object StopwatchCore {
    const val LAP_SECTION_TITLE = "计次记录"
    const val LAP_EMPTY = "暂无计次记录"
    const val START = "开始"
    const val PAUSE = "暂停"

    /** `vp5.m`：主显示，百分秒，满一小时才显示小时段。 */
    fun display(millis: Long): String {
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val centis = (millis % 1000) / 10
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centis)
        } else {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
        }
    }

    /** `vp5.u`：计次行，毫秒三位。 */
    fun lapMillis(millis: Long): String {
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val ms = millis % 1000
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d.%03d", hours, minutes, seconds, ms)
        } else {
            String.format(Locale.US, "%02d:%02d.%03d", minutes, seconds, ms)
        }
    }

    /** 计次标题："计次 " + (总数 - 序号)，最新一次在最上面。 */
    fun lapTitle(total: Int, index: Int): String = "计次 " + (total - index)

    /** 单圈耗时（含 "+" 前缀，对应 `eb0` 的 `xl7.l(..., "+")` 行）。 */
    fun lapDeltaText(lapMillis: Long): String = "+" + lapMillis(lapMillis)

    /** 新计次：记录距上一圈（或起点）的耗时。 */
    fun withLap(state: StopwatchState): StopwatchState {
        val last = state.laps.lastOrNull() ?: 0L
        val delta = (state.elapsedMillis - last).coerceAtLeast(0L)
        return state.copy(laps = state.laps + delta)
    }

    /** 分针进度环：每 60 秒一圈，1500ms 动画。 */
    fun minuteFraction(elapsedMillis: Long, running: Boolean): Float =
        if (running || elapsedMillis > 0L) (elapsedMillis % 60000) / 60000.0f else 0.0f

    val TICKS = 60
    fun isMajorTick(index: Int): Boolean = index % 5 == 0
}
