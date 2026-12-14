package com.dafeiyu.toolsapp.feature.tools.generate.wordcloud

import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 文字云 —— `fsb`/`hv`：词语权重、轮廓排版与海报生成。
 * 解析规则来自文案：每行一个词（也接受空格/逗号分隔），最多 60 个不同词，
 * 每词最多 18 字，权重 1~100 的整数，未填默认为 1，同词权重合并上限 100。
 */
object WordCloudKit {
    enum class Shape(val label: String) { CIRCLE("圆形"), SQUARE("方形") }

    data class Word(val text: String, val weight: Int)
    data class ParseResult(val words: List<Word>, val ignored: Int, val overflow: Int, val errors: Int)
    data class Placed(val text: String, val x: Int, val y: Int, val size: Int, val colorIndex: Int, val vertical: Boolean)

    data class Palette(val name: String, val colors: List<Int>)

    const val TITLE = "文字云"
    const val SUBTITLE = "大肥鱼文字云 · 离线创作"
    const val WORDS = "词语与权重"
    const val WORDS_HINT = "每行一个词，如 大肥鱼:5；最多 60 个不同词"
    const val SHAPE = "轮廓"
    const val PALETTE = "作品配色"
    const val VERTICAL = "允许部分词语竖排"
    const val FOOTER = "底部落款（选填）"
    const val FOOTER_HINT = "留空不显示落款"
    const val EMPTY = "请先输入至少一个有效词语。"
    const val EXPORT = "导出海报"
    const val NOTE = "相同词语、参数与种子在同一设备字体下得到相同排版。不同设备的系统字体可能改变布局。"
    const val SAMPLE = "一杯慢下来的时间 | 12.50\n路边捡到的好心情 | 0\n和朋友多聊五分钟\n一场刚刚好的晚风 | 6.80"
    const val MAX_WORDS = 60

    val palettes: List<Palette> = listOf(
        Palette("海风", listOf(0xFF0B3954.toInt(), 0xFF087E8B.toInt(), 0xFF41B3A3.toInt(), 0xFFB5D8CC.toInt())),
        Palette("落日", listOf(0xFF6A2C70.toInt(), 0xFFB83B5E.toInt(), 0xFFF08A5D.toInt(), 0xFFF9ED69.toInt())),
        Palette("墨色", listOf(0xFF1A1A1A.toInt(), 0xFF4A4A4A.toInt(), 0xFF7A7A7A.toInt(), 0xFFB0A99F.toInt())),
    )

    fun parse(text: String): ParseResult {
        val parts = text.split('\n', ' ', ',', '，', '、').filter { it.isNotBlank() }
        val merged = LinkedHashMap<String, Int>()
        var ignored = 0
        var errors = 0
        for (raw in parts) {
            val word = raw.substringBefore(':').substringBefore('：').trim()
            val weightText = when {
                raw.contains(':') -> raw.substringAfter(':').trim()
                raw.contains('：') -> raw.substringAfter('：').trim()
                else -> ""
            }
            if (word.isEmpty() || word.length > 18) {
                errors++
                continue
            }
            val weight = when {
                weightText.isEmpty() -> 1
                else -> weightText.toIntOrNull()?.takeIf { it in 1..100 } ?: run {
                    errors++
                    continue
                }
            }
            val before = merged[word] ?: 0
            merged[word] = (before + weight).coerceAtMost(100)
        }
        val overflow = (merged.size - MAX_WORDS).coerceAtLeast(0)
        val words = merged.entries.sortedByDescending { it.value }.take(MAX_WORDS).map { Word(it.key, it.value) }
        return ParseResult(words, ignored, overflow, errors)
    }

    fun layout(words: List<Word>, width: Int, height: Int, shape: Shape, allowVertical: Boolean, seed: Long): List<Placed> {
        if (words.isEmpty()) return emptyList()
        val maxWeight = words.maxOf { it.weight }.coerceAtLeast(1)
        val placed = ArrayList<Placed>()
        val boxes = ArrayList<IntArray>()
        val cx = width / 2
        val cy = height / 2
        val limit = minOf(width, height) / 2 - 20
        for ((index, word) in words.withIndex()) {
            val size = (18 + 58.0 * sqrt(word.weight.toDouble() / maxWeight)).toInt()
            val vertical = allowVertical && word.text.length <= 4 && GenPixels.noise2(index, 9, seed) > 0.72f
            val w = if (vertical) size else (word.text.length * size * 0.98f).toInt()
            val h = if (vertical) (word.text.length * size * 1.02f).toInt() else size + 8
            var x = cx - w / 2
            var y = cy - h / 2
            var ok = false
            val steps = 720
            for (step in 0 until steps) {
                val angle = step * 0.35f
                val radius = limit * (step.toFloat() / steps)
                val px = cx + (cos(angle) * radius).toInt() - w / 2
                val py = cy + (sin(angle) * radius).toInt() - h / 2
                if (px < 8 || py < 8 || px + w > width - 8 || py + h > height - 8) continue
                if (shape == Shape.CIRCLE) {
                    val dx = px + w / 2f - cx
                    val dy = py + h / 2f - cy
                    if (sqrt(dx * dx + dy * dy) > limit) continue
                }
                if (boxes.any { it[0] < px + w && px < it[2] && it[1] < py + h && py < it[3] }) continue
                x = px
                y = py
                ok = true
                break
            }
            if (!ok) continue
            boxes += intArrayOf(x, y, x + w, y + h)
            placed += Placed(word.text, x, y, size, index % 4, vertical)
        }
        return placed
    }
}
