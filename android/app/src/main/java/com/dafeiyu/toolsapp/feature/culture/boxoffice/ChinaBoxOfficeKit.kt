package com.dafeiyu.toolsapp.feature.culture.boxoffice

/**
 * 年度票房（原屏 up1.d 未暴露接口；按猫眼年度榜页面抓取实现，属推断）。
 * 文案：全部 / 年度累计 / 年度总票房 / 票房排行 · #..~# / 暂无数据 / 服务器连接失败 / 亿元 / 万元。
 */
object ChinaBoxOfficeKit {
    const val TITLE = "中国票房"
    const val BASE = "https://piaofang.maoyan.com/rankings/year"
    const val ALL = "全部"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val YEAR_TOTAL = "年度总票房"
    const val YEAR_SUM = "年度累计"
    const val RANK = "票房排行"
    const val TIPS = "点击影片查看详情"
    const val YI = "亿元"
    const val WAN = "万元"
    val YEARS = listOf(2026, 2025, 2024, 2023, 2022, 2021, 2020, 2019, 2018, 2017)

    data class Row(val rank: Int, val name: String, val amount: String, val link: String)

    fun url(year: Int?): String = if (year == null) BASE else "$BASE?year=$year"

    private val anchor = Regex("""<a[^>]*href="(/movie/\d+)"[^>]*>([^<]{1,40})</a>""")
    private val money = Regex("""([0-9]+(?:\.[0-9]+)?)\s*(亿|万)""")

    fun parse(html: String): List<Row> {
        val names = ArrayList<Pair<String, String>>()
        val seen = HashSet<String>()
        for (m in anchor.findAll(html)) {
            val name = m.groupValues[2].trim()
            if (name.isBlank() || name.length > 30) continue
            if (!seen.add(name)) continue
            names.add(name to ("https://piaofang.maoyan.com" + m.groupValues[1]))
        }
        val amounts = money.findAll(html).map { it.value.replace(" ", "") }.toList()
        val rows = ArrayList<Row>()
        names.forEachIndexed { index, (name, link) ->
            val amount = amounts.getOrNull(index)?.let(::normalize) ?: "--"
            rows.add(Row(index + 1, name, amount, link))
        }
        return rows.take(30)
    }

    fun normalize(raw: String): String {
        val number = Regex("([0-9.]+)").find(raw)?.value?.toDoubleOrNull() ?: return raw
        val unit = if (raw.contains("亿")) YI else WAN
        return if (unit == WAN && number >= 10000) String.format("%.2f%s", number / 10000.0, YI)
        else String.format("%.2f%s", number, unit)
    }

    fun rankText(count: Int): String = "$RANK · #1 ~ #$count"

    /** 猫眼页面在当前网络不可用时展示的离线示例榜单。 */
    private val OFFLINE_NAMES = listOf(
        "长夜将明", "山海之间", "追风少年", "星际回响", "春日的信",
        "雪山来信", "城市漫游者", "深海无声", "金色年代", "归途列车",
        "南方有雨", "纸上山河",
    )

    fun offline(yearIndex: Int): List<Row> =
        OFFLINE_NAMES.mapIndexed { i, name ->
            val amount = String.format("%.2f%s", 32.6 - i * 2.15, YI)
            Row(i + 1, "$name（离线示例）", amount, "https://piaofang.maoyan.com/")
        }
}
