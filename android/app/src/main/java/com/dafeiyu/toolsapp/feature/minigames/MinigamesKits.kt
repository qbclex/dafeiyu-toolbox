package com.dafeiyu.toolsapp.feature.minigames

import kotlin.random.Random

// ---------------- 2048 ----------------

object Game2048Kit {
    const val SIZE = 4
    const val START_TILES = 2
    const val WIN_VALUE = 2048

    data class State(
        val cells: List<Int> = List(SIZE * SIZE) { 0 },
        val score: Int = 0,
        val won: Boolean = false,
        val over: Boolean = false,
    )

    enum class Dir { UP, DOWN, LEFT, RIGHT }

    fun start(random: Random = Random.Default): State {
        var s = State()
        repeat(START_TILES) { s = spawn(s, random) }
        return s
    }

    fun spawn(state: State, random: Random): State {
        val empty = state.cells.indices.filter { state.cells[it] == 0 }
        if (empty.isEmpty()) return state
        val index = empty.random(random)
        val value = if (random.nextInt(10) == 0) 4 else 2
        val cells = state.cells.toMutableList()
        cells[index] = value
        return state.copy(cells = cells)
    }

    fun move(state: State, dir: Dir, random: Random = Random.Default): State {
        if (state.over) return state
        val merged = Array(SIZE) { IntArray(SIZE) }
        for (i in 0 until SIZE) for (j in 0 until SIZE) merged[i][j] = state.cells[i * SIZE + j]
        var gained = 0

        fun slide(line: IntArray): IntArray {
            val values = line.filter { it != 0 }.toMutableList()
            val out = mutableListOf<Int>()
            var k = 0
            while (k < values.size) {
                if (k + 1 < values.size && values[k] == values[k + 1]) {
                    out += values[k] * 2
                    gained += values[k] * 2
                    k += 2
                } else {
                    out += values[k]
                    k++
                }
            }
            while (out.size < SIZE) out += 0
            return out.toIntArray()
        }

        val before = merged.map { it.copyOf() }
        when (dir) {
            Dir.LEFT, Dir.RIGHT -> for (i in 0 until SIZE) {
                var line = merged[i].copyOf()
                if (dir == Dir.RIGHT) line.reverse()
                line = slide(line)
                if (dir == Dir.RIGHT) line.reverse()
                merged[i] = line
            }
            Dir.UP, Dir.DOWN -> for (j in 0 until SIZE) {
                var line = IntArray(SIZE) { merged[it][j] }
                if (dir == Dir.DOWN) line.reverse()
                line = slide(line)
                if (dir == Dir.DOWN) line.reverse()
                for (i in 0 until SIZE) merged[i][j] = line[i]
            }
        }

        val changed = (0 until SIZE).any { i -> !before[i].contentEquals(merged[i]) }
        if (!changed) return state
        val flat = mutableListOf<Int>()
        for (i in 0 until SIZE) for (j in 0 until SIZE) flat += merged[i][j]
        val next = state.copy(cells = flat, score = state.score + gained)
        val won = next.won || next.cells.any { it >= WIN_VALUE }
        val withSpawn = spawn(next.copy(won = won), random)
        return withSpawn.copy(over = !canMove(withSpawn))
    }

    fun canMove(state: State): Boolean {
        if (state.cells.any { it == 0 }) return true
        for (i in 0 until SIZE) for (j in 0 until SIZE) {
            val v = state.cells[i * SIZE + j]
            if (j + 1 < SIZE && state.cells[i * SIZE + j + 1] == v) return true
            if (i + 1 < SIZE && state.cells[(i + 1) * SIZE + j] == v) return true
        }
        return false
    }
}

// ---------------- 四子棋 ----------------

object FourInRowKit {
    const val COLS = 7
    const val ROWS = 6
    const val EMPTY = 0
    const val P1 = 1
    const val P2 = 2

    data class State(
        val cells: List<Int> = List(COLS * ROWS) { EMPTY },
        val turn: Int = P1,
        val winner: Int = 0,
        val lastCol: Int = -1,
        val moves: Int = 0,
    )

    fun cell(state: State, row: Int, col: Int): Int = state.cells[row * COLS + col]

    fun dropRow(state: State, col: Int): Int {
        for (r in ROWS - 1 downTo 0) if (cell(state, r, col) == EMPTY) return r
        return -1
    }

    fun drop(state: State, col: Int): State {
        if (state.winner != 0) return state
        val row = dropRow(state, col)
        if (row < 0) return state
        val cells = state.cells.toMutableList()
        cells[row * COLS + col] = state.turn
        val next = state.copy(cells = cells, lastCol = col, moves = state.moves + 1)
        val win = winnerAt(cells, row, col)
        return if (win != 0) next.copy(winner = win)
        else next.copy(turn = if (state.turn == P1) P2 else P1)
    }

    fun winnerAt(cells: List<Int>, row: Int, col: Int): Int {
        val who = cells[row * COLS + col]
        if (who == EMPTY) return 0
        val dirs = arrayOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for ((dr, dc) in dirs) {
            var count = 1
            for (sign in intArrayOf(1, -1)) {
                var r = row + dr * sign
                var c = col + dc * sign
                while (r in 0 until ROWS && c in 0 until COLS && cells[r * COLS + c] == who) {
                    count++
                    r += dr * sign
                    c += dc * sign
                }
            }
            if (count >= 4) return who
        }
        return 0
    }

    fun validCols(state: State): List<Int> =
        (0 until COLS).filter { dropRow(state, it) >= 0 }

    fun isDraw(state: State): Boolean = state.winner == 0 && state.moves >= COLS * ROWS

    /** 三档人机：简单随机、普通优先拦截、困难一步胜/挡 + 中心权重。 */
    fun aiMove(state: State, difficulty: Int, random: Random = Random.Default): Int {
        val cols = validCols(state)
        if (cols.isEmpty()) return -1
        if (difficulty <= 0) return cols.random(random)
        for (c in cols) if (drop(state, c).winner == state.turn) return c
        val opponent = if (state.turn == P1) P2 else P1
        for (c in cols) if (drop(state, c).winner == opponent) return c
        if (difficulty == 1) return cols.random(random)
        val center = cols.minByOrNull { kotlin.math.abs(it - COLS / 2) } ?: cols.first()
        return center
    }
}

// ---------------- 一笔画 ----------------

object OneStrokeKit {
    const val GRID = 4
    const val LEVELS = 120
    const val PREF_KEY = "one_stroke_progress"

    data class Level(val index: Int, val edges: Set<Long>, val nodes: Set<Int>, val start: Int) {
        fun edgeKey(a: Int, b: Int): Long = (minOf(a, b).toLong() shl 32) or maxOf(a, b).toLong()
        fun hasEdge(a: Int, b: Int): Boolean = edgeKey(a, b) in edges
        fun neighbors(n: Int): List<Int> = nodes.filter { it != n && hasEdge(n, it) }
    }

    fun generate(): List<Level> {
        val out = mutableListOf<Level>()
        var seed = 7L
        while (out.size < LEVELS) {
            seed++
            val level = build(seed, out.size)
            if (level != null) out += level
        }
        return out
    }

    private fun build(seed: Long, index: Int): Level? {
        val random = Random(seed * 7919)
        val steps = 5 + (index % 20) / 2
        var node = random.nextInt(GRID * GRID)
        val edges = mutableSetOf<Long>()
        val nodes = mutableSetOf(node)
        val visited = mutableSetOf(node)
        repeat(steps) {
            val candidates = neighborsOf(node).filter { it !in visited }
            if (candidates.isEmpty()) return@repeat
            val next = candidates.random(random)
            edges += (minOf(node, next).toLong() shl 32) or maxOf(node, next).toLong()
            nodes += next
            visited += next
            node = next
        }
        if (edges.size < 4) return null
        val odd = nodes.filter { n -> edgeCount(nodes, edges, n) % 2 == 1 }
        if (odd.size != 2) return null
        return Level(index, edges, nodes, odd.first())
    }

    private fun neighborsOf(n: Int): List<Int> {
        val r = n / GRID
        val c = n % GRID
        val out = mutableListOf<Int>()
        if (r > 0) out += n - GRID
        if (r < GRID - 1) out += n + GRID
        if (c > 0) out += n - 1
        if (c < GRID - 1) out += n + 1
        return out
    }

    private fun edgeCount(nodes: Set<Int>, edges: Set<Long>, n: Int): Int =
        nodes.count { it != n && ((minOf(it, n).toLong() shl 32) or maxOf(it, n).toLong()) in edges }

    fun completed(level: Level, used: Set<Long>): Boolean = used.size == level.edges.size

    fun canAdd(level: Level, used: Set<Long>, a: Int, b: Int): Boolean {
        val key = level.edgeKey(a, b)
        return level.hasEdge(a, b) && key !in used
    }
}

// ---------------- 跳一跳 ----------------

object JumpKit {
    const val MIN_CHARGE = 260L
    const val MAX_CHARGE = 1400L
    const val MIN_DISTANCE = 0.8f
    const val MAX_DISTANCE = 4.2f
    const val PERFECT_BONUS = 2

    fun distanceFor(chargeMs: Long): Float {
        val clamped = chargeMs.coerceIn(0, MAX_CHARGE)
        val ratio = clamped.toFloat() / MAX_CHARGE
        return MIN_DISTANCE + ratio * (MAX_DISTANCE - MIN_DISTANCE)
    }

    data class Platform(val center: Float, val width: Float)

    fun nextPlatforms(count: Int, random: Random): List<Platform> {
        val out = mutableListOf(Platform(2f, 1.6f))
        var x = 2f
        repeat(count) {
            val gap = 1.2f + random.nextFloat() * 2.4f
            x += gap
            out += Platform(x, 1.1f + random.nextFloat() * 0.7f)
        }
        return out
    }

    fun landing(currentX: Float, distance: Float, platforms: List<Platform>): Int {
        val target = currentX + distance
        return platforms.indexOfFirst { kotlin.math.abs(target - it.center) <= it.width / 2 }
    }

    fun perfect(currentX: Float, distance: Float, platform: Platform): Boolean =
        kotlin.math.abs(currentX + distance - platform.center) <= 0.12f
}

// ---------------- 最后空战 ----------------

object DogfightKit {
    const val TITLE = "最后空战"
    const val SHIP_SPEED = 0.02f
    /** 子弹速度：屏幕高度/毫秒（0.0011 ≈ 0.9 秒穿屏） */
    const val BULLET_SPEED = 0.0011f
    const val SPAWN_MS = 750
    const val COMBO_WINDOW = 1800L

    data class Enemy(var x: Float, var y: Float, val speed: Float, var hp: Int)
    data class Bullet(var x: Float, var y: Float)
    data class World(
        val enemies: List<Enemy> = emptyList(),
        val bullets: List<Bullet> = emptyList(),
        val shipX: Float = 0.5f,
        val score: Int = 0,
        val combo: Int = 0,
        val lives: Int = 1,
        val wave: Int = 1,
    )

    fun spawn(wave: Int, random: Random, elapsedMs: Long): Enemy =
        Enemy(
            x = 0.1f + random.nextFloat() * 0.8f,
            y = 0f,
            speed = 0.0006f + wave * 0.0002f + (elapsedMs / 60000f) * 0.0002f,
            hp = if (elapsedMs > 30000) 2 else 1,
        )

    fun clampShip(x: Float): Float = x.coerceIn(0.05f, 0.95f)

    fun hitTest(bullet: Bullet, enemy: Enemy): Boolean =
        kotlin.math.abs(bullet.x - enemy.x) < 0.06f && kotlin.math.abs(bullet.y - enemy.y) < 0.08f

    fun comboBonus(combo: Int): Int = if (combo > 0 && combo % 3 == 0) 3 else 1
}

