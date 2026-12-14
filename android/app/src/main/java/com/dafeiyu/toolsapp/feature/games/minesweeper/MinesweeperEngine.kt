package com.dafeiyu.toolsapp.feature.games.minesweeper

import kotlin.random.Random

/**
 * 棋盘算法 —— 对应样本 `zx5.c0`(新局) / `zx5.k0`(翻开) / `g67`(插旗)。
 * 规则：首翻 9 格保护、Fisher–Yates 布雷、8 邻域计数、BFS 空白展开、胜负判定。
 * 原实现用 copy(mask) 位标志改字段（R8 对默认参数的优化）；这里用等价的数据复制。
 */
object MinesweeperEngine {

    fun newBoard(d: Difficulty): Board = Board(
        difficulty = d,
        cells = List(d.rows) { List(d.cols) { Cell(adjacent = -1) } },
        status = Status.PLAYING,
        detonated = null,
        started = false,
        elapsed = 0L,
    )

    fun reveal(board: Board, row: Int, col: Int, rnd: Random = Random.Default): Board {
        if (!board.inBounds(row, col)) return board
        val target = board.cellAt(row, col)
        if (target.revealed || target.flagged) return board
        if (board.status != Status.PLAYING) return board

        var b = board
        val d = b.difficulty
        if (!b.started) {
            b = placeMines(b, row, col, rnd)
        }

        if (b.cellAt(row, col).mine) {
            val shown = b.cells.map { rowList ->
                rowList.map { if (it.mine) it.copy(adjacent = -2, revealed = false) else it }
            }
            return b.copy(cells = shown, status = Status.LOST, detonated = row to col)
        }

        val grid = b.cells.map { it.toMutableList() }.toMutableList()
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.addLast(row to col)
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            val cur = grid[r][c]
            if (cur.revealed || cur.flagged || cur.mine) continue
            grid[r][c] = cur.copy(revealed = true)
            if (cur.adjacent == 0) {
                for (dr in -1..1) for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val rr = r + dr
                    val cc = c + dc
                    if (rr in 0 until d.rows && cc in 0 until d.cols) {
                        if (!grid[rr][cc].revealed) queue.addLast(rr to cc)
                    }
                }
            }
        }

        val revealed = grid.sumOf { r -> r.count { it.revealed } }
        val won = revealed == d.rows * d.cols - d.mines
        return b.copy(
            cells = grid,
            status = if (won) Status.WON else Status.PLAYING,
            started = true,
        )
    }

    private fun placeMines(board: Board, row: Int, col: Int, rnd: Random): Board {
        val d = board.difficulty
        val banned = HashSet<Int>()
        for (dr in -1..1) for (dc in -1..1) {
            val rr = row + dr
            val cc = col + dc
            if (rr in 0 until d.rows && cc in 0 until d.cols) banned += rr * d.cols + cc
        }
        val pool = ArrayList<Int>(d.rows * d.cols - banned.size)
        for (rr in 0 until d.rows) for (cc in 0 until d.cols) {
            val i = rr * d.cols + cc
            if (i !in banned) pool += i
        }
        // 手写 Fisher–Yates：i 从末尾到 1，rnd.nextInt(i+1) 交换。
        for (i in pool.lastIndex downTo 1) {
            val j = rnd.nextInt(i + 1)
            val t = pool[i]
            pool[i] = pool[j]
            pool[j] = t
        }
        val mines = pool.take(d.mines).toHashSet()

        val grid = List(d.rows) { r ->
            List(d.cols) { c ->
                val i = r * d.cols + c
                val isMine = i in mines
                val adj = if (isMine) 0 else countAdjacent(r, c, d, mines)
                Cell(mine = isMine, adjacent = adj)
            }
        }
        return board.copy(cells = grid)
    }

    private fun countAdjacent(r: Int, c: Int, d: Difficulty, mines: Set<Int>): Int {
        var n = 0
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val rr = r + dr
            val cc = c + dc
            if (rr in 0 until d.rows && cc in 0 until d.cols && rr * d.cols + cc in mines) n++
        }
        return n
    }

    fun toggleFlag(board: Board, row: Int, col: Int): Board {
        if (!board.inBounds(row, col)) return board
        val cell = board.cellAt(row, col)
        if (cell.revealed || board.status != Status.PLAYING) return board
        val grid = board.cells.map { it.toMutableList() }.toMutableList()
        grid[row][col] = cell.copy(flagged = !cell.flagged)
        return board.copy(cells = grid)
    }
}
