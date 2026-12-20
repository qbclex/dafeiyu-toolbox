package com.dafeiyu.toolsapp.feature.culture.novel.legado

import android.text.TextPaint
import kotlin.math.max

/**
 * 中文排版器 —— 移植自 legado-E（阅读Sigma）的 ZhLayout + TextChapterLayout 核心断行算法。
 * 与 StaticLayout 不同，这里按国人习惯处理标点避头尾：
 *  - 行尾禁则：，。？！、）”】》等不能出现在行首
 *  - 行首禁则：“（【《‘ 等不能留在行尾
 *  - 首行缩进、两端对齐、标点压缩
 *
 * 分页与渲染共用同一个断行结果：paginate() 产出的页字符串已用 \n 断好行，
 * 渲染层只需按行绘制，不再二次 wrap，从而彻底消除错位。
 */
object ChineseTypesetter {

    /** 禁则：不能出现在行首（即上一行末尾必须带上它）。 */
    private val NO_LINE_START = charArrayOf(
        '，', '。', '：', '？', '！', '、', '”', '’', '）', '》',
        '】', ')', '>', ']', ',', '.', '?', '!', ':', '」', '；', ';', '〉', '』', '〕', '］', '％', '%'
    )

    /** 禁则：不能出现在行尾（必须推到下一行）。 */
    private val NO_LINE_END = charArrayOf(
        '“', '（', '《', '【', '‘', '(', '<', '[', '{', '「', '〈', '『', '〔', '［'
    )

    private fun inSet(c: Char, set: CharArray): Boolean {
        for (s in set) if (s == c) return true
        return false
    }

    data class Line(
        val text: String,
        val width: Float,
        val isParagraphStart: Boolean,
    )

    data class Config(
        val indentChars: Int = 2,
        val justify: Boolean = true,
        val letterSpacing: Float = 0f,
    )

    /**
     * 对单个自然段断行。返回行列表，首行含全角缩进。
     */
    fun layoutParagraph(text: String, paint: TextPaint, width: Float, config: Config): List<Line> {
        if (text.isEmpty()) return emptyList()
        val chars = text.toCharArray()
        val widths = FloatArray(chars.size)
        paint.getTextWidths(text, widths)
        val indent = if (config.indentChars > 0) "　".repeat(config.indentChars) else ""
        val indentWidth = if (indent.isNotEmpty()) paint.measureText(indent) else 0f

        val result = ArrayList<Line>()
        var start = 0
        var lineIndex = 0
        val available = width - indentWidth

        while (start < chars.size) {
            val isFirst = lineIndex == 0
            val avail = if (isFirst) available else width
            var end = start
            var used = 0f
            while (end < chars.size) {
                val cw = widths[end] + config.letterSpacing
                if (used + cw > avail && end > start) break
                used += cw
                end++
            }
            end = adjustBreak(chars, widths, start, end, avail, config)

            val raw = String(chars, start, end - start)
            val lineText = if (isFirst && indent.isNotEmpty()) indent + raw else raw
            val lineWidth = usedOf(chars, widths, start, end, config) + if (isFirst) indentWidth else 0f
            result.add(Line(lineText, lineWidth, isFirst))
            start = end
            lineIndex++
        }
        return result
    }

    private fun usedOf(
        chars: CharArray, widths: FloatArray, start: Int, end: Int, config: Config
    ): Float {
        var u = 0f
        for (i in start until end) u += widths[i] + config.letterSpacing
        return u
    }

    /** 按 legado ZhLayout 规则调整断行点，避免标点落在禁止位置。 */
    private fun adjustBreak(
        chars: CharArray,
        widths: FloatArray,
        start: Int,
        rawEnd: Int,
        available: Float,
        config: Config,
    ): Int {
        if (rawEnd >= chars.size) return rawEnd
        var end = rawEnd.coerceAtLeast(start + 1) // 兜底：至少前进一个字符，杜绝死循环

        // 规则1：下一字是禁行首标点 → 尽量拉到本行；实在放不下就让出一个字
        val next = chars[end]
        if (inSet(next, NO_LINE_START)) {
            val need = widths[end] + config.letterSpacing
            val curUsed = usedOf(chars, widths, start, end, config)
            val allowOver = max(2f, need * 0.4f) // 允许标点轻微悬挂
            if (curUsed + need <= available + allowOver) {
                end++
            } else if (end > start + 1) {
                end--
            }
        }

        // 规则2：本行末字是禁行尾标点 → 推到下一行
        if (end > start && inSet(chars[end - 1], NO_LINE_END) && end > start + 1) {
            end--
        }

        // 规则3：避免下一行行首只有一个禁则标点
        if (end == start + 1 && inSet(chars.getOrElse(end) { ' ' }, NO_LINE_START)) {
            end = (start + 2).coerceAtMost(chars.size)
        }
        return end
    }

    /**
     * 把正文按真实断行结果分页。每页是一个已经用 \n 断好行的字符串。
     * 分页与渲染共用本类的断行结果，渲染层不再二次 wrap。
     */
    fun paginateWithHeight(
        body: String,
        paint: TextPaint,
        width: Float,
        pageHeight: Float,
        firstPageHeight: Float,
        lineHeight: Float,
        config: Config = Config(),
    ): List<String> {
        if (body.isBlank() || width <= 0 || lineHeight <= 0) return listOf("")
        val paragraphs = body.split("\n").filter { it.isNotBlank() }
        val pages = ArrayList<String>()
        val lines = ArrayList<String>()
        var used = 0f

        fun capacity(first: Boolean) = ((if (first) firstPageHeight else pageHeight) / lineHeight).toInt().coerceAtLeast(3)
        var cap = capacity(true)

        fun flush() {
            if (lines.isNotEmpty()) {
                pages.add(lines.joinToString("\n"))
                lines.clear()
            }
        }

        for ((pIndex, para) in paragraphs.withIndex()) {
            if (pIndex > 0) {
                val need = lineHeight * 0.5f
                if (used + need > cap * lineHeight) {
                    flush(); used = 0f; cap = capacity(false)
                } else {
                    lines.add(""); used += need
                }
            }
            for (line in layoutParagraph(para, paint, width, config)) {
                if (used + lineHeight > cap * lineHeight) {
                    flush(); used = 0f; cap = capacity(false)
                }
                lines.add(line.text)
                used += lineHeight
            }
        }
        flush()
        return pages.ifEmpty { listOf("") }
    }
}
