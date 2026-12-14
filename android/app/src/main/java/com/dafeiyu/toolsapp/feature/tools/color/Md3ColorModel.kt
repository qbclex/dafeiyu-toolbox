package com.dafeiyu.toolsapp.feature.tools.color

import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.scheme.SchemeTonalSpot

/** MD3 参考色模型 —— 对齐 zo6 / wfa：10 个预设种子、6 组色板 × 13 个 tone。 */
object Md3ColorModel {

    data class Seed(val name: String, val argb: Long)

    data class Role(val zh: String, val en: String, val tones: List<Int>)

    val seeds: List<Seed> = listOf(
        Seed("品牌绿", 0xFF1A6B52L),
        Seed("M3 紫", 0xFF6750A4L),
        Seed("蓝", 0xFF4285F4L),
        Seed("青", 0xFF00897BL),
        Seed("绿", 0xFF2E7D32L),
        Seed("黄", 0xFFF9A825L),
        Seed("橙", 0xFFEF6C00L),
        Seed("红", 0xFFD32F2FL),
        Seed("粉", 0xFFE91E63L),
        Seed("蓝灰", 0xFF607D8BL),
    )

    val toneStops: List<Int> = listOf(0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 95, 99, 100)

    fun scheme(seed: Long): SchemeTonalSpot = SchemeTonalSpot(
        Hct.fromInt(seed.toInt()),
        false,
        0.0,
        ColorSpec.SpecVersion.SPEC_2021,
        DynamicScheme.Platform.PHONE,
    )

    private fun role(zh: String, en: String, palette: TonalPalette): Role =
        Role(zh, en, toneStops.map { palette.tone(it) })

    fun roles(seed: Long): List<Role> {
        val scheme = scheme(seed)
        return listOf(
            role("主色", "Primary", scheme.primaryPalette),
            role("次要色", "Secondary", scheme.secondaryPalette),
            role("第三色", "Tertiary", scheme.tertiaryPalette),
            role("中性色", "Neutral", scheme.neutralPalette),
            role("中性变体", "Neutral Variant", scheme.neutralVariantPalette),
            role("错误色", "Error", scheme.errorPalette),
        )
    }

    fun hexOf(argb: Int): String = ColorCore.hexOfArgb(argb.toLong() and 0xFFFFFFFFL)
}
