package com.dafeiyu.toolsapp.feature.tools.generate.maze

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import kotlin.random.Random

/**
 * 迷宫图纸 —— `mi`：种子迷宫，所有格子连通且任意两格之间只有一条路径。
 * 入口在左上、出口在右下；答案开关同时影响预览与导出。
 */
object MazeKit {
    const val TITLE = "迷宫图纸"
    const val RANGE = "迷宫边长须为 2–35 格"
    const val ENTRY = "入口 ↓"
    const val EXIT = "出口 ↓"
    const val ANSWER = "答案"
    const val SEED = "种子"
    const val EXPORT = "导出图片"
    const val NOTE = "所有格子连通且任意两格之间只有一条路径。同一网格和种子会生成相同迷宫；答案开关同时影响预览与导出。"

    private const val N = 1
    private const val E = 2
    private const val S = 4
    private const val W = 8

    data class Maze(val n: Int, val open: IntArray, val path: List<Int>)

    fun generate(n: Int, seed: Long): Maze {
        val size = n.coerceIn(2, 35)
        val open = IntArray(size * size)
        val visited = BooleanArray(size * size)
        val rnd = Random(seed)
        val stack = ArrayDeque<Int>()
        var current = 0
        visited[0] = true
        stack.addLast(0)
        while (stack.isNotEmpty()) {
            current = stack.last()
            val x = current % size
            val y = current / size
            val options = ArrayList<Int>(4)
            if (y > 0 && !visited[current - size]) options.add(0)
            if (x < size - 1 && !visited[current + 1]) options.add(1)
            if (y < size - 1 && !visited[current + size]) options.add(2)
            if (x > 0 && !visited[current - 1]) options.add(3)
            if (options.isEmpty()) {
                stack.removeLast()
                continue
            }
            when (options[rnd.nextInt(options.size)]) {
                0 -> {
                    open[current] = open[current] or N
                    open[current - size] = open[current - size] or S
                    visited[current - size] = true
                    stack.addLast(current - size)
                }
                1 -> {
                    open[current] = open[current] or E
                    open[current + 1] = open[current + 1] or W
                    visited[current + 1] = true
                    stack.addLast(current + 1)
                }
                2 -> {
                    open[current] = open[current] or S
                    open[current + size] = open[current + size] or N
                    visited[current + size] = true
                    stack.addLast(current + size)
                }
                else -> {
                    open[current] = open[current] or W
                    open[current - 1] = open[current - 1] or E
                    visited[current - 1] = true
                    stack.addLast(current - 1)
                }
            }
        }
        return Maze(size, open, solve(size, open))
    }

    fun solve(n: Int, open: IntArray): List<Int> {
        val target = n * n - 1
        val prev = IntArray(n * n) { -2 }
        prev[0] = -1
        val queue = ArrayDeque<Int>()
        queue.addLast(0)
        while (queue.isNotEmpty()) {
            val cell = queue.removeFirst()
            if (cell == target) break
            val x = cell % n
            val y = cell / n
            val mask = open[cell]
            val next = ArrayList<Int>(4)
            if (mask and N != 0 && y > 0) next.add(cell - n)
            if (mask and E != 0 && x < n - 1) next.add(cell + 1)
            if (mask and S != 0 && y < n - 1) next.add(cell + n)
            if (mask and W != 0 && x > 0) next.add(cell - 1)
            for (candidate in next) {
                if (prev[candidate] == -2) {
                    prev[candidate] = cell
                    queue.addLast(candidate)
                }
            }
        }
        if (prev[target] == -2) return emptyList()
        val path = ArrayList<Int>()
        var cell = target
        while (cell != -1) {
            path.add(cell)
            cell = prev[cell]
        }
        path.reverse()
        return path
    }

    fun render(maze: Maze, showAnswer: Boolean, cellSize: Int = 18): GenImage {
        val n = maze.n
        val cell = cellSize.coerceIn(8, 40)
        val margin = 28
        val dim = n * cell + margin * 2
        val bg = 0xFFF7F1E3.toInt()
        val wallColor = 0xFF3A2E24.toInt()
        val pathColor = 0xFFD1495B.toInt()
        val entryColor = 0xFF2E7D32.toInt()
        val pixels = IntArray(dim * dim) { bg }
        fun plot(x: Int, y: Int, color: Int) {
            if (x in 0 until dim && y in 0 until dim) pixels[y * dim + x] = color
        }
        fun thick(x: Int, y: Int) {
            for (dy in 0..1) for (dx in 0..1) plot(x + dx, y + dy, wallColor)
        }
        for (row in 0 until n) {
            for (col in 0 until n) {
                val x0 = margin + col * cell
                val y0 = margin + row * cell
                val mask = maze.open[row * n + col]
                if (mask and N == 0) for (i in 0..cell) thick(x0 + i, y0)
                if (mask and W == 0) for (i in 0..cell) thick(x0, y0 + i)
                if (row == n - 1 && mask and S == 0) for (i in 0..cell) thick(x0 + i, y0 + cell - 2)
                if (col == n - 1 && mask and E == 0) for (i in 0..cell) thick(x0 + cell - 2, y0 + i)
            }
        }
        for (dx in 0 until cell) {
            plot(margin + dx, margin, bg)
            plot(margin + dx, margin + 1, bg)
        }
        val exitStart = margin + (n - 1) * cell
        for (dx in 0 until cell) {
            plot(exitStart + dx, margin + n * cell - 2, bg)
            plot(exitStart + dx, margin + n * cell - 1, bg)
        }
        for (i in 0 until cell / 2) {
            for (dx in -i..i) plot(margin + cell / 2 + dx, margin - 14 + i, entryColor)
            for (dx in -i..i) plot(exitStart + cell / 2 + dx, margin + n * cell + 12 - i, pathColor)
        }
        if (showAnswer) {
            for (cellIndex in maze.path) {
                val cx = margin + (cellIndex % n) * cell + cell / 2
                val cy = margin + (cellIndex / n) * cell + cell / 2
                for (dy in -2..2) for (dx in -2..2) {
                    if (dx * dx + dy * dy <= 5) plot(cx + dx, cy + dy, pathColor)
                }
            }
        }
        return GenImage(dim, dim, pixels)
    }

    fun seedHash(text: String): Long = GenPixels.hashSeed(text)
}
