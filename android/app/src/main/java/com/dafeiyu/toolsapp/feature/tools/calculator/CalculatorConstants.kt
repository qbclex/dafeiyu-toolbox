package com.dafeiyu.toolsapp.feature.tools.calculator

/**
 * 并在装置上核对过「函数」面板「数学常量」分区的文案）。
 *
 * 数值本身不在表里：dex 中常量条目只存符号/别名/说明/单位，
 * 数值由求值器按符号取值（见 ExpressionEvaluator）。
 */
object CalculatorConstantTable {

    val all: List<CalculatorConstant> = listOf(
        CalculatorConstant("π", "pi", "圆周率", "", ConstantSection.MATH),
        CalculatorConstant("e", "e", "自然对数的底", "", ConstantSection.MATH),
        CalculatorConstant("τ", "tau", "一整圈的弧度，2π", "", ConstantSection.MATH),
        CalculatorConstant("φ", "phi", "黄金分割比", "", ConstantSection.MATH),
        CalculatorConstant("c", "c", "真空光速", "m/s", ConstantSection.PHYSICS),
        CalculatorConstant("h", "h", "普朗克常量", "J·s", ConstantSection.PHYSICS),
        CalculatorConstant("ħ", "hbar", "约化普朗克常量，h/2π", "J·s", ConstantSection.PHYSICS),
        CalculatorConstant("qe", "qe", "元电荷", "C", ConstantSection.PHYSICS),
        CalculatorConstant("k", "k", "玻尔兹曼常量", "J/K", ConstantSection.PHYSICS),
        CalculatorConstant("NA", "NA", "阿伏伽德罗常量", "1/mol", ConstantSection.PHYSICS),
        CalculatorConstant("R", "R", "摩尔气体常量，N_A·k", "J/(mol·K)", ConstantSection.PHYSICS),
        CalculatorConstant("F", "F", "法拉第常量，N_A·e", "C/mol", ConstantSection.PHYSICS),
        CalculatorConstant("g", "g", "标准重力加速度", "m/s²", ConstantSection.PHYSICS),
        CalculatorConstant("atm", "atm", "标准大气压", "Pa", ConstantSection.PHYSICS),
    )

    /** 符号 + 别名 -> 条目；求值器按此解析标识符 */
    val byIdentifier: Map<String, CalculatorConstant> =
        all.flatMap { listOf(it.symbol to it, it.alias to it) }.toMap()

    /** 可用于「隐式乘法」判断的符号集合（例如 2π） */
    val identifiers: Set<String> = byIdentifier.keys
}
