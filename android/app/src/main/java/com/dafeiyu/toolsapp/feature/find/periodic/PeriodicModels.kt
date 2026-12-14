package com.dafeiyu.toolsapp.feature.find.periodic

/**
 * 元素周期表 —— `mn8.a` 屏；数据来自资产 `periodic_table/elements.json`（118 项，已生成为 PeriodicData）。
 * 支持按名称、英文名、符号、序数搜索；属性含熔点/沸点/密度/电负性等。
 */

object PeriodicKit {
    const val TITLE = "元素周期表"
    const val SEARCH_HINT = "名称、符号或序数"
    const val SEARCH_TITLE = "搜索元素"
    const val CLEAR = "清空搜索内容"
    const val CANCEL = "取消搜索"
    const val SOURCE = "数据来源"
    const val SOURCE_NOTE = "数据来源及说明"
    const val EMPTY = "没有匹配的元素"
    const val ZOOM_IN = "放大"
    const val ZOOM_OUT = "缩小"
    const val RADIUS = "半径"
    const val ELECTRONEGATIVITY = "电负性"
    const val IONIZATION = "电离能"
    const val MELT = "熔点"
    const val BOIL = "沸点"
    const val DENSITY = "密度"
    const val STANDARD = "标准"
    const val DISCOVERED = "发现者"

    val categories: List<String> = listOf(
        "碱金属", "碱土金属", "过渡金属", "后过渡金属", "类金属",
        "非金属", "卤素", "稀有气体", "镧系", "锕系",
    )

    fun all(): List<Element> = PeriodicData.elements

    fun byNumber(number: Int): Element? = PeriodicData.elements.firstOrNull { it.number == number }

    fun search(query: String): List<Element> {
        val q = query.trim()
        if (q.isEmpty()) return PeriodicData.elements
        return PeriodicData.elements.filter { element ->
            element.name.contains(q, ignoreCase = true) ||
                element.nameEn.contains(q, ignoreCase = true) ||
                element.symbol.equals(q, ignoreCase = true) ||
                element.number.toString() == q
        }
    }

    fun categoryColor(category: String): Long = when (category) {
        "碱金属" -> 0xFFEF9A9A
        "碱土金属" -> 0xFFFFCC80
        "过渡金属" -> 0xFFFFF59D
        "后过渡金属" -> 0xFFC5E1A5
        "类金属" -> 0xFF80CBC4
        "非金属" -> 0xFF90CAF9
        "卤素" -> 0xFFB39DDB
        "稀有气体" -> 0xFFF48FB1
        "镧系" -> 0xFFBCAAA4
        "锕系" -> 0xFFB0BEC5
        else -> 0xFFE0E0E0
    }

    fun temperature(value: Double?): String = when {
        value == null -> "—"
        value <= 0 -> "%.2f K".format(value)
        else -> "%.2f K / %.1f °C".format(value, value - 273.15)
    }

    fun density(value: Double?): String = if (value == null) "—" else "%.3f g/cm³".format(value)

    fun mass(element: Element): String = "%.3f".format(element.atomicMass).trimEnd('0').trimEnd('.')

    fun propertyLines(element: Element): List<Pair<String, String>> = listOf(
        MELT to temperature(element.melt),
        BOIL to temperature(element.boil),
        DENSITY to density(element.density),
        STANDARD to element.phase.ifBlank { "—" },
        DISCOVERED to element.discoveredBy.ifBlank { "—" },
    )
}
