package com.dafeiyu.toolsapp.feature.tools.calculator

/**
 * 键盘布局 —— 按装置实测的坐标网格还原（5 列，首行 6 列，`清空` 占 2 格）。
 *
 * 以及装置实测：按 `×` 后表达式显示为 `*`、按 `÷` 显示 `/`、按 `−` 显示 `-`。
 */
enum class KeyKind { DIGIT, OPERATOR, FUNCTION, CONSTANT, ACTION, EVALUATE }

data class KeySpec(
    val label: String,
    val insert: String?,
    val kind: KeyKind,
    val span: Int = 1,
)

object CalculatorKeypad {

    /** 第一行：函数入口 + 常量 + 变量 + 分隔符 */
    val topRow: List<KeySpec> = listOf(
        KeySpec("函数", null, KeyKind.ACTION),
        KeySpec("π", "π", KeyKind.CONSTANT),
        KeySpec("e", "e", KeyKind.CONSTANT),
        KeySpec("x", "x", KeyKind.CONSTANT),
        KeySpec(",", ",", KeyKind.OPERATOR),
        KeySpec("%", "%", KeyKind.OPERATOR),
    )

    /** 主键盘：每行 5 格（`清空` 占前两格） */
    val rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("清空", null, KeyKind.ACTION, span = 2),
            KeySpec("(", "(", KeyKind.OPERATOR),
            KeySpec(")", ")", KeyKind.OPERATOR),
            KeySpec("÷", "/", KeyKind.OPERATOR),
        ),
        listOf(
            KeySpec("7", "7", KeyKind.DIGIT),
            KeySpec("8", "8", KeyKind.DIGIT),
            KeySpec("9", "9", KeyKind.DIGIT),
            KeySpec("^", "^", KeyKind.OPERATOR),
            KeySpec("×", "*", KeyKind.OPERATOR),
        ),
        listOf(
            KeySpec("4", "4", KeyKind.DIGIT),
            KeySpec("5", "5", KeyKind.DIGIT),
            KeySpec("6", "6", KeyKind.DIGIT),
            KeySpec("√", "√", KeyKind.FUNCTION),
            KeySpec("−", "-", KeyKind.OPERATOR),
        ),
        listOf(
            KeySpec("1", "1", KeyKind.DIGIT),
            KeySpec("2", "2", KeyKind.DIGIT),
            KeySpec("3", "3", KeyKind.DIGIT),
            KeySpec("!", "!", KeyKind.OPERATOR),
            KeySpec("+", "+", KeyKind.OPERATOR),
        ),
        listOf(
            KeySpec("0", "0", KeyKind.DIGIT),
            KeySpec(".", ".", KeyKind.DIGIT),
            KeySpec("E", "E", KeyKind.DIGIT),
            KeySpec("ans", "ans", KeyKind.CONSTANT),
            KeySpec("=", null, KeyKind.EVALUATE),
        ),
    )

    /** 键盘上可直接插入的字符（供 ViewModel 校验输入合法性） */
    val insertable: Set<String> =
        (topRow + rows.flatten()).mapNotNull { it.insert }.toSet()
}
