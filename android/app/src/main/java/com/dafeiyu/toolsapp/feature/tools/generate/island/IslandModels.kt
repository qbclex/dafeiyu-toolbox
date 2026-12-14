package com.dafeiyu.toolsapp.feature.tools.generate.island

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 等距像素小岛 —— `g87`/`zh8`：720×600，菱形地块、海岸与立体植被。
 * 高度场决定海岸与山丘，密度影响树木与少量房屋；同种子同参数完全复现。
 */
object IslandKit {
    data class Palette(
        val name: String,
        val deep: Int,
        val sea: Int,
        val shallow: Int,
        val sand: Int,
        val grass: Int,
        val hill: Int,
        val tree: Int,
        val roof: Int,
        val wall: Int,
    )

    const val TITLE = "等距像素小岛"
    const val WIDTH = 720
    const val HEIGHT = 600
    const val SIZE_NOTE = "720 × 600 px · 菱形地块、海岸与立体植被 · 相同种子和参数生成相同小岛"
    const val RADIUS = "岛屿半径"
    const val DENSITY = "植被与房屋密度"
    const val SEED = "岛屿种子"
    const val EXPORT = "导出 PNG"

    val presets: List<Palette> = listOf(
        Palette(
            "苔绿小岛",
            0xFF12384D.toInt(), 0xFF2E6E8E.toInt(), 0xFF67A8BC.toInt(), 0xFFD9C38A.toInt(),
            0xFF5E9E4F.toInt(), 0xFF3F7A3A.toInt(), 0xFF26572B.toInt(), 0xFFB4472E.toInt(), 0xFFEDE3CE.toInt(),
        ),
        Palette(
            "樱雾森林",
            0xFF4C6E8C.toInt(), 0xFF7FA8C9.toInt(), 0xFFB8D6E4.toInt(), 0xFFE8D8C3.toInt(),
            0xFFB8C98F.toInt(), 0xFF8FAE7A.toInt(), 0xFF7A5C8C.toInt(), 0xFF9E4E6E.toInt(), 0xFFF4EAE0.toInt(),
        ),
        Palette(
            "秋日聚落",
            0xFF33525A.toInt(), 0xFF4B6E73.toInt(), 0xFF8FB0A6.toInt(), 0xFFD8B77A.toInt(),
            0xFFA88A4A.toInt(), 0xFF7A5E2E.toInt(), 0xFFB4652E.toInt(), 0xFF8C3B2E.toInt(), 0xFFEBD9B8.toInt(),
        ),
    )

    fun render(palette: Palette, radius: Int, density: Float, seed: Long): GenImage {
        val w = WIDTH
        val h = HEIGHT
        val tileW = 40
        val tileH = 20
        val cols = w / tileW
        val rows = h / tileH
        val centerCol = cols / 2f
        val centerRow = rows / 2f
        val rad = radius.coerceIn(4, 16).toFloat()
        val pixels = IntArray(w * h)

        fun set(x: Int, y: Int, c: Int) {
            if (x in 0 until w && y in 0 until h) pixels[y * w + x] = c
        }

        fun landAmount(col: Int, row: Int): Float {
            if (col !in 0 until cols || row !in 0 until rows) return 2f
            val dx = (col - centerCol) / rad
            val dy = (row - centerRow) / (rad * 0.82f)
            val wobble = (GenPixels.fbm(col * 0.35f, row * 0.35f, seed, 3) - 0.5f) * 0.45f
            return sqrt(dx * dx + dy * dy) + wobble
        }

        for (y in 0 until h) {
            for (x in 0 until w) {
                val row = y / tileH
                val offset = if (row % 2 == 0) 0 else tileW / 2
                val col = (x - offset) / tileW
                val cx = col * tileW + tileW / 2 + offset
                val cy = row * tileH + tileH / 2
                val dx = abs(x - cx) / (tileW / 2f)
                val dy = abs(y - cy) / (tileH / 2f)
                val inDiamond = dx + dy <= 1f
                val amount = landAmount(col, row)
                val seaWave = GenPixels.noise2(x / 8, y / 8, seed + 5) * 10f
                var color = if (y < h / 2) GenPixels.mix(palette.sea, palette.deep, (h / 2 - y).toFloat() / (h / 2))
                else GenPixels.mix(palette.sea, palette.deep, (y - h / 2).toFloat() / (h / 2) * 0.6f)
                color = GenPixels.mix(color, 0xFFFFFFFF.toInt(), seaWave / 255f)
                if (inDiamond && amount < 1.28f) {
                    if (amount > 1f) {
                        color = GenPixels.mix(palette.shallow, color, (amount - 1f) / 0.28f)
                    } else {
                        val height = GenPixels.fbm(col * 0.5f, row * 0.5f, seed + 11, 4)
                        color = when {
                            amount > 0.9f -> palette.sand
                            height > 0.62f -> palette.hill
                            height > 0.35f -> palette.grass
                            else -> GenPixels.mix(palette.grass, palette.hill, height)
                        }
                        if (amount > 0.82f) color = GenPixels.mix(color, palette.sand, (amount - 0.82f) / 0.08f)
                    }
                }
                pixels[y * w + x] = color
            }
        }

        val dens = density.coerceIn(0f, 1f)
        for (row in 1 until rows - 1) {
            for (col in 1 until cols - 1) {
                val amount = landAmount(col, row)
                if (amount > 0.82f) continue
                val offset = if (row % 2 == 0) 0 else tileW / 2
                val cx = col * tileW + tileW / 2 + offset
                val cy = row * tileH + tileH / 2
                val roll = GenPixels.noise2(col, row, seed + 21)
                if (roll < dens * 0.42f) {
                    drawTree(pixels, w, h, cx, cy, palette, seed, col, row)
                } else if (roll < dens * 0.42f + dens * 0.10f) {
                    drawHouse(pixels, w, h, cx, cy, palette, roll)
                }
            }
        }
        return GenImage(w, h, pixels)
    }

    private fun drawTree(pixels: IntArray, w: Int, h: Int, cx: Int, cy: Int, palette: Palette, seed: Long, col: Int, row: Int) {
        val sway = ((GenPixels.noise2(col, row, seed + 33) - 0.5f) * 4).toInt()
        val trunkTop = cy - 14
        for (t in 0 until 10) {
            put(pixels, w, h, cx + sway / 3, cy - t, GenPixels.mix(palette.tree, 0xFF000000.toInt(), 0.35f))
        }
        for (dy in 0 until 7) {
            val half = 5 - dy / 2
            for (dx in -half..half) {
                put(pixels, w, h, cx + sway + dx, trunkTop + dy, palette.tree)
            }
        }
    }

    private fun drawHouse(pixels: IntArray, w: Int, h: Int, cx: Int, cy: Int, palette: Palette, roll: Float) {
        for (dy in 0 until 6) {
            for (dx in -5..5) {
                put(pixels, w, h, cx + dx, cy - 2 + dy, palette.wall)
            }
        }
        for (dy in 0 until 4) {
            val half = 6 - dy
            for (dx in -half..half) {
                put(pixels, w, h, cx + dx, cy - 6 + dy, palette.roof)
            }
        }
        if (roll < 0.5f) put(pixels, w, h, cx, cy + 2, 0xFF3A2A1A.toInt())
    }

    private fun put(pixels: IntArray, w: Int, h: Int, x: Int, y: Int, c: Int) {
        if (x in 0 until w && y in 0 until h) pixels[y * w + x] = c
    }
}
