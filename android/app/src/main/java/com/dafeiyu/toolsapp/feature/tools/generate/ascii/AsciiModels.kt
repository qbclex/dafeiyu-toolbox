package com.dafeiyu.toolsapp.feature.tools.generate.ascii

/**
 * 字符画生成 —— `mv1`：标准/高密/方块/盲文四档字符集，终端海报导出。
 * 图像按亮度映射到字符；盲文模式以 2×4 点阵编码。
 */
object AsciiKit {
    enum class Mode(val label: String) {
        STANDARD("标准"),
        DENSE("高密"),
        BLOCK("方块"),
        BRAILLE("盲文"),
    }

    const val TITLE = "字符画生成"
    const val EMPTY = "请选择一张图片"
    const val COPY = "复制字符画"
    const val POSTER = "导出终端海报"
    const val LOAD_FAIL = "图片读取失败或尺寸不受支持"

    private const val STANDARD_CHARS = " .:-=+*#%@"
    private const val DENSE_CHARS = " .'`^\",:;Il!i~+_-?][}{1)(|\\/tfjrxnuvczXYUJCLQ0OZmwqpdbkhao*#MW&8%B@$"
    private const val BLOCK_CHARS = " ░▒▓█"

    fun toAscii(pixels: IntArray, width: Int, height: Int, mode: Mode, maxWidth: Int = 100): String {
        if (width <= 0 || height <= 0) return ""
        if (mode == Mode.BRAILLE) return braille(pixels, width, height, maxWidth)
        val chars = when (mode) {
            Mode.STANDARD -> STANDARD_CHARS
            Mode.DENSE -> DENSE_CHARS
            Mode.BLOCK -> BLOCK_CHARS
            Mode.BRAILLE -> STANDARD_CHARS
        }
        val step = (width / maxWidth.toFloat()).coerceAtLeast(1f).let { kotlin.math.ceil(it).toInt().coerceAtLeast(1) }
        val stepY = (step * 2).coerceAtLeast(1)
        val sb = StringBuilder()
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                var sum = 0
                var count = 0
                for (dy in 0 until stepY) {
                    for (dx in 0 until step) {
                        val px = x + dx
                        val py = y + dy
                        if (px < width && py < height) {
                            val c = pixels[py * width + px]
                            val r = (c ushr 16) and 0xFF
                            val g = (c ushr 8) and 0xFF
                            val b = c and 0xFF
                            sum += (r * 299 + g * 587 + b * 114) / 1000
                            count++
                        }
                    }
                }
                val luma = if (count == 0) 0 else sum / count
                val index = (luma * (chars.length - 1) / 255f).toInt().coerceIn(0, chars.length - 1)
                sb.append(chars[index])
                x += step
            }
            sb.append('\n')
            y += stepY
        }
        return sb.toString()
    }

    private fun braille(pixels: IntArray, width: Int, height: Int, maxWidth: Int): String {
        val cellW = (width / (maxWidth / 2f).coerceAtLeast(1f)).coerceAtLeast(1f)
        val stepX = kotlin.math.ceil(cellW / 2f).toInt().coerceAtLeast(1)
        val sb = StringBuilder()
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                var bits = 0
                for (dot in 0 until 4) {
                    for (col in 0 until 2) {
                        val px = x + col * stepX
                        val py = y + dot * stepX
                        if (px >= width || py >= height) continue
                        val c = pixels[py * width + px]
                        val r = (c ushr 16) and 0xFF
                        val g = (c ushr 8) and 0xFF
                        val b = c and 0xFF
                        val luma = (r * 299 + g * 587 + b * 114) / 1000
                        if (luma > 96) bits = bits or brailleBit(col, dot)
                    }
                }
                sb.append((0x2800 + bits).toChar())
                x += stepX * 2
            }
            sb.append('\n')
            y += stepX * 4
        }
        return sb.toString()
    }

    fun brailleBit(col: Int, row: Int): Int = when {
        col == 0 && row == 0 -> 0x01
        col == 0 && row == 1 -> 0x02
        col == 0 && row == 2 -> 0x04
        col == 1 && row == 0 -> 0x08
        col == 1 && row == 1 -> 0x10
        col == 1 && row == 2 -> 0x20
        col == 0 && row == 3 -> 0x40
        else -> 0x80
    }

    fun lineCount(text: String): Int = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1
}
