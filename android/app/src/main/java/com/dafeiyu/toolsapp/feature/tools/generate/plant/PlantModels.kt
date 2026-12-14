package com.dafeiyu.toolsapp.feature.tools.generate.plant

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.cos
import kotlin.math.sin

/**
 * 程序植物 —— `jm2`：树形递归分叉 / 蕨形弯曲主轴羽叶；层数、倾向与配色可调。
 * 纯程序艺术，不作物种识别或生长预测。成品名「大肥鱼枝叶」。
 */
object PlantKit {
    enum class Mode(val label: String, val note: String) {
        TREE("树形", "树形使用递归分叉"),
        FERN("蕨形", "蕨形沿弯曲主轴生成成对羽叶"),
    }

    enum class Lean(val label: String, val bias: Float) {
        RIGHT("向右", 0.35f),
        LEFT("向左", -0.35f),
        UPRIGHT("直立", 0f),
        LIGHT("向光倾斜", 0.5f),
        OPEN("枝叶舒展", 1.25f),
    }

    data class Palette(val name: String, val stem: Int, val leaf: Int, val accent: Int)

    const val TITLE = "程序植物"
    const val LAYERS = "生长层数"
    const val GROWTH = "生长方式"
    const val DIRECTION = "生长方向"
    const val PALETTE = "植物配色"
    const val SEED = "种子"
    const val EXPORT = "导出 PNG（大肥鱼枝叶）"
    const val NOTE = "树形使用递归分叉，蕨形沿弯曲主轴生成成对羽叶。种子控制枝条和叶色；这是程序艺术，不作植物物种识别或生长预测。"

    val palettes: List<Palette> = listOf(
        Palette("青叶", 0xFF2F5D3A.toInt(), 0xFF6FBF73.toInt(), 0xFF3E8E5A.toInt()),
        Palette("铜秋", 0xFF5C3A1E.toInt(), 0xFFC77B3A.toInt(), 0xFF8C4B23.toInt()),
        Palette("蓝墨", 0xFF1E2A4A.toInt(), 0xFF5C7FB8.toInt(), 0xFF33456B.toInt()),
    )

    fun render(mode: Mode, lean: Lean, layers: Int, palette: Palette, seed: Long, size: Int = 768): GenImage {
        val dim = size.coerceIn(256, 1536)
        val pixels = IntArray(dim * dim) { 0xFF0E0B16.toInt() }
        val depth = layers.coerceIn(3, 12)
        if (mode == Mode.TREE) tree(pixels, dim, depth, lean, palette, seed) else fern(pixels, dim, depth, lean, palette, seed)
        return GenImage(dim, dim, pixels)
    }

    private fun tree(pixels: IntArray, dim: Int, depth: Int, lean: Lean, palette: Palette, seed: Long) {
        val baseX = dim / 2f + (GenPixels.noise2(1, 2, seed) - 0.5f) * dim * 0.06f
        val baseY = dim * 0.94f
        fun branch(x: Float, y: Float, angle: Float, length: Float, level: Int) {
            val ex = x + cos(angle) * length
            val ey = y + sin(angle) * length
            line(pixels, dim, x, y, ex, ey, palette.stem, 1 + level / 3)
            if (level <= 0) {
                leaf(pixels, dim, ex, ey, (length * 0.35f).toInt(), palette)
                return
            }
            val spread = 0.38f + lean.bias * 0.18f + GenPixels.noise2(level, 3, seed) * 0.12f
            val sway = (GenPixels.noise2(level, 5, seed) - 0.5f) * (0.35f * lean.bias.coerceAtLeast(0.2f))
            branch(ex, ey, angle - spread + sway, length * 0.74f, level - 1)
            branch(ex, ey, angle + spread + sway, length * 0.72f, level - 1)
            if (level >= depth - 2) {
                leaf(pixels, dim, ex, ey, (length * 0.28f).toInt(), palette)
            }
        }
        branch(baseX, baseY, -Math.PI.toFloat() / 2f + lean.bias * 0.3f, dim * 0.22f, depth)
    }

    private fun fern(pixels: IntArray, dim: Int, depth: Int, lean: Lean, palette: Palette, seed: Long) {
        var x = dim / 2f
        var y = dim * 0.95f
        var angle = -Math.PI.toFloat() / 2f
        val segments = depth * 8
        val step = dim * 0.028f
        repeat(segments) { i ->
            angle += lean.bias * 0.012f + (GenPixels.noise2(i, 7, seed) - 0.5f) * 0.03f
            val nx = x + cos(angle) * step
            val ny = y + sin(angle) * step
            line(pixels, dim, x, y, nx, ny, palette.stem, 2)
            val leafLen = step * (3.2f * (1f - i.toFloat() / segments)).coerceAtLeast(0.6f)
            val side = if (i % 2 == 0) 1 else -1
            val lx = nx + cos(angle + side * 1.15f) * leafLen
            val ly = ny + sin(angle + side * 1.15f) * leafLen
            line(pixels, dim, nx, ny, lx, ly, palette.leaf, 1 + depth / 6)
            line(pixels, dim, nx, ny, nx + cos(angle - side * 1.15f) * leafLen, ny + sin(angle - side * 1.15f) * leafLen, palette.accent, 1)
            x = nx
            y = ny
        }
        leaf(pixels, dim, x, y, (dim * 0.02f).toInt(), palette)
    }

    private fun leaf(pixels: IntArray, dim: Int, cx: Float, cy: Float, r: Int, palette: Palette) {
        val radius = r.coerceIn(2, 26)
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                if (dx * dx + dy * dy > radius * radius) continue
                plot(pixels, dim, (cx + dx).toInt(), (cy + dy).toInt(), palette.leaf)
            }
        }
    }

    private fun line(pixels: IntArray, dim: Int, x0: Float, y0: Float, x1: Float, y1: Float, color: Int, width: Int) {
        val steps = (kotlin.math.abs(x1 - x0) + kotlin.math.abs(y1 - y0)).toInt().coerceAtLeast(1)
        val half = (width - 1) / 2
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = (x0 + (x1 - x0) * t).toInt()
            val y = (y0 + (y1 - y0) * t).toInt()
            for (dy in -half..half) for (dx in -half..half) plot(pixels, dim, x + dx, y + dy, color)
        }
    }

    private fun plot(pixels: IntArray, dim: Int, x: Int, y: Int, color: Int) {
        if (x in 0 until dim && y in 0 until dim) pixels[y * dim + x] = color
    }
}
