package com.dafeiyu.toolsapp.feature.tools.generate.avatar

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.math.sqrt

/**
 * Github头像生成 —— `zfd`：5×5 镜像识别码 / 原创小怪兽，圆角裁切，PNG 与 SVG 导出。
 * 颜色与图案由文字种子哈希决定，同一文字恒定。
 */
object AvatarKit {
    const val TITLE = "Github头像生成"
    const val NOTE = "5×5 镜像图案 · "
    const val MONSTER_NOTE = "原创小怪兽 · "
    const val EMPTY = "输入非空白文字后显示预览"
    const val IDENTICON = "识别码"
    const val MONSTER = "原创小怪兽"
    const val CORNER = "圆角裁切"
    const val TRANSPARENT = "透明背景"
    const val OPAQUE_NOTE = "不透明背景 · 预览保留完整方形画布，不裁切头像。"
    const val PNG = "导出 PNG"
    const val SVG = "导出 SVG"
    const val RANDOM = "随机生成"

    fun render(seed: Long, size: Int, corner: Float, transparent: Boolean, monster: Boolean): GenImage {
        val dim = size.coerceIn(64, 2048)
        val radius = corner.coerceIn(0f, 0.5f) * dim
        val bg = if (transparent) 0 else 0xFFFFFFFF.toInt()
        val fg = GenPixels.hsl((seed ushr 3 and 0x1FF).toFloat() / 511f * 360f, 0.62f, 0.52f)
        return GenPixels.image(dim, dim) { x, y ->
            if (!insideRounded(x, y, dim, radius)) {
                bg
            } else if (monster) {
                monsterPixel(x, y, dim, seed, fg)
            } else {
                val cell = dim / 5
                val cx = (x / cell).coerceAtMost(4)
                val cy = (y / cell).coerceAtMost(4)
                val mx = if (cx > 2) 4 - cx else cx
                val bit = GenPixels.noise2(mx, cy, seed) > 0.5f
                if (bit) fg else bg
            }
        }
    }

    private fun insideRounded(x: Int, y: Int, dim: Int, r: Float): Boolean {
        if (r <= 0f) return true
        val cx = when {
            x < r -> r
            x > dim - r -> dim - r
            else -> return true
        }
        val cy = when {
            y < r -> r
            y > dim - r -> dim - r
            else -> return true
        }
        val dx = x - cx
        val dy = y - cy
        return sqrt(dx * dx + dy * dy) <= r
    }

    private fun monsterPixel(x: Int, y: Int, dim: Int, seed: Long, fg: Int): Int {
        val nx = x.toFloat() / dim
        val ny = y.toFloat() / dim
        val cx = 0.5f + (GenPixels.noise2(1, 7, seed) - 0.5f) * 0.06f
        val body = ((nx - cx) / 0.30f) * ((nx - cx) / 0.30f) + ((ny - 0.56f) / 0.34f) * ((ny - 0.56f) / 0.34f) <= 1f
        if (!body) return 0
        val eyeY = 0.44f + (GenPixels.noise2(3, 9, seed) - 0.5f) * 0.05f
        val leftEye = sq((nx - (cx - 0.11f)) / 0.055f) + sq((ny - eyeY) / 0.075f) <= 1f
        val rightEye = sq((nx - (cx + 0.11f)) / 0.055f) + sq((ny - eyeY) / 0.075f) <= 1f
        if (leftEye || rightEye) {
            val pupil = sq((nx - (cx - 0.11f)) / 0.025f) + sq((ny - eyeY) / 0.035f) <= 1f ||
                sq((nx - (cx + 0.11f)) / 0.025f) + sq((ny - eyeY) / 0.035f) <= 1f
            return if (pupil) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
        }
        val mouth = kotlin.math.abs(ny - 0.70f) < 0.015f && kotlin.math.abs(nx - cx) < 0.08f
        if (mouth) return 0xFF111111.toInt()
        val horn = ny < 0.26f && kotlin.math.abs(nx - cx) < (0.26f - ny) * 0.9f
        return if (horn) fg else fg
    }

    private fun sq(v: Float): Float = v * v

    fun svg(seed: Long, size: Int, corner: Float): String {
        val dim = size.coerceIn(64, 2048)
        val r = (corner.coerceIn(0f, 0.5f) * dim).toInt()
        val fg = GenPixels.hsl((seed ushr 3 and 0x1FF).toFloat() / 511f * 360f, 0.62f, 0.52f)
        val cell = dim / 5
        val sb = StringBuilder()
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" width="$dim" height="$dim" viewBox="0 0 $dim $dim">""")
        sb.append('\n').append("""  <rect width="$dim" height="$dim" rx="$r" fill="#FFFFFF"/>""").append('\n')
        for (cy in 0 until 5) {
            for (cx in 0 until 5) {
                val mx = if (cx > 2) 4 - cx else cx
                if (GenPixels.noise2(mx, cy, seed) > 0.5f) {
                    val fill = String.format("#%06X", fg and 0xFFFFFF)
                    sb.append("""  <rect x="${cx * cell}" y="${cy * cell}" width="$cell" height="$cell" fill="$fill"/>""")
                    sb.append('\n')
                }
            }
        }
        sb.append("</svg>")
        return sb.toString()
    }
}
