package com.dafeiyu.toolsapp.feature.tools.calculator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.math.BigDecimal

/**
 * 计算器状态机 —— 行为对齐装置实测（work/device 下的基准 JSON）。
 *
 * 实测到的两个非直觉行为，此处如实复现：
 *
 * 1. **实时预览**：每敲一个键都会试算，结果显示在第二行；表达式不完整时第二行是 `—`。
 *    实测证据：`5+5=` 得 10，随后 `ans*2` 预览显示 20，按 `=` 得 **40**（而不是 20）。
 *
 * 字段用 Compose 快照状态，屏幕直接读取即可重组（1.0.3 的 revision 自增方案从未被组合读取，
 * 导致按键无效）。
 */
class CalculatorViewModel(initial: CalculatorSettings = CalculatorSettings()) {

    data class HistoryEntry(val expression: String, val result: String)

    var settings by mutableStateOf(initial)
        private set

    /** 第一行：表达式原文 */
    var expression by mutableStateOf("0")
        private set

    /** 第二行：预览 / 结果 */
    var preview by mutableStateOf(CalculatorFormatter.PLACEHOLDER)
        private set

    var ans by mutableStateOf<BigDecimal?>(null)
        private set

    var mem by mutableStateOf<BigDecimal?>(null)
        private set

    val history: MutableList<HistoryEntry> = mutableListOf()

    val isError: Boolean get() = preview == CalculatorFormatter.PLACEHOLDER

    // ------------------------------------------------------------ 输入

    fun press(key: KeySpec) {
        when (key.kind) {
            KeyKind.DIGIT, KeyKind.OPERATOR, KeyKind.CONSTANT, KeyKind.FUNCTION ->
                append(key.insert ?: return)
            KeyKind.ACTION -> if (key.label == "清空") clear()
            KeyKind.EVALUATE -> commit()
        }
    }

    /** 面板里插入 sin( 之类的函数串 */
    fun insertFunction(fn: CalculatorFunction) {
        val head = fn.usage.substringBefore(')').substringBefore(',')
        append(head + "(")
    }

    fun insertConstant(c: CalculatorConstant) = append(c.alias)

    /** 按过 `=` 之后，新输入应当另起一个表达式（实测：5+5= 后按 ans，式子变为 ans） */
    private var afterEquals = false

    private fun append(text: String) {
        if (afterEquals) { expression = ""; afterEquals = false }
        if (expression == "0") expression = if (text == ".") "0" else ""
        expression += text
        recomputePreview(commitAns = true)
    }

    fun backspace() {
        afterEquals = false
        expression = when {
            expression.length <= 1 -> "0"
            else -> expression.dropLast(1)
        }
        recomputePreview(commitAns = true)
    }

    fun clear() {
        expression = "0"
        afterEquals = false
        preview = CalculatorFormatter.PLACEHOLDER
    }

    // ------------------------------------------------------------ 求值

    /**
     */
    private fun recomputePreview(commitAns: Boolean) {
        val r = ExpressionEvaluator.evaluate(expression, settings, ans, mem)
        when (r) {
            is ExpressionEvaluator.Result.Ok -> {
                preview = CalculatorFormatter.format(r.value, settings)
                if (commitAns) ans = r.value
            }
            is ExpressionEvaluator.Result.Err ->
                preview = CalculatorFormatter.PLACEHOLDER
        }
    }

    fun commit() {
        val r = ExpressionEvaluator.evaluate(expression, settings, ans, mem)
        if (r is ExpressionEvaluator.Result.Ok) {
            preview = CalculatorFormatter.format(r.value, settings)
            ans = r.value
            history.add(0, HistoryEntry(expression, preview))
            afterEquals = true
        } else {
            preview = CalculatorFormatter.PLACEHOLDER
        }
    }

    fun plainResultForClipboard(): String =
        preview.replace(CalculatorFormatter.GROUP_SEPARATOR, "")

    fun updateSettings(block: (CalculatorSettings) -> CalculatorSettings) {
        settings = block(settings)
        recomputePreview(commitAns = false)
    }
}
