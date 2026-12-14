package com.dafeiyu.toolsapp.feature.tools.generate.planet

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.sqrt

/** 像素星球 —— `sm2` 入口；种子星球、环带星空与壁纸导出（成品名「大肥鱼星球」）。 */
object PlanetKit {
    const val TITLE = "像素星球"
    const val SEED = "星球种子"
    const val RING = "星环"
    const val SIZE = "输出尺寸"
    const val EXPORT = "导出壁纸"

    fun render(size: Int, seed: Long, ring: Boolean): GenImage {
        val dim = size.coerceIn(128, 2048)
        val cx = (dim - 1) / 2f
        val cy = (dim - 1) / 2f
        val radius = dim * 0.31f
        val ringOuter = dim * 0.47f
        val ringInner = dim * 0.36f
        val ocean = 0xFF17406B.toInt()
        val deep = 0xFF0B2540.toInt()
        val land = 0xFF4F8F5A.toInt()
        val desert = 0xFFC2A66B.toInt()
        val ice = 0xFFE8F2F7.toInt()
        val ringColor = 0xFFC9B27A.toInt()
        return GenPixels.image(dim, dim) { x, y ->
            val dx = x - cx
            val dy = y - cy
            val dist = sqrt(dx * dx + dy * dy)
            var color = 0xFF05070F.toInt()
            val star = GenPixels.noise2(x, y, seed * 31 + 7)
            if (star > 0.996f) color = GenPixels.mix(color, 0xFFFFFFFF.toInt(), 0.8f)
            if (ring && dist in ringInner..ringOuter) {
                val band = GenPixels.noise2(x / 3, y / 3, seed + 13)
                if (band > 0.35f) color = GenPixels.mix(color, ringColor, 0.55f)
            }
            if (dist <= radius) {
                val nx = dx / radius
                val ny = dy / radius
                val nz = sqrt((1f - nx * nx - ny * ny).coerceAtLeast(0f))
                val terrain = GenPixels.fbm(nx * 2.4f + 3f, ny * 2.4f + nz * 1.8f, seed, 5)
                val polar = kotlin.math.abs(ny) > 0.78f - GenPixels.noise2(x / 5, y / 5, seed + 3) * 0.08f
                var base = when {
                    terrain > 0.62f -> land
                    terrain > 0.55f -> desert
                    else -> GenPixels.mix(deep, ocean, terrain / 0.55f)
                }
                if (polar) base = ice
                val light = (0.45f - nx * 0.35f - ny * 0.45f).coerceIn(0f, 1f)
                color = if (light > 0.12f) GenPixels.mix(base, 0xFFFFFFFF.toInt(), light * 0.22f)
                else GenPixels.mix(base, 0xFF000000.toInt(), 0.5f)
                val rim = dist / radius
                if (rim > 0.965f) color = GenPixels.mix(color, 0xFFFFFFFF.toInt(), 0.35f)
            }
            color
        }
    }
}
