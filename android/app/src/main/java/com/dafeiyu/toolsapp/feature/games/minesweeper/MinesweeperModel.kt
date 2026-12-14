package com.dafeiyu.toolsapp.feature.games.minesweeper

/**
 * 棋盘模型 —— 对应样本里的 `h63`(难度) / `rk4`(状态) / `bm1`(格) / `s57`(盘面)。
 * 字段语义由原类 toString() 的原始字段名还原；默认值、特殊值与 report/扫雷-棋盘算法还原.md 一致。
 */
enum class Difficulty(val label: String, val rows: Int, val cols: Int, val mines: Int) {
    BEGINNER("初级", 9, 9, 10),
    INTERMEDIATE("中级", 16, 16, 40),
    EXPERT("专家", 16, 30, 99),
}

enum class Status { PLAYING, WON, LOST }

data class Cell(
    val mine: Boolean = false,
    val revealed: Boolean = false,
    val flagged: Boolean = false,
    /** -1 未计算；0..8 真实雷数；-2 踩雷后该雷格的标记。 */
    val adjacent: Int = -1,
)

data class Board(
    val difficulty: Difficulty,
    val cells: List<List<Cell>>,
    val status: Status,
    val detonated: Pair<Int, Int>?,
    val started: Boolean,
    val elapsed: Long,
) {
    val rows: Int get() = cells.size
    val cols: Int get() = cells.first().size
    val flagCount: Int get() = cells.sumOf { row -> row.count { it.flagged } }
    val mineCount: Int get() = difficulty.mines

    fun cellAt(r: Int, c: Int): Cell = cells[r][c]
    fun inBounds(r: Int, c: Int): Boolean = r in cells.indices && c in cells[0].indices
}
