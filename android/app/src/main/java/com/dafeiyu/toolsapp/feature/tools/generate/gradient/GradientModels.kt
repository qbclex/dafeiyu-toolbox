package com.dafeiyu.toolsapp.feature.tools.generate.gradient

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** 弥散渐变 —— `mnb`：线性/径向/扫角/四色网格 + 6 款大师弥散配色。 */
object GradientKit {
    enum class Mode(val label: String) {
        LINEAR("线性"),
        RADIAL("径向"),
        SWEEP("扫角"),
        MESH("四色网格"),
    }

    data class Palette(val name: String, val colors: List<Int>)

    const val TITLE = "弥散渐变"
    const val ANGLE = "渐变旋转角度"
    const val EXPORT = "导出 PNG"

    val palettes: List<Palette> = listOf(
        Palette("大肥鱼极光", listOf(0xFF0F2027.toInt(), 0xFF2C5364.toInt(), 0xFF00C9A7.toInt(), 0xFF845EC2.toInt())),
        Palette("落日弥散", listOf(0xFFFF6B6B.toInt(), 0xFFFFA94D.toInt(), 0xFFFFD93D.toInt(), 0xFFC780E8.toInt())),
        Palette("赛博霓虹", listOf(0xFF12002E.toInt(), 0xFF8A2BE2.toInt(), 0xFF00F5FF.toInt(), 0xFFFF2E97.toInt())),
        Palette("深海流光", listOf(0xFF041E42.toInt(), 0xFF0B6E99.toInt(), 0xFF14D3C4.toInt(), 0xFFB8F2FF.toInt())),
        Palette("樱花晨雾", listOf(0xFFFFE4EC.toInt(), 0xFFF9C6D0.toInt(), 0xFFD8BFE8.toInt(), 0xFFFDF6F0.toInt())),
        Palette("黑金丝绸", listOf(0xFF0B0B0B.toInt(), 0xFF2B2113.toInt(), 0xFFC9A227.toInt(), 0xFFF5E6A8.toInt())),
    )

    fun render(size: Int, mode: Mode, angleDeg: Float, palette: Palette): GenImage {
        val dim = size.coerceIn(64, 2048)
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = cos(rad).toFloat()
        val dy = sin(rad).toFloat()
        val cx = (dim - 1) / 2f
        val cy = (dim - 1) / 2f
        val colors = palette.colors
        return GenPixels.image(dim, dim) { x, y ->
            val color = when (mode) {
                Mode.LINEAR -> {
                    val proj = ((x - cx) * dx + (y - cy) * dy) / (dim / 2f)
                    GenPixels.ramp(colors, (proj + 1f) / 2f)
                }
                Mode.RADIAL -> {
                    val d = sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy)) / (dim * 0.72f)
                    GenPixels.ramp(colors, d)
                }
                Mode.SWEEP -> {
                    val a = atan2((y - cy).toDouble(), (x - cx).toDouble())
                    GenPixels.ramp(colors, ((a + Math.PI) / (2 * Math.PI)).toFloat())
                }
                Mode.MESH -> {
                    val u = x / (dim - 1f)
                    val v = y / (dim - 1f)
                    val top = GenPixels.mix(colors[0], colors[1], u)
                    val bottom = GenPixels.mix(colors[2], colors[3], u)
                    GenPixels.mix(top, bottom, v)
                }
            }
            color
        }
    }
}
