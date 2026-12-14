package com.dafeiyu.toolsapp.feature.games.snake

import kotlin.math.abs
import kotlin.random.Random

/** 网格 + 环绕几何 —— 对应 `a2b`（b=邻格，a=环绕曼哈顿距离）。 */
class SnakeGrid(val cols: Int, val rows: Int) {
    val size: Int = cols * rows
    val occupied = BooleanArray(size)
    val kind = IntArray(size)      // 0 空 / 1 障碍 / 3 蛇身
    val layers = IntArray(size)

    fun neighbor(idx: Int, d: Dir, wrap: Boolean): Int {
        var x = idx % cols + d.dx
        var y = idx / cols + d.dy
        if (wrap) {
            if (x < 0) x = cols - 1 else if (x >= cols) x = 0
            if (y < 0) y = rows - 1 else if (y >= rows) y = 0
        } else if (x !in 0 until cols || y !in 0 until rows) {
            return -1
        }
        return y * cols + x
    }

    fun distance(a: Int, b: Int, wrap: Boolean): Int {
        var dx = abs(a % cols - b % cols)
        var dy = abs(a / cols - b / cols)
        if (wrap) {
            if (dx > cols - dx) dx = cols - dx
            if (dy > rows - dy) dy = rows - dy
        }
        return dx + dy
    }
}

/**
 * 引擎 —— 对应 `h2b`（状态机/速度/计分/结算）+ `t2b`（蛇身环缓冲/浮动道具）。
 * 已还原：模式联动、速度公式、道具轮盘与磁吸、连击计分、七种终局、开局布置。
 * 未还原（见报告 §12）：对战对手 AI、粒子、音效、颜色表、排行榜序列化。
 */
class SnakeEngine(val settings: Settings, private val rng: Random = Random.Default) {

    val s: Settings = settings.normalized()
    val grid = SnakeGrid(s.cols, s.rows)

    var state: SnakeState = SnakeState.Idle
        private set
    var dir: Dir = Dir.Right
        private set
    var endReason: EndReason? = null
        private set

    private val body = ArrayDeque<Int>()
    private val turnQueue = ArrayDeque<Dir>()

    var score = 0
        private set
    var level = 1
        private set
    var combo = 0
        private set
    var maxCombo = 0
        private set
    var maxLength = 0
        private set
    var steps = 0
        private set
    var golden = 0
        private set
    var powerUps = 0
        private set
    var growCounter = 0
        private set
    var deathCell = -1
        private set

    /** 浮动道具（最多 8 个），Apple 永不过期。 */
    val markers = ArrayList<Marker>(8)

    private val effectEnds = HashMap<Effect, Long>()
    private var nextItemAt = 0L
    private var sincePick = -1L
    private var startedAt = 0L
    private var hasStarted = false

    val length: Int get() = body.size
    val bodyCells: List<Int> get() = body.toList()
    val head: Int get() = body.lastOrNull() ?: -1
    val tail: Int get() = body.firstOrNull() ?: -1

    fun active(e: Effect, now: Long): Boolean = (effectEnds[e] ?: 0L) > now

    fun elapsedMs(now: Long): Long = if (!hasStarted) 0 else (now - startedAt) / 1_000_000L

    /** `h2b.c()`：start + 0.9×等级 + 生存 t/14，效果乘算，夹 [2, 34]。 */
    fun speed(now: Long): Float {
        var v = s.startSpeed.toFloat()
        if (s.speedRamp) v += (level - 1) * 0.9f
        if (s.mode == Mode.Survival) v += elapsedMs(now) / 1000f / 14f
        v = minOf(v, s.maxSpeed.toFloat())
        if (active(Effect.Rush, now)) v *= 1.55f
        if (active(Effect.Calm, now)) v *= 0.62f
        if (active(Effect.Freeze, now)) v *= 0.75f
        return v.coerceIn(2f, 34f)
    }

    /** `h2b.q()`：每格毫秒 = 1000 / speed，下限 1ms。 */
    fun tickMillis(now: Long): Long =
        maxOf((1_000f / maxOf(speed(now), 2f)).toLong(), 1L)

    /** `h2b.m()`：竞速 90s 剩余；其它模式 -1。 */
    fun remainingMs(now: Long): Long {
        if (s.mode != Mode.Sprint) return -1
        return (90_000L - elapsedMs(now)).coerceAtLeast(0L)
    }

    /** `h2b.j()`：刷新间隔 4.0–6.0s（竞速）/ 6.5–9.75s（其它）。 */
    fun itemCooldownMs(): Long {
        val base = if (s.mode == Mode.Sprint) 4_000L else 6_500L
        return base + rng.nextLong(base / 2 + 1)
    }

    fun turn(d: Dir) {
        val last = turnQueue.lastOrNull() ?: dir
        if (d == last || d == last.opposite()) return
        if (turnQueue.size >= 2) turnQueue.removeFirst()
        turnQueue.addLast(d)
    }

    fun start(now: Long) {
        reset(now)
        state = SnakeState.Running
        startedAt = now
        hasStarted = true
    }

    fun pause() {
        if (state == SnakeState.Running) state = SnakeState.Paused
    }

    fun resume() {
        if (state == SnakeState.Paused) state = SnakeState.Running
    }

    fun abandon(now: Long) {
        if (state == SnakeState.Running || state == SnakeState.Paused) finish(EndReason.Abandoned)
    }

    /** `h2b.k()`：撒障碍 + 放蛇 + 首颗苹果。 */
    fun reset(now: Long) {
        grid.occupied.fill(false)
        grid.kind.fill(0)
        grid.layers.fill(0)
        body.clear()
        markers.clear()
        turnQueue.clear()
        effectEnds.clear()
        score = 0; level = 1; combo = 0; maxCombo = 0
        maxLength = s.startLength
        steps = 0; golden = 0; powerUps = 0; growCounter = 0
        deathCell = -1; endReason = null
        dir = Dir.Right
        nextItemAt = 0L
        sincePick = -1L
        startedAt = 0L
        hasStarted = false

        placeObstacles()

        val row = (s.rows + 1) / 2
        val n = s.startLength.coerceIn(2, s.cols - 2)
        for (i in 0 until n) {
            val cell = row * s.cols + (i + 1)
            body.addLast(cell)
            grid.kind[cell] = 3
            grid.occupied[cell] = true
            grid.layers[cell] += 1
        }
        nextItemAt = now + itemCooldownMs() * 1_000_000L
        ensureApple(now)
        state = SnakeState.Idle
    }

    private fun placeObstacles() {
        val target = s.obstacleDensity * grid.size / 100
        if (target <= 0) return
        var placed = 0
        var tries = 0
        val cx = (s.cols + 1) / 2
        val cy = (s.rows + 1) / 2
        while (placed < target && tries++ < 4_000) {
            var x = 1 + rng.nextInt(s.cols - 2)
            var y = 1 + rng.nextInt(s.rows - 2)
            val horizontal = rng.nextBoolean()
            val run = 1 + rng.nextInt(4)
            repeat(run) {
                if (x in 1 until s.cols - 1 && y in 1 until s.rows - 1) {
                    val cell = y * s.cols + x
                    if (grid.kind[cell] == 0 && !(x == cx && y == cy)) {
                        grid.kind[cell] = 1
                        grid.occupied[cell] = true
                        placed++
                    }
                }
                if (horizontal) x++ else y++
            }
        }
    }

    /** 一次 tick；返回非 null 表示本 tick 终局。 */
    fun step(now: Long): EndReason? {
        if (state != SnakeState.Running) return endReason
        if (s.mode == Mode.Sprint && remainingMs(now) == 0L) return finish(EndReason.TimeUp)

        val nextDir = turnQueue.removeFirstOrNull() ?: dir
        dir = nextDir
        val next = grid.neighbor(head, dir, s.wrapWalls)
        val ghost = active(Effect.Phase, now)

        if (next < 0) return finish(EndReason.Wall)
        if (grid.kind[next] == 1 && !ghost) return finish(EndReason.Wall)
        if (!ghost && grid.kind[next] == 3 && next != tail) return finish(EndReason.Self)

        val item = markerAt(next)?.item
        var delta = item?.lenDelta ?: 0
        if (delta < 0) {
            if (length + delta < 2) return finish(EndReason.Starved)
            delta = maxOf(delta, 2 - length)
        }

        if (item != null) eat(item, next, now)

        body.addLast(next)
        grid.kind[next] = 3
        grid.occupied[next] = true
        grid.layers[next] += 1
        steps += 1
        maxLength = maxOf(maxLength, length)

        repeat(maxOf(0, 1 - delta)) {
            val t = body.removeFirst()
            grid.layers[t] -= 1
            if (grid.layers[t] <= 0) {
                grid.kind[t] = 0
                grid.occupied[t] = false
            }
        }
        if (length <= 0) return finish(EndReason.Starved)

        expireMarkers(now)
        magnetStep(now)
        tickItemSpawn(now)
        return null
    }

    private fun eat(item: Item, cell: Int, now: Long) {
        removeMarkerAtPos(cell)
        if (item == Item.Apple) {
            score = maxOf(0, score + item.score)
            combo = 0
        } else {
            combo = if (sincePick >= 0L && now - sincePick <= 3_500_000_000L) combo + 1 else 0
            sincePick = now
            maxCombo = maxOf(combo, maxCombo)
            val gain = item.score + combo * 4
            score = maxOf(0, score + if (active(Effect.Double, now)) gain * 2 else gain)
            if (item == Item.Golden) {
                golden += 1
            } else {
                powerUps += 1
                growCounter += 1
                if (growCounter >= 5) {
                    growCounter = 0
                    level += 1
                }
            }
            item.effect()?.let { effectEnds[it] = now + 8_000_000_000L }
        }
    }

    private fun markerAt(cell: Int): Marker? = markers.firstOrNull { it.cell == cell }

    private fun removeMarkerAtPos(cell: Int) {
        val idx = markers.indexOfFirst { it.cell == cell }
        if (idx >= 0) markers.removeAt(idx)
    }

    private fun expireMarkers(now: Long) {
        markers.removeAll { it.expiresAtNanos != Long.MAX_VALUE && it.expiresAtNanos <= now }
    }

    private fun magnetStep(now: Long) {
        if (!active(Effect.Magnet, now)) return
        val h = head
        if (h < 0) return
        for (i in markers.indices) {
            val m = markers[i]
            if (m.item != Item.Apple && m.item != Item.Golden) continue
            val mc = m.cell
            val dx = h % s.cols - mc % s.cols
            val dy = h / s.cols - mc / s.cols
            val stepDx = if (dx > 0) 1 else if (dx < 0) -1 else 0
            val stepDy = if (dy > 0) 1 else if (dy < 0) -1 else 0
            val cand = if (dx != 0) {
                val x = mc % s.cols + stepDx
                if (x in 0 until s.cols) mc / s.cols * s.cols + x else -1
            } else if (dy != 0) {
                val y = mc / s.cols + stepDy
                if (y in 0 until s.rows) y * s.cols + mc % s.cols else -1
            } else -1
            if (cand >= 0 && grid.kind[cand] == 0 && !grid.occupied[cand] && markerAt(cand) == null) {
                markers[i] = m.copy(cell = cand)
            }
        }
    }

    private fun tickItemSpawn(now: Long) {
        if (!s.itemsEnabled) return
        ensureApple(now)
        if (markers.size >= 8) return
        if (now < nextItemAt) return
        nextItemAt = now + itemCooldownMs() * 1_000_000L
        val item = rollItem() ?: return
        val cell = pickFreeCell()
        if (cell == null) {
            finish(EndReason.Filled)
            return
        }
        markers += Marker(cell, item, now + item.declaredMs * 1_000_000L)
    }

    /** `h2b.e()`：场上必须有苹果，没有就补一颗。 */
    private fun ensureApple(now: Long) {
        if (markers.any { it.item == Item.Apple }) return
        val cell = pickFreeCell() ?: return
        markers += Marker(cell, Item.Apple, Long.MAX_VALUE)
    }

    private fun rollItem(): Item? {
        val pool = Item.entries.filter {
            it.weight > 0 && (it != Item.Toxin || s.toxinEnabled)
        }
        val total = pool.sumOf { it.weight }
        if (total <= 0) return null
        var r = rng.nextInt(total)
        for (it in pool) {
            r -= it.weight
            if (r < 0) return it
        }
        return null
    }

    private fun pickFreeCell(minDist: Int = 0): Int? {
        val ref = if (body.isNotEmpty()) head else -1
        val free = (0 until grid.size).filter {
            !grid.occupied[it] && grid.kind[it] == 0 && grid.layers[it] == 0 &&
                markerAt(it) == null &&
                (minDist <= 0 || ref < 0 || grid.distance(it, ref, s.wrapWalls) >= minDist)
        }
        if (free.isEmpty()) return if (minDist > 0) pickFreeCell(0) else null
        return free[rng.nextInt(free.size)]
    }

    private fun finish(reason: EndReason): EndReason {
        if (state == SnakeState.Finished || state == SnakeState.Dying) return reason
        endReason = reason
        deathCell = head
        state = SnakeState.Finished
        return reason
    }

    fun stats(now: Long): SnakeStats = SnakeStats(
        score = score,
        length = length,
        maxLength = maxLength,
        steps = steps,
        golden = golden,
        powerUps = powerUps,
        maxCombo = maxCombo,
        elapsedMs = elapsedMs(now),
    )
}
