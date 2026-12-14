package com.dafeiyu.toolsapp.feature.tools.time

import com.nlf.calendar.EightChar
import com.nlf.calendar.Lunar
import com.nlf.calendar.Solar
import com.nlf.calendar.eightchar.DaYun
import java.util.Locale

/** 出生城市与经度（`il4` 的真太阳时表，单位为度）。 */
data class BirthCity(val name: String, val longitude: Double)

/** 一柱的展示信息。 */
data class Pillar(
    val label: String,
    val ganZhi: String,
    val naYin: String,
    val shiShenGan: String,
    val hideGan: List<String>,
    val shiShenZhi: List<String>,
    val diShi: String,
    val xunKong: String,
)

data class YunLine(val range: String, val ganZhi: String, val current: Boolean)

data class GanZhiResult(
    val solarLabel: String,
    val weekLabel: String,
    val lunarLabel: String,
    val baziLine: String,
    val shengXiao: String,
    val xingZuo: String,
    val shichenFull: String,
    val trueSolarNote: String,
    val pillars: List<Pillar>,
    val dayMaster: String,
    val wuXingLine: String,
    val wuXingCount: Map<String, Int>,
    val taiYuan: String,
    val taiXi: String,
    val mingGong: String,
    val shenGong: String,
    val dayLu: String,
    val zhiXing: String,
    val yunStartLabel: String,
    val daYun: List<YunLine>,
    val liuNian: List<String>,
    val xiaoYun: List<String>,
)

object GanZhiKit {
    const val HEADER = "【天干地支 / 四柱】"
    const val FOOTER = "内容由 lunar 历法库本地推算，民俗与命理信息仅供参考"
    const val BAZI = "八字: "
    const val LUNAR = "农历: "
    const val MING_GONG = "命宫: "
    const val SHEN_GONG = "身宫: "
    const val TAI_YUAN = "胎元: "
    const val TAI_XI = "胎息: "
    const val DAY_MASTER = "日主"
    const val DA_YUN_TITLE = "大运排盘"
    const val LIU_NIAN_TITLE = "流年（当前大运）"
    const val XIAO_YUN_TITLE = "小运（当前大运）"
    const val SHICHEN_TITLE = "当日十二时辰干支与宜忌"
    const val PENG_ZU_TITLE = "彭祖百忌 · 二十八宿"

    val WU_XING = listOf("金", "水", "木", "火", "土")

    val cities: List<BirthCity> = listOf(
        BirthCity("北京", 116.4),
        BirthCity("上海", 121.5),
        BirthCity("广州", 113.3),
        BirthCity("深圳", 114.1),
        BirthCity("成都", 104.1),
        BirthCity("杭州", 120.2),
        BirthCity("西安", 108.9),
        BirthCity("武汉", 114.3),
    )

    /** 标准经线 120°E，每偏 1° 差 4 分钟。 */
    fun trueSolarOffsetMinutes(longitude: Double): Int = ((longitude - 120.0) * 4).toInt()

    fun trueSolarNote(city: BirthCity): String {
        val minutes = trueSolarOffsetMinutes(city.longitude)
        val sign = if (minutes < 0) "-" else "+"
        return "真太阳时：按${city.name}（${city.longitude}°E）校正 ${sign}${kotlin.math.abs(minutes)} 分钟"
    }

    fun compute(year: Int, month: Int, day: Int, hour: Int, minute: Int, genderMale: Boolean, city: BirthCity): GanZhiResult {
        val solar = Solar.fromYmdHms(year, month, day, hour, minute, 0)
        val lunar = solar.lunar
        val eight = lunar.eightChar
        val yun = eight.getYun(if (genderMale) 1 else 0)

        val pillars = listOf(
            pillar("年柱", eight.year, eight.yearNaYin, eight.yearShiShenGan, eight.yearHideGan, eight.yearShiShenZhi, eight.yearDiShi, eight.yearXunKong),
            pillar("月柱", eight.month, eight.monthNaYin, eight.monthShiShenGan, eight.monthHideGan, eight.monthShiShenZhi, eight.monthDiShi, eight.monthXunKong),
            pillar("日柱", eight.day, eight.dayNaYin, eight.dayShiShenGan, eight.dayHideGan, eight.dayShiShenZhi, eight.dayDiShi, eight.dayXunKong),
            pillar("时柱", eight.time, eight.timeNaYin, eight.timeShiShenGan, eight.timeHideGan, eight.timeShiShenZhi, eight.timeDiShi, eight.timeXunKong),
        )

        val counts = WU_XING.associateWith { 0 }.toMutableMap()
        listOf(eight.yearWuXing, eight.monthWuXing, eight.dayWuXing, eight.timeWuXing).forEach { wx ->
            wx.forEach { ch -> if (counts.containsKey(ch.toString())) counts[ch.toString()] = counts[ch.toString()]!! + 1 }
        }

        val daYunArr = yun.daYun
        val currentAge = java.time.LocalDate.now().year - year
        val currentIndex = daYunArr.indexOfFirst { currentAge in it.startAge..it.endAge }.coerceAtLeast(0)
        val daYun = daYunArr.mapIndexed { index, d ->
            YunLine(
                range = "${d.startAge}-${d.endAge}岁 ${d.startYear}",
                ganZhi = d.ganZhi,
                current = index == currentIndex,
            )
        }
        val current = daYunArr.getOrNull(currentIndex)
        val liuNian = current?.liuNian?.map { "${it.year} ${it.ganZhi}" } ?: emptyList()
        val xiaoYun = current?.xiaoYun?.map { "${it.year} ${it.ganZhi}" } ?: emptyList()

        val shiChen = lunar.timeZhi + "时"

        return GanZhiResult(
            solarLabel = solar.toYmd(),
            weekLabel = "星期" + solar.weekInChinese,
            lunarLabel = lunar.yearInChinese + "年" + lunar.monthInChinese + "月" + lunar.dayInChinese,
            baziLine = eight.toString(),
            shengXiao = lunar.yearShengXiao,
            xingZuo = xingZuoOf(month, day),
            shichenFull = shiChen + " " + lunar.timeInGanZhi,
            trueSolarNote = trueSolarNote(city),
            pillars = pillars,
            dayMaster = eight.dayGan + "（天干 " + eight.dayGan + " · 地支 " + eight.dayZhi + "）",
            wuXingLine = counts.entries.joinToString(" ") { "${it.key}${it.value}" },
            wuXingCount = counts,
            taiYuan = eight.taiYuan + " · " + eight.taiYuanNaYin,
            taiXi = eight.taiXi + " · " + eight.taiXiNaYin,
            mingGong = eight.mingGong + " · " + eight.mingGongNaYin,
            shenGong = eight.shenGong + " · " + eight.shenGongNaYin,
            dayLu = lunar.dayLu,
            zhiXing = lunar.zhiXing,
            yunStartLabel = String.format(
                Locale.CHINA, "起运：%d年%d月%d日%s",
                yun.startYear, yun.startMonth, yun.startDay, if (yun.isForward) "顺行" else "逆行",
            ),
            daYun = daYun,
            liuNian = liuNian,
            xiaoYun = xiaoYun,
        )
    }

    private fun pillar(
        label: String,
        ganZhi: String,
        naYin: String,
        shiShenGan: String,
        hideGan: List<String>,
        shiShenZhi: List<String>,
        diShi: String,
        xunKong: String,
    ) = Pillar(label, ganZhi, naYin, shiShenGan, hideGan, shiShenZhi, diShi, xunKong)

    /** 农历日对应的十二时辰（用于展开选择）。 */
    fun shiChenLabels(): List<String> = listOf(
        "子时 (23-01)", "丑时 (01-03)", "寅时 (03-05)", "卯时 (05-07)", "辰时 (07-09)", "巳时 (09-11)",
        "午时 (11-13)", "未时 (13-15)", "申时 (15-17)", "酉时 (17-19)", "戌时 (19-21)", "亥时 (21-23)",
    )

    fun hourOfShiChen(index: Int): Int = (index * 2 + 1) % 24

    /** 西历星座边界（APK 在 `sk4` 里自行拼接"座"字）。 */
    fun xingZuoOf(month: Int, day: Int): String {
        val signs = listOf(
            Triple(1, 20, "水瓶"), Triple(2, 19, "双鱼"), Triple(3, 21, "白羊"), Triple(4, 20, "金牛"),
            Triple(5, 21, "双子"), Triple(6, 22, "巨蟹"), Triple(7, 23, "狮子"), Triple(8, 23, "处女"),
            Triple(9, 23, "天秤"), Triple(10, 24, "天蝎"), Triple(11, 23, "射手"), Triple(12, 22, "摩羯"),
        )
        val current = signs[month - 1]
        return if (day >= current.second) current.third + "座" else {
            val previous = signs[(month + 10) % 12]
            previous.third + "座"
        }
    }
}
