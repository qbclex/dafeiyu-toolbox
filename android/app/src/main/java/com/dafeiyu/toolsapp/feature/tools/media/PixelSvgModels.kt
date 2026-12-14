package com.dafeiyu.toolsapp.feature.tools.media

/**
 * 像素转 SVG —— `PixelSvgTool`（`t1a` 图标；描述：图片转像素马赛克 SVG · 分屏对比与源码复制）。
 * 每块取平均色输出一个 <rect>，块越小越接近原图、源码越大。
 */
object PixelSvgKit {
    data class Block(val x: Int, val y: Int, val size: Int, val color: Int)

    const val TITLE = "像素转SVG"
    const val BLOCK_SIZE = "像素块大小"
    const val GENERATE = "生成 SVG"
    const val SOURCE = "SVG 源码"
    const val COPY = "复制源码"
    const val EMPTY = "请选择一张图片"
    const val RECTS = "矩形数"
    const val NODE_NOTE = "每个矩形对应一个像素块；块越小细节越多，文件也越大。"

    fun quantize(pixels: IntArray, width: Int, height: Int, block: Int): List<Block> {
        if (width <= 0 || height <= 0) return emptyList()
        val size = block.coerceIn(2, 64)
        val blocks = ArrayList<Block>()
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                var a = 0L
                var r = 0L
                var g = 0L
                var b = 0L
                var count = 0
                for (dy in 0 until size) {
                    for (dx in 0 until size) {
                        val px = x + dx
                        val py = y + dy
                        if (px >= width || py >= height) continue
                        val c = pixels[py * width + px]
                        a += (c ushr 24) and 0xFF
                        r += (c ushr 16) and 0xFF
                        g += (c ushr 8) and 0xFF
                        b += c and 0xFF
                        count++
                    }
                }
                if (count > 0) {
                    val color = (((a / count).toInt()) shl 24) or (((r / count).toInt()) shl 16) or
                        (((g / count).toInt()) shl 8) or ((b / count).toInt())
                    blocks += Block(x, y, size, color)
                }
                x += size
            }
            y += size
        }
        return blocks
    }

    fun buildSvg(width: Int, height: Int, blocks: List<Block>): String = buildString {
        append("""<svg xmlns="http://www.w3.org/2000/svg" width="$width" height="$height" viewBox="0 0 $width $height" shape-rendering="crispEdges">""")
        append('\n')
        for (block in blocks) {
            append("""  <rect x="${block.x}" y="${block.y}" width="${block.size}" height="${block.size}" fill="${hex(block.color)}"/>""")
            append('\n')
        }
        append("</svg>")
    }

    fun hex(color: Int): String = "#%02X%02X%02X".format(
        (color ushr 16) and 0xFF,
        (color ushr 8) and 0xFF,
        color and 0xFF,
    )

    fun statsText(width: Int, height: Int, blocks: List<Block>): String =
        "共 ${blocks.size} 块 · 画布 ${width}×${height}"

    fun uniqueColors(blocks: List<Block>): Int = blocks.map { it.color }.toSet().size
}
