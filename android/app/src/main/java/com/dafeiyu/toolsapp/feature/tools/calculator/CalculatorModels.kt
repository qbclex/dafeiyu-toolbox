package com.dafeiyu.toolsapp.feature.tools.calculator

/**
 * 计算器模型定义。
 *
 * 以及装置上「设置」面板的实测项：
 *
 *   角度    : 角度 / 弧度 / 百分度
 *   记数法  : 自动 / 定点 / 科学 / 工程
 *   有效位数: 12        <- 与实测结果位数一致（1/3 = 0.333333333333）
 *   运算精度: 34        <- 与 java.math.MathContext.DECIMAL128 一致
 *
 * 面板里左芯片显示当前角度单位（DEG/RAD/…），右芯片显示当前记数法（AUTO/…）。
 */

/** 角度单位 */
enum class AngleMode(val label: String) {
    DEGREE("DEG"),
    RADIAN("RAD"),
    GRADIAN("GRAD"),
}

/** 记数法 */
enum class NotationMode(val label: String) {
    AUTO("AUTO"),
    FIXED("定点"),
    SCIENTIFIC("科学"),
    ENGINEERING("工程"),
}

data class CalculatorSettings(
    val angleMode: AngleMode = AngleMode.DEGREE,
    val notation: NotationMode = NotationMode.AUTO,
    val significantDigits: Int = 12,
    val precision: Int = 34,
)

enum class FunctionSection(val label: String, val order: Int) {
    TRIG("三角", 0),
    HYPERBOLIC("双曲", 1),
    EXP_LOG("指数与对数", 2),
    ROUNDING("取整", 3),
    COMBINATORICS("组合", 4),
    BITWISE("位运算", 5),
    NUMBER_THEORY("数论", 6),
    STATISTICS("统计", 7),
}

enum class ConstantSection(val label: String, val order: Int) {
    MATH("数学常量", 0),
    PHYSICS("物理常量", 1),
}

/** 参数形态：1 元 / 2 元 / 变参 / 末尾带默认值 */
enum class ArityKind { UNARY, BINARY, VARARG, OPTIONAL }

data class CalculatorFunction(
    val name: String,
    val usage: String,
    val description: String,
    val section: FunctionSection,
    val arity: Int,
    val arityKind: ArityKind,
)

data class CalculatorConstant(
    val symbol: String,
    val alias: String,
    val description: String,
    val unit: String,
    val section: ConstantSection,
) {
    /** 面板里显示为 "π  pi"；别名与符号相同时只显示符号 */
    val displayName: String get() = if (alias == symbol) symbol else "$symbol  $alias"
}
