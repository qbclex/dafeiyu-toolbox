package com.dafeiyu.toolsapp.feature.tools.time

import com.nlf.calendar.Lunar
import com.nlf.calendar.Solar
import java.util.Calendar
import java.util.Locale

/** 某一天的农历/黄历信息，`f.i` 与 `jzb` 的选址内容。 */
data class DayInfo(
    val solarLabel: String,
    val weekdayLabel: String,
    val lunarLabel: String,
    val ganZhiLabel: String,
    val shengXiao: String,
    val jieQi: String,
    val festivals: List<String>,
    val yi: List<String>,
    val ji: List<String>,
    val chongSha: String,
    val xiu: String,
    val xiuLuck: String,
)

data class MonthCell(val year: Int, val month: Int, val day: Int, val label: String, val isCurrentMonth: Boolean)

object CalendarKit {
    val WEEK_HEADERS = listOf("日", "一", "二", "三", "四", "五", "六")
    const val YI = "宜"
    const val JI = "忌"

    fun lunarOf(year: Int, month: Int, day: Int): Lunar = Solar.fromYmd(year, month, day).lunar

    /** 单元格短标签：节气 > 节日 > 农历日名（初一显示月名）。 */
    fun cellLabel(year: Int, month: Int, day: Int): String {
        val lunar = lunarOf(year, month, day)
        val jieQi = lunar.jieQi
        if (jieQi.isNotBlank()) return jieQi
        val festivals = lunar.festivals + lunar.otherFestivals
        if (festivals.isNotEmpty()) return festivals.first()
        val dayName = lunar.dayInChinese
        return dayName
    }

    /** 月历网格：周一…周日？APK 表头为"日"开头（下表 WEEK_HEADERS）。 */
    fun monthCells(year: Int, month: Int): List<MonthCell> {
        val cal = Calendar.getInstance(Locale.CHINA)
        cal.clear()
        cal.set(year, month - 1, 1)
        val firstWeekday = cal.get(Calendar.DAY_OF_WEEK) - 1
        val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<MonthCell>()
        repeat(firstWeekday) { cells += MonthCell(year, month, 0, "", false) }
        for (day in 1..days) {
            cells += MonthCell(year, month, day, cellLabel(year, month, day), true)
        }
        return cells
    }

    fun dayInfo(year: Int, month: Int, day: Int): DayInfo {
        val solar = Solar.fromYmd(year, month, day)
        val lunar = solar.lunar
        val festivals = (lunar.festivals + solar.festivals + lunar.otherFestivals).distinct()
        return DayInfo(
            solarLabel = String.format(Locale.CHINA, "%d年%d月%d日", year, month, day),
            weekdayLabel = "星期" + solar.weekInChinese,
            lunarLabel = lunar.yearInChinese + "年 " + lunar.monthInChinese + "月" + lunar.dayInChinese,
            ganZhiLabel = lunar.yearInGanZhi + "年 " + lunar.monthInGanZhi + "月 " + lunar.dayInGanZhi + "日",
            shengXiao = lunar.yearShengXiao,
            jieQi = lunar.jieQi,
            festivals = festivals,
            yi = lunar.getDayYi(8),
            ji = lunar.getDayJi(8),
            chongSha = lunar.getDayChongDesc() + " " + lunar.getDaySha(),
            xiu = lunar.xiu,
            xiuLuck = lunar.xiuLuck,
        )
    }

    /** 节气表：当月两个节气（若存在），用于"节气假日"提示。 */
    fun jieQiOfMonth(year: Int, month: Int): List<Pair<String, String>> =
        monthCells(year, month)
            .filter { it.isCurrentMonth && it.label.length in 2..4 && it.label in JIE_QI_SET }
            .map { String.format(Locale.CHINA, "%d月%d日", month, it.day) to it.label }

    private val JIE_QI_SET = setOf(
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨", "立夏", "小满",
        "芒种", "夏至", "小暑", "大暑", "立秋", "处暑", "白露", "秋分", "寒露", "霜降",
        "立冬", "小雪", "大雪", "冬至",
    )
}
