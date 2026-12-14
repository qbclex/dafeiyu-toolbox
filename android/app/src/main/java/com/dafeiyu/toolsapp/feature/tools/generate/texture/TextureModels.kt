package com.dafeiyu.toolsapp.feature.tools.generate.texture

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** 噪声纹理 —— `mnb`：纯 Kotlin 分形云雾 + 5 款材质预设。 */
object TextureKit {
    enum class Mode(val label: String) {
        WHITE("白噪声"),
        FBM("分形云雾"),
        MARBLE("大理石"),
        WOOD("木纹"),
        CHECKER("棋盘"),
        STRIPES("条纹"),
    }

    data class Preset(val name: String, val mode: Mode, val colors: List<Int>)

    const val TITLE = "噪声纹理"
    const val SEED = "种子"
    const val EXPORT = "导出 PNG"

    val presets: List<Preset> = listOf(
        Preset("翡翠分形云", Mode.FBM, listOf(0xFF04150F.toInt(), 0xFF0E5C3F.toInt(), 0xFF3FBF8F.toInt(), 0xFFCFF7E2.toInt())),
        Preset("鎏金大理石", Mode.MARBLE, listOf(0xFF0A0805.toInt(), 0xFF5C4415.toInt(), 0xFFC9A227.toInt(), 0xFFF7E9B8.toInt())),
        Preset("胡桃原木纹", Mode.WOOD, listOf(0xFF2B1A10.toInt(), 0xFF5C3A23.toInt(), 0xFF8F5F3B.toInt(), 0xFFC89A6B.toInt())),
        Preset("极夜星尘噪", Mode.WHITE, listOf(0xFF05060C.toInt(), 0xFF1B2440.toInt(), 0xFF4C5F8F.toInt(), 0xFFC9D6F0.toInt())),
        Preset("极简几何盘", Mode.CHECKER, listOf(0xFF111111.toInt(), 0xFFF2EFE8.toInt())),
    )

    fun render(size: Int, preset: Preset, seed: Long): GenImage {
        val dim = size.coerceIn(64, 2048)
        val colors = preset.colors
        return GenPixels.image(dim, dim) { x, y ->
            val fx = x.toFloat() / dim
            val fy = y.toFloat() / dim
            val t = when (preset.mode) {
                Mode.WHITE -> GenPixels.noise2(x, y, seed)
                Mode.FBM -> GenPixels.fbm(fx * 6f, fy * 6f, seed, 5)
                Mode.MARBLE -> {
                    val v = GenPixels.fbm(fx * 4f, fy * 4f, seed, 4)
                    (0.5 + 0.5 * sin((fx * 6f + v * 7f) * Math.PI)).toFloat()
                }
                Mode.WOOD -> {
                    val dx = fx - 0.5f
                    val dy = fy - 0.5f
                    val r = sqrt(dx * dx + dy * dy) * 18f
                    val v = GenPixels.fbm(fx * 8f, fy * 3f, seed, 3)
                    fract(r + v * 2.2f)
                }
                Mode.CHECKER -> if (((x / 40) + (y / 40)) % 2 == 0) 0.12f else 0.9f
                Mode.STRIPES -> if ((x / 28) % 2 == 0) 0.18f else 0.85f
            }
            GenPixels.ramp(colors, t)
        }
    }

    private fun fract(v: Float): Float = v - floor(v)
}
