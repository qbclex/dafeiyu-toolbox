package com.dafeiyu.toolsapp.feature.tools.time

import com.nlf.calendar.Solar

/** 命盘的一宫。 */
data class Palace(
    val name: String,
    val zhi: String,
    val stars: List<StarPlacement>,
)

data class StarPlacement(val name: String, val hua: String?)

data class ZiWeiChart(
    val lunarLabel: String,
    val bazi: String,
    val mingZhu: String,
    val shenZhu: String,
    val ju: String,
    val yinYang: String,
    val mingIndex: Int,
    val shenIndex: Int,
    val palaces: List<Palace>,
    val huaLine: String,
    val pattern: String,
)

object ZiWeiKit {
    val ZHI = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    val PALACE_NAMES = listOf(
        "命宫", "兄弟宫", "夫妻宫", "子女宫", "财帛宫", "疾厄宫",
        "迁移宫", "交友宫", "官禄宫", "田宅宫", "福德宫", "父母宫",
    )
    private val ZIWEI_GROUP = listOf(
        "紫微" to 0, "天机" to -1, "太阳" to -3, "武曲" to -4, "天同" to -5, "廉贞" to -8,
    )
    private val TIANFU_GROUP = listOf(
        "天府" to 0, "太阴" to 1, "贪狼" to 2, "巨门" to 3, "天相" to 4,
        "天梁" to 5, "七杀" to 6, "破军" to 10,
    )
    private val GAN = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")

    /** 60 甲子纳音五行，每两个干支一组。 */
    private val NA_YIN_WU_XING = listOf(
        "金", "火", "木", "土", "金", "火", "水", "土", "金", "木",
        "水", "土", "火", "木", "水", "金", "火", "木", "土", "金",
        "火", "水", "土", "金", "木", "水", "土", "火", "木", "水",
    )

    /** 五虎遁：年干 → 寅宫天干下标。 */
    private fun yinGanOf(yearGanIndex: Int): Int = listOf(2, 4, 6, 8, 0)[yearGanIndex % 5]

    /** 命宫：寅起正月顺数至生月，再逆数至生时。 */
    fun mingIndex(lunarMonth: Int, hourZhiIndex: Int): Int = fix(2 + (lunarMonth - 1) - hourZhiIndex)

    /** 身宫：顺数至生时。 */
    fun shenIndex(lunarMonth: Int, hourZhiIndex: Int): Int = fix(2 + (lunarMonth - 1) + hourZhiIndex)

    /**
     * 紫微星宫位（子=0）：农历日 ÷ 局数，整除顺数商；
     * 不整除借最小整数，补数奇则商减、偶则商加，≤0 加 12，再从寅宫起数。
     */
    fun ziweiIndex(lunarDay: Int, ju: Int): Int {
        var result: Int
        val remainder = lunarDay % ju
        if (remainder == 0) {
            result = lunarDay / ju
        } else {
            val borrow = ju - remainder
            val quotient = (lunarDay + borrow) / ju
            result = if (borrow % 2 == 0) quotient + borrow else quotient - borrow
            if (result <= 0) result += 12
        }
        return fix(2 + result - 1)
    }

    /** 天府与紫微关于寅申轴对称。 */
    fun tianfuIndex(ziwei: Int): Int = fix(4 - ziwei)

    fun juOf(mingIdx: Int, yearGanIndex: Int): String {
        val palaceGan = (yinGanOf(yearGanIndex) + (mingIdx - 2 + 12) % 12) % 10
        val sexagenary = ((6 * palaceGan - 5 * mingIdx) % 60 + 60) % 60
        val wuXing = NA_YIN_WU_XING[sexagenary / 2]
        return when (wuXing) {
            "水" -> "水二局"
            "木" -> "木三局"
            "金" -> "金四局"
            "土" -> "土五局"
            else -> "火六局"
        }
    }

    fun juNumber(ju: String): Int = when (ju) {
        "水二局" -> 2
        "木三局" -> 3
        "金四局" -> 4
        "土五局" -> 5
        else -> 6
    }

    private val HUA_TABLE: Map<String, List<String>> = mapOf(
        "甲" to listOf("廉贞", "破军", "武曲", "太阳"),
        "乙" to listOf("天机", "天梁", "紫微", "太阴"),
        "丙" to listOf("天同", "天机", "文昌", "廉贞"),
        "丁" to listOf("太阴", "天同", "天机", "巨门"),
        "戊" to listOf("贪狼", "太阴", "右弼", "天机"),
        "己" to listOf("武曲", "贪狼", "天梁", "文曲"),
        "庚" to listOf("太阳", "武曲", "太阴", "天同"),
        "辛" to listOf("巨门", "太阳", "文曲", "文昌"),
        "壬" to listOf("天梁", "紫微", "左辅", "武曲"),
        "癸" to listOf("破军", "巨门", "太阴", "贪狼"),
    )
    private val HUA_NAMES = listOf("禄", "权", "科", "忌")

    fun huaMap(yearGan: String): Map<String, String> {
        val list = HUA_TABLE[yearGan] ?: return emptyMap()
        return list.zip(HUA_NAMES).toMap()
    }

    fun mingZhuOf(zhiIndex: Int): String = when (zhiIndex) {
        0 -> "贪狼"
        1, 11 -> "巨门"
        2, 10 -> "禄存"
        3, 9 -> "文曲"
        4, 8 -> "廉贞"
        5, 7 -> "武曲"
        else -> "破军"
    }

    fun shenZhuOf(yearZhiIndex: Int): String = when (yearZhiIndex) {
        0, 6 -> "火星"
        1, 7 -> "天相"
        2, 8 -> "天梁"
        3, 9 -> "天同"
        4, 10 -> "文昌"
        else -> "天机"
    }

    fun compute(solarYear: Int, solarMonth: Int, solarDay: Int, hour: Int, male: Boolean): ZiWeiChart {
        val lunar = Solar.fromYmdHms(solarYear, solarMonth, solarDay, hour, 0, 0).lunar
        val lunarMonth = lunar.month
        val hourZhi = ((hour + 1) % 24) / 2
        val yearGan = lunar.yearGan
        val yearGanIndex = GAN.indexOf(yearGan).coerceAtLeast(0)
        val yearZhiIndex = ZHI.indexOf(lunar.yearZhi).coerceAtLeast(0)

        val ming = mingIndex(lunarMonth, hourZhi)
        val shen = shenIndex(lunarMonth, hourZhi)
        val ju = juOf(ming, yearGanIndex)
        val juNumberValue = juNumber(ju)
        val ziwei = ziweiIndex(lunar.day, juNumberValue)
        val tianfu = tianfuIndex(ziwei)

        val starAt = mutableMapOf<Int, MutableList<StarPlacement>>()
        ZIWEI_GROUP.forEach { (name, offset) ->
            starAt.getOrPut(fix(ziwei + offset)) { mutableListOf() } += StarPlacement(name, null)
        }
        TIANFU_GROUP.forEach { (name, offset) ->
            starAt.getOrPut(fix(tianfu + offset)) { mutableListOf() } += StarPlacement(name, null)
        }

        val hua = huaMap(yearGan)
        val placements = mutableMapOf<Int, MutableList<StarPlacement>>()
        starAt.forEach { (index, stars) ->
            placements[index] = stars.map { StarPlacement(it.name, hua[it.name]) }.toMutableList()
        }

        val palaces = (0 until 12).map { palaceIndex ->
            val nameIdx = fix(ming - palaceIndex)
            Palace(
                name = PALACE_NAMES[nameIdx],
                zhi = ZHI[palaceIndex],
                stars = placements[palaceIndex]?.toList() ?: emptyList(),
            )
        }

        val samePalace = fix(tianfu - ziwei) == 0
        val pattern = if (samePalace) "紫府同宫格（尊荣兼备，福禄寿全）" else ""

        return ZiWeiChart(
            lunarLabel = "${lunar.yearInChinese}年${lunar.monthInChinese}月${lunar.dayInChinese} ${lunar.timeZhi}时",
            bazi = lunar.eightChar.toString(),
            mingZhu = mingZhuOf(ming),
            shenZhu = shenZhuOf(yearZhiIndex),
            ju = ju,
            yinYang = (if (yearGanIndex % 2 == 0) "阳" else "阴") + (if (male) "男" else "女"),
            mingIndex = ming,
            shenIndex = shen,
            palaces = palaces,
            huaLine = hua.entries.joinToString(" ") { "${it.key}${it.value}" },
            pattern = pattern,
        )
    }

    private fun fix(index: Int): Int = ((index % 12) + 12) % 12
}
