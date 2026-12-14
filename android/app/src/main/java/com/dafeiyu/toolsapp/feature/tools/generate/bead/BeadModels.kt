package com.dafeiyu.toolsapp.feature.tools.generate.bead

/**
 * 拼豆图纸 —— `cs0`/`ds0`/`g0`/`gs0`：图片转拼豆色号点阵，按固定色板量化并统计用量。
 */
object BeadKit {
    data class BeadColor(val code: String, val name: String, val rgb: Int)
    data class Cell(val color: BeadColor)
    data class Pattern(
        val grid: Int,
        val cells: List<Cell>,
        val usage: List<Pair<BeadColor, Int>>,
    )

    const val TITLE = "拼豆图纸"
    const val PICK = "选择图片"
    const val GRID = "网格大小"
    const val EXPORT = "导出图纸图片"
    const val SHARE = "分享图纸图片"
    const val EMPTY = "请选择一张图片"
    const val READ_FAIL = "无法读取图片"
    const val DECODE_FAIL = "无法解码图片"
    const val NOTE = "每个格子取原图对应区域的平均色，匹配到固定色板；用量清单按格数排序。"

    val PALETTE: List<BeadColor> = listOf(
        BeadColor("P01", "白色", 0xFFFFFF),
        BeadColor("P02", "奶白", 0xF7F2E7),
        BeadColor("P03", "浅灰", 0xC9CCD1),
        BeadColor("P04", "深灰", 0x6E7378),
        BeadColor("P05", "黑色", 0x1E1E1E),
        BeadColor("P06", "米色", 0xE8D5B5),
        BeadColor("P07", "浅棕", 0xB98A5A),
        BeadColor("P08", "深棕", 0x6B4226),
        BeadColor("P09", "肤色", 0xF5C9A6),
        BeadColor("P10", "大红", 0xD62828),
        BeadColor("P11", "西瓜红", 0xF05A5A),
        BeadColor("P12", "粉红", 0xF7A8C4),
        BeadColor("P13", "玫红", 0xC2185B),
        BeadColor("P14", "橙色", 0xF28C28),
        BeadColor("P15", "杏黄", 0xF7C873),
        BeadColor("P16", "柠檬黄", 0xF7E04A),
        BeadColor("P17", "草绿", 0x7CB342),
        BeadColor("P18", "墨绿", 0x2E6B3E),
        BeadColor("P19", "薄荷", 0x9FE2C4),
        BeadColor("P20", "天蓝", 0x7EC8E3),
        BeadColor("P21", "宝蓝", 0x2F6FB3),
        BeadColor("P22", "深蓝", 0x1B3B6F),
        BeadColor("P23", "紫色", 0x8E5BB5),
        BeadColor("P24", "薰衣草", 0xC8B6E2),
        BeadColor("P25", "金色", 0xD4A93F),
        BeadColor("P26", "古铜", 0x8C6239),
    )

    fun hex(color: BeadColor): String = "#%06X".format(color.rgb)

    fun nearest(rgb: Int): BeadColor {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        var best = PALETTE[0]
        var bestDist = Int.MAX_VALUE
        for (color in PALETTE) {
            val cr = (color.rgb shr 16) and 0xFF
            val cg = (color.rgb shr 8) and 0xFF
            val cb = color.rgb and 0xFF
            val dist = (r - cr) * (r - cr) * 3 + (g - cg) * (g - cg) * 4 + (b - cb) * (b - cb) * 2
            if (dist < bestDist) {
                bestDist = dist
                best = color
            }
        }
        return best
    }

    fun quantize(pixels: IntArray, width: Int, height: Int, grid: Int): Pattern {
        val n = grid.coerceIn(8, 96)
        val cells = ArrayList<Cell>(n * n)
        val counts = LinkedHashMap<BeadColor, Int>()
        for (gy in 0 until n) {
            val y0 = gy * height / n
            val y1 = ((gy + 1) * height / n).coerceAtLeast(y0 + 1)
            for (gx in 0 until n) {
                val x0 = gx * width / n
                val x1 = ((gx + 1) * width / n).coerceAtLeast(x0 + 1)
                var sr = 0L
                var sg = 0L
                var sb = 0L
                var count = 0L
                for (y in y0 until y1.coerceAtMost(height)) {
                    for (x in x0 until x1.coerceAtMost(width)) {
                        val c = pixels[y * width + x]
                        sr += (c shr 16) and 0xFF
                        sg += (c shr 8) and 0xFF
                        sb += c and 0xFF
                        count++
                    }
                }
                val avg = if (count == 0L) 0 else {
                    ((sr / count).toInt() shl 16) or ((sg / count).toInt() shl 8) or (sb / count).toInt()
                }
                val color = nearest(avg)
                cells += Cell(color)
                counts[color] = (counts[color] ?: 0) + 1
            }
        }
        val usage = counts.entries.sortedByDescending { it.value }.map { it.key to it.value }
        return Pattern(n, cells, usage)
    }
}
