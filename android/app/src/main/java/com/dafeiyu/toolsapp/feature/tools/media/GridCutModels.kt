package com.dafeiyu.toolsapp.feature.tools.media

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 网格切图 —— `GridCutScreen`（符号表已还原）；多规格网格 + MD3E 形状蒙版裁切。
 * 形状集合按功能描述取矩形/圆形/多边形三档，多边形用正六边形掩膜（推断）。
 */
object GridCutKit {
    enum class Shape(val label: String) {
        RECT("矩形"),
        CIRCLE("圆形"),
        HEXAGON("多边形"),
    }

    data class Cell(val row: Int, val col: Int, val x: Int, val y: Int, val width: Int, val height: Int)

    const val TITLE = "网格切图"
    const val ROWS = "行数"
    const val COLS = "列数"
    const val SHAPE = "裁切形状"
    const val EXPORT = "导出全部"
    const val EMPTY = "请选择一张图片"
    const val DONE = "已导出"

    fun cells(width: Int, height: Int, rows: Int, cols: Int): List<Cell> {
        val r = rows.coerceIn(1, 20)
        val c = cols.coerceIn(1, 20)
        if (width <= 0 || height <= 0) return emptyList()
        val out = ArrayList<Cell>(r * c)
        for (row in 0 until r) {
            val y0 = height * row / r
            val y1 = height * (row + 1) / r
            for (col in 0 until c) {
                val x0 = width * col / c
                val x1 = width * (col + 1) / c
                out += Cell(row, col, x0, y0, x1 - x0, y1 - y0)
            }
        }
        return out
    }

    /** 将蒙版外的像素 alpha 置 0；返回新数组。 */
    fun mask(pixels: IntArray, imageWidth: Int, cell: Cell, shape: Shape): IntArray {
        if (shape == Shape.RECT) return pixels
        val out = pixels.copyOf()
        val cx = cell.x + cell.width / 2.0
        val cy = cell.y + cell.height / 2.0
        val rx = cell.width / 2.0
        val ry = cell.height / 2.0
        for (y in cell.y until cell.y + cell.height) {
            for (x in cell.x until cell.x + cell.width) {
                val nx = (x + 0.5 - cx) / rx
                val ny = (y + 0.5 - cy) / ry
                val inside = when (shape) {
                    Shape.CIRCLE -> nx * nx + ny * ny <= 1.0
                    Shape.HEXAGON -> abs(nx) <= 0.5 || abs(ny) <= 0.8660254 - abs(nx) * 0.5773503
                    Shape.RECT -> true
                }
                if (!inside) {
                    val i = y * imageWidth + x
                    out[i] = out[i] and 0x00FFFFFF
                }
            }
        }
        return out
    }

    fun fileName(original: String, cell: Cell): String {
        val base = original.substringBeforeLast('.').ifBlank { "image" }
        return "${base}_r${cell.row + 1}c${cell.col + 1}.png"
    }

    fun summary(rows: Int, cols: Int): String = "共 ${rows * cols} 张"
}
