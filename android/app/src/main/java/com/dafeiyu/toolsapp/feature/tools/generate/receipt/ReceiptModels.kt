package com.dafeiyu.toolsapp.feature.tools.generate.receipt

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 趣味小票 —— `t78`/`dx5`：快乐账单，自定义条目与非真实凭证声明。
 * 金额区间 0～9999999.99、最多两位小数；未填金额的条目不计入虚构合计。
 */
object ReceiptKit {
    data class Item(val name: String, val amount: BigDecimal?)
    data class ParseResult(
        val items: List<Item>,
        val errors: List<String>,
        val overflow: Int,
        val total: BigDecimal,
    )

    const val TITLE = "趣味小票"
    const val NAME = "小票标题"
    const val NAME_HINT = "最多 40 字"
    const val ITEMS = "创作条目"
    const val ITEMS_HINT = "每行 名称 | 金额；金额可留空，最多 15 行"
    const val ITEMS_SAMPLE = "示例：一杯好心情 | 12.50。金额为 0～9999999.99，最多两位小数；名称最多 40 字。未填金额的条目不计入虚构合计。"
    const val DATE = "创作日期／纪念日"
    const val DATE_HINT = "例如：2026-11-14 或 一个晴天"
    const val FOOTER = "结尾寄语"
    const val FOOTER_HINT = "最多 80 字"
    const val COPYRIGHT = "© 大肥鱼工具箱"
    const val FAKE_NOTE = "非真实凭证"
    const val EXPORT = "导出小票 PNG"
    const val NEED_ONE = "添加至少一个有效条目后可导出。"

    private val AMOUNT = Regex("^\\d{1,7}(\\.\\d{1,2})?$")
    private val MAX = BigDecimal("9999999.99")

    fun format(amount: BigDecimal): String = "¥" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString()

    fun parse(text: String): ParseResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val errors = ArrayList<String>()
        val items = ArrayList<Item>()
        var overflow = 0
        lines.forEachIndexed { index, line ->
            if (index >= 15) {
                overflow++
                return@forEachIndexed
            }
            val no = index + 1
            val parts = line.split('|', limit = 2)
            val name = parts[0].trim()
            if (name.isEmpty() || name.length > 40) {
                errors += "第 $no 行格式有误：请检查名称和金额。修正后才能导出。"
                return@forEachIndexed
            }
            val amountText = if (parts.size > 1) parts[1].trim() else ""
            if (amountText.isEmpty()) {
                items += Item(name, null)
                return@forEachIndexed
            }
            if (!AMOUNT.matches(amountText)) {
                errors += "第 $no 行格式有误：请检查名称和金额。修正后才能导出。"
                return@forEachIndexed
            }
            val amount = BigDecimal(amountText)
            if (amount > MAX) {
                errors += "第 $no 行格式有误：请检查名称和金额。修正后才能导出。"
                return@forEachIndexed
            }
            items += Item(name, amount)
        }
        if (overflow > 0) {
            errors += "超过 15 行的 $overflow 个条目未加入；如需保留，请分开创作。"
        }
        val total = items.mapNotNull { it.amount }.fold(BigDecimal.ZERO) { a, b -> a + b }
        return ParseResult(items, errors, overflow, total)
    }
}
