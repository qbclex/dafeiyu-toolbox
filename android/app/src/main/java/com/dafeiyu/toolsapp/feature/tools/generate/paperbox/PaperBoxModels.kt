package com.dafeiyu.toolsapp.feature.tools.generate.paperbox

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage

/**
 * 纸盒展开图 —— `g87`/`zh8`：自定义宽/深/高（10–150 mm），十字展开与粘贴胶舌。
 * 实线剪裁，虚线压折，浅灰胶舌向内粘贴；预览按比例缩放，另附 20 mm 标尺。
 */
object PaperBoxKit {
    const val TITLE = "纸盒展开图"
    const val WIDTH = "宽（mm）"
    const val DEPTH = "深（mm）"
    const val HEIGHT = "高（mm）"
    const val RANGE_NOTE = "各边自动限制在 10–150 mm；图纸标注与预览使用限制后的尺寸。实线剪裁，虚线压折，浅灰胶舌向内粘贴。"
    const val PRINT_NOTE = "PNG 和截图不保证 1:1 打印。请按 20 mm 标尺校准、关闭缩放，再量尺确认；纸张厚度和手工误差会影响成盒尺寸。"
    const val SIZE_TEXT = "成盒逻辑尺寸：宽 %d × 深 %d × 高 %d mm（未计纸厚）。"
    const val INVALID = "请填写有效的宽、深、高，再生成图纸"
    const val EXPORT = "导出 PNG"
    const val TAB = "胶舌 12mm"

    const val MIN_MM = 10
    const val MAX_MM = 150
    const val RULER_MM = 20

    fun clamp(mm: Int): Int = mm.coerceIn(MIN_MM, MAX_MM)

    fun sizeText(w: Int, d: Int, h: Int): String = String.format(SIZE_TEXT, clamp(w), clamp(d), clamp(h))

    fun render(widthMm: Int, depthMm: Int, heightMm: Int): GenImage {
        val w = clamp(widthMm)
        val d = clamp(depthMm)
        val h = clamp(heightMm)
        val tab = 12
        val totalW = 2 * d + 2 * w + 2 * tab
        val totalH = 2 * d + h + 2 * tab + RULER_MM + 16
        val scale = minOf(1240f / totalW, 1240f / totalH).coerceAtLeast(1.4f)
        val dimW = (totalW * scale).toInt() + 40
        val dimH = (totalH * scale).toInt() + 40
        val bg = 0xFFFDFBF4.toInt()
        val panel = 0xFFF3EEDD.toInt()
        val foldColor = 0xFF8A7A5C.toInt()
        val cutColor = 0xFF3E3527.toInt()
        val tabColor = 0xFFDCD5C2.toInt()
        val pixels = IntArray(dimW * dimH) { bg }

        fun px(mm: Float): Int = (20 + mm * scale).toInt()
        fun fillMm(x: Int, y: Int, ww: Int, hh: Int, color: Int) {
            val x0 = px(x.toFloat())
            val y0 = px(y.toFloat())
            val x1 = px((x + ww).toFloat())
            val y1 = px((y + hh).toFloat())
            for (yy in y0 until y1) for (xx in x0 until x1) {
                if (xx in 0 until dimW && yy in 0 until dimH) pixels[yy * dimW + xx] = color
            }
        }
        fun lineMm(x0: Int, y0: Int, x1: Int, y1: Int, color: Int, dashed: Boolean) {
            val steps = (kotlin.math.abs(x1 - x0) + kotlin.math.abs(y1 - y0)) * 2
            for (i in 0..steps) {
                if (dashed && (i / 6) % 2 == 1) continue
                val t = if (steps == 0) 0f else i.toFloat() / steps
                val x = (x0 + (x1 - x0) * t)
                val y = (y0 + (y1 - y0) * t)
                val sx = px(x)
                val sy = px(y)
                for (dy in 0..1) for (dx in 0..1) {
                    if (sx + dx in 0 until dimW && sy + dy in 0 until dimH) pixels[(sy + dy) * dimW + sx + dx] = color
                }
            }
        }

        val x0 = tab
        val y0 = tab + d
        // 四个侧面：左 d、前 w、右 d、后 w
        fillMm(x0, y0, d, h, panel)
        fillMm(x0 + d, y0, w, h, panel)
        fillMm(x0 + d + w, y0, d, h, panel)
        fillMm(x0 + d + w + d, y0, w, h, panel)
        // 上下盖
        fillMm(x0 + d, y0 - d, w, d, panel)
        fillMm(x0 + d, y0 + h, w, d, panel)
        // 胶舌
        fillMm(0, y0, tab, h, tabColor)
        fillMm(x0 + 2 * d + 2 * w, y0, tab, h, tabColor)
        fillMm(x0 + d, y0 - d - tab, w, tab, tabColor)
        fillMm(x0 + d, y0 + h + d, w, tab, tabColor)
        // 折线
        lineMm(x0 + d, y0, x0 + d, y0 + h, foldColor, true)
        lineMm(x0 + d + w, y0, x0 + d + w, y0 + h, foldColor, true)
        lineMm(x0 + 2 * d + w, y0, x0 + 2 * d + w, y0 + h, foldColor, true)
        lineMm(x0, y0, x0 + 2 * d + 2 * w, y0, foldColor, true)
        lineMm(x0, y0 + h, x0 + 2 * d + 2 * w, y0 + h, foldColor, true)
        lineMm(x0 + d, y0 - d, x0 + d + w, y0 - d, foldColor, true)
        lineMm(x0 + d, y0 + h + d, x0 + d + w, y0 + h + d, foldColor, true)
        // 剪裁外框
        lineMm(x0, y0, x0, y0 + h, cutColor, false)
        lineMm(x0 + 2 * d + 2 * w, y0, x0 + 2 * d + 2 * w, y0 + h, cutColor, false)
        lineMm(x0, y0, x0 + d, y0, cutColor, false)
        lineMm(x0 + d + w, y0, x0 + 2 * d + 2 * w, y0, cutColor, false)
        lineMm(x0, y0 + h, x0 + d, y0 + h, cutColor, false)
        lineMm(x0 + d + w, y0 + h, x0 + 2 * d + 2 * w, y0 + h, cutColor, false)
        lineMm(x0 + d, y0 - d, x0 + d, y0, cutColor, false)
        lineMm(x0 + d + w, y0 - d, x0 + d + w, y0, cutColor, false)
        lineMm(x0 + d, y0 + h, x0 + d, y0 + h + d, cutColor, false)
        lineMm(x0 + d + w, y0 + h, x0 + d + w, y0 + h + d, cutColor, false)
        // 标尺
        val rulerY = totalH - RULER_MM - 6
        fillMm(0, rulerY, RULER_MM, 2, cutColor)
        for (i in 0..RULER_MM step 2) {
            val xx = px(i.toFloat())
            val tall = i % 10 == 0
            for (dy in 0..if (tall) 10 else 5) {
                if (xx in 0 until dimW && px(rulerY.toFloat()) + dy in 0 until dimH) {
                    pixels[(px(rulerY.toFloat()) + dy) * dimW + xx] = cutColor
                }
            }
        }
        return GenImage(dimW, dimH, pixels)
    }
}
