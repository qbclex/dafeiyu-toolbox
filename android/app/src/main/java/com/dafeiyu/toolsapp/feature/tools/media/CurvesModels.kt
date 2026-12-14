package com.dafeiyu.toolsapp.feature.tools.media

/**
 * 曲线调色 —— `ut9` 屏；RGB 与独立通道五点曲线。
 */
object CurvesKit {
    enum class Channel(val label: String) {
        RGB("RGB"),
        RED("红"),
        GREEN("绿"),
        BLUE("蓝"),
    }

    data class CurvePreset(val label: String, val outputs: List<Int>)

    val inputs: List<Int> = listOf(0, 64, 128, 192, 255)

    val presets: List<CurvePreset> = listOf(
        CurvePreset("线性", listOf(0, 64, 128, 192, 255)),
        CurvePreset("S 曲线", listOf(0, 52, 128, 204, 255)),
        CurvePreset("胶片", listOf(12, 72, 140, 200, 242)),
        CurvePreset("提亮", listOf(0, 80, 150, 210, 255)),
        CurvePreset("压暗", listOf(0, 50, 110, 180, 243)),
    )

    const val TITLE = "曲线调色"
    const val RESET = "重置"
    const val APPLY = "应用"
    const val CHANNEL_HINT = "选择通道后拖动五个控制点"
    const val POINT_LABEL = "控制点"

    val defaultOutputs: List<Int> = presets.first().outputs

    fun buildLut(outputs: List<Int>): IntArray {
        val safe = outputs.take(5).map { it.coerceIn(0, 255) }
        val lut = IntArray(256)
        for (i in 0..255) {
            var segment = 0
            while (segment < 3 && i > inputs[segment + 1]) segment++
            val x0 = inputs[segment]
            val x1 = inputs[segment + 1]
            val y0 = safe[segment]
            val y1 = safe[segment + 1]
            val t = if (x1 == x0) 0.0 else (i - x0).toDouble() / (x1 - x0)
            lut[i] = (y0 + (y1 - y0) * t).roundToInt().coerceIn(0, 255)
        }
        return lut
    }

    fun apply(pixels: IntArray, channel: Channel, outputs: List<Int>): IntArray {
        val lut = buildLut(outputs)
        return IntArray(pixels.size) { i ->
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            var r = (c ushr 16) and 0xFF
            var g = (c ushr 8) and 0xFF
            var b = c and 0xFF
            when (channel) {
                Channel.RGB -> {
                    r = lut[r]; g = lut[g]; b = lut[b]
                }
                Channel.RED -> r = lut[r]
                Channel.GREEN -> g = lut[g]
                Channel.BLUE -> b = lut[b]
            }
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    fun isIdentity(outputs: List<Int>): Boolean = buildLut(outputs).withIndex().all { it.value == it.index }

    private fun Double.roundToInt(): Int = kotlin.math.round(this).toInt()
}
