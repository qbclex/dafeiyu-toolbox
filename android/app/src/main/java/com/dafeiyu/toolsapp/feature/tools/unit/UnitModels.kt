package com.dafeiyu.toolsapp.feature.tools.unit

import java.math.BigDecimal
import java.math.MathContext

/** 计算器式单位换算 —— `sp6` 三张表 + `rp6` 默认值/固定位。 */
data class UnitDef(
    val id: String,
    val label: String,
    val symbol: String,
    val category: String,
    val factor: BigDecimal,
)

data class UnitBoard(
    val id: String,
    val title: String,
    val clipboardLabel: String,
    val units: List<UnitDef>,
    val defaultFromId: String,
    val defaultToId: String,
    val defaultPinnedIds: List<String>,
) {
    fun unit(id: String): UnitDef = units.first { it.id == id }
    fun pinned(): List<UnitDef> = defaultPinnedIds.mapNotNull { id -> units.firstOrNull { it.id == id } }
    val from: UnitDef get() = unit(defaultFromId)
    val to: UnitDef get() = unit(defaultToId)
}

object UnitConverter {
    const val COPIED_RESULT = "已复制结果"
    const val COPIED_EXPRESSION = "已复制算式"
    const val FROM_LABEL = "从"
    const val TO_LABEL = "换成"
    val CONTEXT = MathContext(20)

    fun convert(value: BigDecimal, from: UnitDef, to: UnitDef): BigDecimal =
        value.multiply(from.factor).divide(to.factor, CONTEXT)

    fun format(value: BigDecimal): String {
        val stripped = value.stripTrailingZeros()
        val text = stripped.toPlainString()
        if (text.length <= 24) return text
        return stripped.round(MathContext(12)).toString()
    }

    fun expression(value: String, from: UnitDef, to: UnitDef): String =
        "$value ${from.symbol} = ${format(convert(BigDecimal(value), from, to))} ${to.symbol}"

    val length: UnitBoard = UnitBoard(
        id = "length",
        title = "长度换算",
        clipboardLabel = "长度换算",
        units = listOf(
            UnitDef("NANOMETRE", "纳米", "nm", "公制", BigDecimal("0.000000001")),
            UnitDef("MICROMETRE", "微米", "µm", "公制", BigDecimal("0.000001")),
            UnitDef("MILLIMETRE", "毫米", "mm", "公制", BigDecimal("0.001")),
            UnitDef("CENTIMETRE", "厘米", "cm", "公制", BigDecimal("0.01")),
            UnitDef("DECIMETRE", "分米", "dm", "公制", BigDecimal("0.1")),
            UnitDef("METRE", "米", "m", "公制", BigDecimal("1")),
            UnitDef("KILOMETRE", "千米", "km", "公制", BigDecimal("1000")),
            UnitDef("MIL", "密耳", "mil", "英制", BigDecimal("0.0000254")),
            UnitDef("EIGHTH_INCH", "英分", "⅛ in", "英制", BigDecimal("0.003175")),
            UnitDef("INCH", "英寸", "in", "英制", BigDecimal("0.0254")),
            UnitDef("FOOT", "英尺", "ft", "英制", BigDecimal("0.3048")),
            UnitDef("SURVEY_FOOT", "测量英尺", "ftUS", "英制", BigDecimal("0.3048006096012192")),
            UnitDef("YARD", "码", "yd", "英制", BigDecimal("0.9144")),
            UnitDef("ROD", "杆", "rd", "英制", BigDecimal("5.0292")),
            UnitDef("CHAIN", "测链", "ch", "英制", BigDecimal("20.1168")),
            UnitDef("FURLONG", "弗隆", "fur", "英制", BigDecimal("201.168")),
            UnitDef("MILE", "英里", "mi", "英制", BigDecimal("1609.344")),
            UnitDef("LEAGUE", "里格", "lea", "英制", BigDecimal("4828.032")),
            UnitDef("FATHOM", "英寻", "ftm", "航海", BigDecimal("1.8288")),
            UnitDef("CABLE", "缆", "cb", "航海", BigDecimal("185.2")),
            UnitDef("NAUTICAL_MILE", "海里", "nmi", "航海", BigDecimal("1852")),
            UnitDef("CHINESE_HAO", "市毫", "毫", "市制", BigDecimal("0.000033333333333333336")),
            UnitDef("CHINESE_LI_SHORT", "市厘", "厘", "市制", BigDecimal("0.0003333333333333333")),
            UnitDef("CHINESE_FEN", "市分", "分", "市制", BigDecimal("0.0033333333333333335")),
            UnitDef("CHINESE_CUN", "市寸", "寸", "市制", BigDecimal("0.03333333333333333")),
            UnitDef("CHINESE_CHI", "市尺", "尺", "市制", BigDecimal("0.3333333333333333")),
            UnitDef("CHINESE_ZHANG", "市丈", "丈", "市制", BigDecimal("3.3333333333333335")),
            UnitDef("CHINESE_YIN", "市引", "引", "市制", BigDecimal("33.333333333333336")),
            UnitDef("CHINESE_LI", "市里", "里", "市制", BigDecimal("500")),
            UnitDef("JAPANESE_SHAKU", "日尺", "尺", "日制", BigDecimal("0.30303030303030304")),
            UnitDef("JAPANESE_KEN", "间", "間", "日制", BigDecimal("1.8181818181818181")),
            UnitDef("JAPANESE_CHO", "町", "町", "日制", BigDecimal("109.0909090909091")),
            UnitDef("JAPANESE_RI", "日里", "里", "日制", BigDecimal("3927.2727272727275")),
            UnitDef("TWIP", "缇", "twip", "排版", BigDecimal("0.00001763888888888889")),
            UnitDef("CSS_PIXEL", "CSS 像素", "px", "排版", BigDecimal("0.0002645833333333333")),
            UnitDef("POINT", "点", "pt", "排版", BigDecimal("0.00035277777777777776")),
            UnitDef("PICA", "派卡", "pica", "排版", BigDecimal("0.004233333333333334")),
            UnitDef("LIGHT_SECOND", "光秒", "ls", "天文", BigDecimal("299792458")),
            UnitDef("LIGHT_MINUTE", "光分", "lmin", "天文", BigDecimal("17987547480")),
            UnitDef("ASTRONOMICAL_UNIT", "天文单位", "au", "天文", BigDecimal("149597870700")),
            UnitDef("LIGHT_YEAR", "光年", "ly", "天文", BigDecimal("9460730472580800")),
            UnitDef("PARSEC", "秒差距", "pc", "天文", BigDecimal("30856775814913673")),
            UnitDef("PLANCK_LENGTH", "普朗克长度", "ℓP", "微观", BigDecimal("1.616255E-35")),
            UnitDef("FEMTOMETRE", "费米", "fm", "微观", BigDecimal("1E-15")),
            UnitDef("PICOMETRE", "皮米", "pm", "微观", BigDecimal("1E-12")),
            UnitDef("BOHR_RADIUS", "玻尔半径", "a₀", "微观", BigDecimal("5.29177210544E-11")),
            UnitDef("ANGSTROM", "埃", "Å", "微观", BigDecimal("1E-10")),
        ),
        defaultFromId = "METRE",
        defaultToId = "CENTIMETRE",
        defaultPinnedIds = listOf("MILLIMETRE", "CENTIMETRE", "METRE", "KILOMETRE", "INCH", "FOOT", "MILE", "CHINESE_CHI"),
    )

    val mass: UnitBoard = UnitBoard(
        id = "mass",
        title = "重量换算",
        clipboardLabel = "重量换算",
        units = listOf(
            UnitDef("FEMTOGRAM", "飞克", "fg", "公制", BigDecimal("0.000000000000000001")),
            UnitDef("PICOGRAM", "皮克", "pg", "公制", BigDecimal("0.000000000000001")),
            UnitDef("NANOGRAM", "纳克", "ng", "公制", BigDecimal("0.000000000001")),
            UnitDef("MICROGRAM", "微克", "μg", "公制", BigDecimal("0.000000001")),
            UnitDef("MILLIGRAM", "毫克", "mg", "公制", BigDecimal("0.000001")),
            UnitDef("GRAM", "克", "g", "公制", BigDecimal("0.001")),
            UnitDef("KILOGRAM", "千克/公斤", "kg", "公制", BigDecimal("1")),
            UnitDef("QUINTAL", "公担", "q", "公制", BigDecimal("100")),
            UnitDef("TONNE", "吨", "t", "公制", BigDecimal("1000")),
            UnitDef("GRAIN", "格令", "gr", "英制", BigDecimal("0.00006479891")),
            UnitDef("DRAM", "打兰", "dr", "英制", BigDecimal("0.0017718451953125")),
            UnitDef("OUNCE", "盎司", "oz", "英制", BigDecimal("0.028349523125")),
            UnitDef("POUND", "磅", "lb", "英制", BigDecimal("0.45359237")),
            UnitDef("STONE", "英石", "st", "英制", BigDecimal("6.35029318")),
            UnitDef("SHORT_TON", "短吨(美吨)", "ton", "英制", BigDecimal("907.18474")),
            UnitDef("LONG_TON", "长吨(英吨)", "lt", "英制", BigDecimal("1016.0469088")),
            UnitDef("TROY_OUNCE", "金衡盎司", "oz t", "金衡", BigDecimal("0.0311034768")),
            UnitDef("TROY_POUND", "金衡磅", "lb t", "金衡", BigDecimal("0.3732417216")),
            UnitDef("CARAT", "克拉", "ct", "宝石", BigDecimal("0.0002")),
            UnitDef("DAN", "担", "担", "市制", BigDecimal("50")),
            UnitDef("JIN", "斤", "斤", "市制", BigDecimal("0.5")),
            UnitDef("LIANG", "两", "两", "市制", BigDecimal("0.05")),
            UnitDef("QIAN", "钱", "钱", "市制", BigDecimal("0.005")),
            UnitDef("FEN", "分(市制)", "分", "市制", BigDecimal("0.0005")),
            UnitDef("LI", "厘", "厘", "市制", BigDecimal("0.00005")),
            UnitDef("HAO", "毫", "毫", "市制", BigDecimal("0.000005")),
            UnitDef("KAN", "貫", "貫", "日制", BigDecimal("3.75")),
            UnitDef("KIN", "斤(日本)", "斤", "日制", BigDecimal("0.6")),
            UnitDef("RYO", "両(日本)", "両", "日制", BigDecimal("0.0375")),
            UnitDef("MOMME", "匁", "匁", "日制", BigDecimal("0.00375")),
            UnitDef("PUD", "普特", "пуд", "俄国", BigDecimal("16.3807")),
            UnitDef("ZOLOTNIK", "佐洛特尼克", "золот", "俄国", BigDecimal("0.004265754")),
            UnitDef("SCRUPLE", "斯克鲁普尔", "scr", "药衡", BigDecimal("0.0012959782")),
            UnitDef("APOTHECARY_OUNCE", "药衡盎司", "oz ap", "药衡", BigDecimal("0.0311034768")),
            UnitDef("APOTHECARY_POUND", "药衡磅", "lb ap", "药衡", BigDecimal("0.3732417216")),
            UnitDef("APOTHECARY_GRAIN", "格令(英制)", "gr", "药衡", BigDecimal("0.00006479891")),
            UnitDef("DALTON", "道尔顿/u", "Da", "微观", BigDecimal("1.66053906660E-27")),
        ),
        defaultFromId = "KILOGRAM",
        defaultToId = "GRAM",
        defaultPinnedIds = listOf("MILLIGRAM", "GRAM", "KILOGRAM", "TONNE", "POUND", "OUNCE", "JIN", "CARAT"),
    )

    val volume: UnitBoard = UnitBoard(
        id = "volume",
        title = "体积换算",
        clipboardLabel = "体积换算",
        units = listOf(
            UnitDef("CUBIC_MILLIMETRE", "立方毫米", "mm³", "公制", BigDecimal("0.000001")),
            UnitDef("MILLILITRE", "毫升", "mL", "公制", BigDecimal("0.001")),
            UnitDef("CUBIC_CENTIMETRE", "立方厘米", "cm³", "公制", BigDecimal("0.001")),
            UnitDef("CENTILITRE", "厘升", "cL", "公制", BigDecimal("0.01")),
            UnitDef("DECILITRE", "分升", "dL", "公制", BigDecimal("0.1")),
            UnitDef("LITRE", "升", "L", "公制", BigDecimal("1")),
            UnitDef("KILOLITRE", "千升", "kL", "公制", BigDecimal("1000")),
            UnitDef("CUBIC_METRE", "立方米", "m³", "公制", BigDecimal("1000")),
            UnitDef("US_FLUID_DRAM", "液打兰(美)", "fl dr", "英制", BigDecimal("0.0036966911953125")),
            UnitDef("US_TEASPOON", "茶匙(美)", "tsp", "英制", BigDecimal("0.00492892159375")),
            UnitDef("US_TABLESPOON", "汤匙(美)", "tbsp", "英制", BigDecimal("0.01478676478125")),
            UnitDef("IMPERIAL_FLUID_OUNCE", "液盎司(英)", "fl oz", "英制", BigDecimal("0.0284130625")),
            UnitDef("US_FLUID_OUNCE", "液盎司(美)", "fl oz", "英制", BigDecimal("0.0295735295625")),
            UnitDef("US_CUP", "杯(美)", "cup", "英制", BigDecimal("0.2365882365")),
            UnitDef("US_PINT", "品脱(美)", "pt", "英制", BigDecimal("0.473176473")),
            UnitDef("IMPERIAL_PINT", "品脱(英)", "pt", "英制", BigDecimal("0.56826125")),
            UnitDef("US_QUART", "夸脱(美)", "qt", "英制", BigDecimal("0.946352946")),
            UnitDef("IMPERIAL_QUART", "夸脱(英)", "qt", "英制", BigDecimal("1.1365225")),
            UnitDef("US_GALLON", "加仑(美)", "gal", "英制", BigDecimal("3.785411784")),
            UnitDef("IMPERIAL_GALLON", "加仑(英)", "gal", "英制", BigDecimal("4.54609")),
            UnitDef("US_PECK", "配克(美)", "pk", "英制", BigDecimal("8.80976754172")),
            UnitDef("IMPERIAL_PECK", "配克(英)", "pk", "英制", BigDecimal("9.09218")),
            UnitDef("US_BUSHEL", "蒲式耳(美)", "bu", "英制", BigDecimal("35.23907016688")),
            UnitDef("IMPERIAL_BUSHEL", "蒲式耳(英)", "bu", "英制", BigDecimal("36.36872")),
            UnitDef("OIL_BARREL", "桶(石油)", "bbl", "英制", BigDecimal("158.987294928")),
            UnitDef("SHI", "石", "石", "市制", BigDecimal("100")),
            UnitDef("DOU", "斗", "斗", "市制", BigDecimal("10")),
            UnitDef("SHENG", "升(市制)", "升", "市制", BigDecimal("1")),
            UnitDef("GE", "合", "合", "市制", BigDecimal("0.1")),
            UnitDef("SHAO", "勺", "勺", "市制", BigDecimal("0.01")),
            UnitDef("CUO", "撮", "撮", "市制", BigDecimal("0.001")),
            UnitDef("CUBIC_CHI", "立方尺", "尺³", "市制", BigDecimal("37.037037037037")),
            UnitDef("CUBIC_CUN", "立方寸", "寸³", "市制", BigDecimal("0.037037037037")),
            UnitDef("SHO", "勺(日本)", "勺", "日制", BigDecimal("0.018039")),
            UnitDef("GO", "合(日本)", "合", "日制", BigDecimal("0.18039")),
            UnitDef("SHO_LITRE", "升(日本)", "升", "日制", BigDecimal("1.8039")),
            UnitDef("TO", "斗(日本)", "斗", "日制", BigDecimal("18.039")),
            UnitDef("KOKU", "石(日本)", "石", "日制", BigDecimal("180.39")),
            UnitDef("CUBIC_INCH", "立方英寸", "in³", "工程", BigDecimal("0.016387064")),
            UnitDef("CUBIC_FOOT", "立方英尺", "ft³", "工程", BigDecimal("28.316846592")),
            UnitDef("CUBIC_YARD", "立方码", "yd³", "工程", BigDecimal("764.554857984")),
            UnitDef("ACRE_FOOT", "英亩·英尺", "acre·ft", "工程", BigDecimal("1233481.83754752")),
        ),
        defaultFromId = "LITRE",
        defaultToId = "MILLILITRE",
        defaultPinnedIds = listOf("MILLILITRE", "LITRE", "CUBIC_METRE", "US_GALLON", "US_CUP", "SHI"),
    )

    val all: List<UnitBoard> = listOf(length, mass, volume)
}
