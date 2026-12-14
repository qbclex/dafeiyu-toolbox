package com.dafeiyu.toolsapp.feature.tools.color

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Rgb(val r: Int, val g: Int, val b: Int)

data class Cmyk(val c: Float, val m: Float, val y: Float, val k: Float)

data class Hsv(val h: Float, val s: Float, val v: Float)

/**
 * U = RGB→CMYK，W = RGB→HSV，J/K = 一位小数格式化，R/S = 输入校验，
 * h/j/k/l = 四组输入的分发（HEX / CMYK / HSV / RGB）。
 */
object ColorCore {

    /** pr6.J / pr6.K：四舍五入到一位小数，整数则省略 ".0"。 */
    fun formatOneDecimal(value: Float): String {
        val rounded = (value * 10f).roundToInt() / 10f
        val whole = rounded.toInt()
        return if (rounded == whole.toFloat()) whole.toString()
        else String.format(Locale.US, "%.1f", rounded)
    }

    /** pr6.R：去空白、去 "%"，解析为 [0, max] 内的浮点数。 */
    fun parsePercent(raw: String, max: Float): Float? {
        val text = raw.trim().replace("%", "")
        if (text.isEmpty()) return null
        val value = text.toFloatOrNull() ?: return null
        return if (value >= 0f && value <= max) value else null
    }

    /** pr6.S：去空白，解析为 [0, 255] 内的整数。 */
    fun parseByte(raw: String): Int? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val value = text.toIntOrNull() ?: return null
        return if (value in 0..255) value else null
    }

    /** pr6.h：去掉 # / 0x / 0X 前缀，3 位缩写逐字符展开，最终须为 6 位十六进制。 */
    fun normalizeHex(raw: String): String? {
        var text = raw.trim()
        for (prefix in listOf("#", "0x", "0X")) {
            if (text.startsWith(prefix)) text = text.substring(prefix.length)
        }
        if (text.length == 3 && text.all { it.isHexDigit() }) {
            text = text.map { "$it$it" }.joinToString("")
        }
        if (text.length != 6 || !text.all { it.isHexDigit() }) return null
        return text.uppercase(Locale.US)
    }

    private fun Char.isHexDigit(): Boolean =
        this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    fun hexToRgb(hex: String): Rgb {
        val value = hex.toInt(16)
        return Rgb((value shr 16) and 0xFF, (value shr 8) and 0xFF, value and 0xFF)
    }

    /** pr6.V："#%02X%02X%02X"。 */
    fun hexOf(rgb: Rgb): String =
        String.format(Locale.US, "#%02X%02X%02X", rgb.r, rgb.g, rgb.b)

    /** ColorPickerTool 的 ARGB 复制格式："#%08X"。 */
    fun argbOf(rgb: Rgb, alpha: Int = 255): String =
        String.format(Locale.US, "#%08X", (alpha shl 24) or (rgb.r shl 16) or (rgb.g shl 8) or rgb.b)

    fun rgbText(rgb: Rgb): String = "rgb(${rgb.r}, ${rgb.g}, ${rgb.b})"

    /** uc.hsv：hsv(H°, S%, V%)，H 用 J 格式，S/V 用 K 格式。 */
    fun hsvText(h: Float, sPercent: Float, vPercent: Float): String =
        "hsv(${formatOneDecimal(h)}°, ${formatOneDecimal(sPercent)}%, ${formatOneDecimal(vPercent)}%)"

    /** uc.cmyk：cmyk(C%, M%, Y%, K%)，四项均为 K 格式。 */
    fun cmykText(cmyk: Cmyk): String =
        "cmyk(${formatOneDecimal(cmyk.c)}%, ${formatOneDecimal(cmyk.m)}%, " +
            "${formatOneDecimal(cmyk.y)}%, ${formatOneDecimal(cmyk.k)}%)"

    /** pr6.U：RGB→CMYK，K≥0.9999 时直接 (0,0,0,100)。 */
    fun rgbToCmyk(rgb: Rgb): Cmyk {
        val r = rgb.r / 255f
        val g = rgb.g / 255f
        val b = rgb.b / 255f
        val k = 1f - max(r, max(g, b))
        if (k >= 0.9999f) return Cmyk(0f, 0f, 0f, 100f)
        val d = 1f - k
        fun component(v: Float) = (((1f - v - k) / d) * 100f).coerceIn(0f, 100f)
        return Cmyk(component(r), component(g), component(b), k * 100f)
    }

    /** pr6.j：CMYK→RGB，r=(1-c)(1-k)·255。 */
    fun cmykToRgb(c: Float, m: Float, y: Float, k: Float): Rgb {
        val kf = 1f - (k / 100f).coerceIn(0f, 1f)
        fun channel(value: Float) =
            ((1f - (value / 100f).coerceIn(0f, 1f)) * kf * 255f).roundToInt().coerceIn(0, 255)
        return Rgb(channel(c), channel(m), channel(y))
    }

    /** pr6.W：RGB→HSV，返回 H 0..360、S/V 0..100。 */
    fun rgbToHsv(rgb: Rgb): Hsv {
        val r = rgb.r / 255f
        val g = rgb.g / 255f
        val b = rgb.b / 255f
        val maxV = max(r, max(g, b))
        val minV = min(r, min(g, b))
        val delta = maxV - minV
        val hue = when {
            delta == 0f -> 0f
            maxV == r -> 60f * (((g - b) / delta) % 6f)
            maxV == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        val h = if (hue < 0f) hue + 360f else hue
        val s = if (maxV == 0f) 0f else delta / maxV
        return Hsv(h.coerceIn(0f, 360f), s * 100f, maxV * 100f)
    }

    /** pr6.k：HSV→RGB，S/V 为百分比。 */
    fun hsvToRgb(h: Float, sPercent: Float, vPercent: Float): Rgb {
        val c = (vPercent / 100f) * (sPercent / 100f)
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = vPercent / 100f - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun channel(value: Float) = ((value + m) * 255f).roundToInt().coerceIn(0, 255)
        return Rgb(channel(r1), channel(g1), channel(b1))
    }

    /** 调色板的 HSV 取色：h 角度、s/v/alpha 均为 0..1。 */
    fun hsvToArgb(h: Float, s: Float, v: Float, alpha: Float = 1f): Int {
        val rgb = hsvToRgb(h, s * 100f, v * 100f)
        val a = (alpha * 255f).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (rgb.r shl 16) or (rgb.g shl 8) or rgb.b
    }

    fun rgbOf(argb: Long): Rgb =
        Rgb(((argb shr 16) and 0xFF).toInt(), ((argb shr 8) and 0xFF).toInt(), (argb and 0xFF).toInt())

    fun hexOfArgb(argb: Long): String = hexOf(rgbOf(argb))

    /** 16 进制种子色输入：允许 3 位缩写，返回 0xFFRRGGBB。 */
    fun seedFromInput(text: String): Long? {
        val hex = normalizeHex(text) ?: return null
        return 0xFF000000L or hex.toLong(16)
    }
}
