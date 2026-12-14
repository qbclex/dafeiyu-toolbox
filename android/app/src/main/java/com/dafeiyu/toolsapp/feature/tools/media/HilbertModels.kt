package com.dafeiyu.toolsapp.feature.tools.media

/**
 * 希尔伯特曲线像素混淆 —— `nx9` 屏。
 */
object HilbertKit {
    const val TITLE = "混淆图"
    const val SCRAMBLE = "混淆"
    const val RESTORE = "还原"
    const val ROUNDS = "混淆轮数"
    const val NOTE = "希尔伯特曲线保持空间局部性，混淆后仍可在相邻像素中看到色块。"
    const val EMPTY = "请选择一张图片"

    fun nextPowerOfTwo(value: Int): Int {
        var n = 1
        while (n < value) n = n shl 1
        return n
    }

    fun hilbertOrder(n: Int): IntArray {
        val size = nextPowerOfTwo(n.coerceAtLeast(1))
        val order = IntArray(size * size)
        for (d in order.indices) {
            val (x, y) = d2xy(size, d)
            order[d] = y * size + x
        }
        return order
    }

    fun scramble(pixels: IntArray, width: Int, height: Int, rounds: Int = 1): IntArray {
        if (width <= 0 || height <= 0 || pixels.isEmpty()) return pixels.copyOf()
        val n = nextPowerOfTwo(maxOf(width, height))
        val order = hilbertOrder(n)
        var current = IntArray(n * n)
        for (y in 0 until height) {
            for (x in 0 until width) current[y * n + x] = pixels[y * width + x]
        }
        repeat(rounds.coerceIn(1, 8)) {
            val next = IntArray(current.size)
            for (d in current.indices) next[order[d]] = current[d]
            current = next
        }
        return crop(current, n, width, height)
    }

    fun unscramble(pixels: IntArray, width: Int, height: Int, rounds: Int = 1): IntArray {
        if (width <= 0 || height <= 0 || pixels.isEmpty()) return pixels.copyOf()
        val n = nextPowerOfTwo(maxOf(width, height))
        val order = hilbertOrder(n)
        var current = IntArray(n * n)
        for (y in 0 until height) {
            for (x in 0 until width) current[y * n + x] = pixels[y * width + x]
        }
        repeat(rounds.coerceIn(1, 8)) {
            val next = IntArray(current.size)
            for (d in current.indices) next[d] = current[order[d]]
            current = next
        }
        return crop(current, n, width, height)
    }

    private fun crop(square: IntArray, n: Int, width: Int, height: Int): IntArray {
        val out = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) out[y * width + x] = square[y * n + x]
        }
        return out
    }

    private fun d2xy(n: Int, d: Int): Pair<Int, Int> {
        var rx: Int
        var ry: Int
        var t = d
        var x = 0
        var y = 0
        var s = 1
        while (s < n) {
            rx = 1 and (t / 2)
            ry = 1 and (t xor rx)
            val (nx, ny) = rotate(s, x, y, rx, ry)
            x = nx + s * rx
            y = ny + s * ry
            t /= 4
            s *= 2
        }
        return x to y
    }

    private fun rotate(n: Int, x: Int, y: Int, rx: Int, ry: Int): Pair<Int, Int> = when {
        ry == 0 -> if (rx == 1) (n - 1 - x) to (n - 1 - y) else y to x
        else -> x to y
    }
}
