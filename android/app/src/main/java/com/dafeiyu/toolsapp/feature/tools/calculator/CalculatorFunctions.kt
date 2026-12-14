package com.dafeiyu.toolsapp.feature.tools.calculator

/**
 * 顺序、名称、usage、说明、分区均来自 dex；arity 由构造重载判定
 * （u -> Function1、t -> Function2、v -> 带默认值）。
 */
object CalculatorFunctionTable {

    val all: List<CalculatorFunction> = listOf(
        CalculatorFunction("sin", "sin(x)", "正弦", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("cos", "cos(x)", "余弦", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("tan", "tan(x)", "正切", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("csc", "csc(x)", "余割，1/sin x", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("sec", "sec(x)", "正割，1/cos x", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("cot", "cot(x)", "余切，1/tan x", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("asin", "asin(x)", "反正弦", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("acos", "acos(x)", "反余弦", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("atan", "atan(x)", "反正切", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("deg", "deg(x)", "弧度换成角度", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("rad", "rad(x)", "角度换成弧度", FunctionSection.TRIG, 1, ArityKind.UNARY),
        CalculatorFunction("sinh", "sinh(x)", "双曲正弦", FunctionSection.HYPERBOLIC, 1, ArityKind.UNARY),
        CalculatorFunction("cosh", "cosh(x)", "双曲余弦", FunctionSection.HYPERBOLIC, 1, ArityKind.UNARY),
        CalculatorFunction("tanh", "tanh(x)", "双曲正切", FunctionSection.HYPERBOLIC, 1, ArityKind.UNARY),
        CalculatorFunction("coth", "coth(x)", "双曲余切", FunctionSection.HYPERBOLIC, 1, ArityKind.UNARY),
        CalculatorFunction("asinh", "asinh(x)", "反双曲正弦", FunctionSection.HYPERBOLIC, 1, ArityKind.UNARY),
        CalculatorFunction("acosh", "acosh(x)", "反双曲余弦，要求 x ≥ 1", FunctionSection.HYPERBOLIC, 1, ArityKind.UNARY),
        CalculatorFunction("atanh", "atanh(x)", "反双曲正切，要求 |x| < 1", FunctionSection.HYPERBOLIC, 1, ArityKind.UNARY),
        CalculatorFunction("exp", "exp(x)", "eˣ", FunctionSection.EXP_LOG, 1, ArityKind.UNARY),
        CalculatorFunction("ln", "ln(x)", "自然对数", FunctionSection.EXP_LOG, 1, ArityKind.UNARY),
        CalculatorFunction("log", "log(x)", "常用对数，以 10 为底", FunctionSection.EXP_LOG, 1, ArityKind.UNARY),
        CalculatorFunction("log2", "log2(x)", "以 2 为底的对数", FunctionSection.EXP_LOG, 1, ArityKind.UNARY),
        CalculatorFunction("sqrt", "sqrt(x)", "平方根", FunctionSection.EXP_LOG, 1, ArityKind.UNARY),
        CalculatorFunction("cbrt", "cbrt(x)", "立方根，收负数", FunctionSection.EXP_LOG, 1, ArityKind.UNARY),
        CalculatorFunction("abs", "abs(x)", "绝对值", FunctionSection.ROUNDING, 1, ArityKind.UNARY),
        CalculatorFunction("sign", "sign(x)", "符号，取 -1、0 或 1", FunctionSection.ROUNDING, 1, ArityKind.UNARY),
        CalculatorFunction("floor", "floor(x)", "向下取整", FunctionSection.ROUNDING, 1, ArityKind.UNARY),
        CalculatorFunction("ceil", "ceil(x)", "向上取整", FunctionSection.ROUNDING, 1, ArityKind.UNARY),
        CalculatorFunction("trunc", "trunc(x)", "朝零截断", FunctionSection.ROUNDING, 1, ArityKind.UNARY),
        CalculatorFunction("frac", "frac(x)", "小数部分", FunctionSection.ROUNDING, 1, ArityKind.UNARY),
        CalculatorFunction("fact", "fact(n)", "阶乘，也可以写 n!", FunctionSection.COMBINATORICS, 1, ArityKind.UNARY),
        CalculatorFunction("gamma", "gamma(x)", "Γ 函数，Γ(n+1) = n!", FunctionSection.COMBINATORICS, 1, ArityKind.UNARY),
        CalculatorFunction("bnot", "bnot(a)", "按位取反", FunctionSection.BITWISE, 1, ArityKind.UNARY),
        CalculatorFunction("atan2", "atan2(y, x)", "按象限取的反正切", FunctionSection.TRIG, 2, ArityKind.BINARY),
        CalculatorFunction("logb", "logb(x, b)", "以 b 为底的对数", FunctionSection.EXP_LOG, 2, ArityKind.BINARY),
        CalculatorFunction("root", "root(x, n)", "n 次根", FunctionSection.EXP_LOG, 2, ArityKind.BINARY),
        CalculatorFunction("pow", "pow(x, y)", "xʸ", FunctionSection.EXP_LOG, 2, ArityKind.BINARY),
        CalculatorFunction("hypot", "hypot(x, y)", "直角三角形的斜边", FunctionSection.EXP_LOG, 2, ArityKind.BINARY),
        CalculatorFunction("ncr", "ncr(n, r)", "组合数 C(n, r)", FunctionSection.COMBINATORICS, 2, ArityKind.BINARY),
        CalculatorFunction("npr", "npr(n, r)", "排列数 P(n, r)", FunctionSection.COMBINATORICS, 2, ArityKind.BINARY),
        CalculatorFunction("mod", "mod(a, b)", "取模，结果与 b 同号", FunctionSection.NUMBER_THEORY, 2, ArityKind.BINARY),
        CalculatorFunction("band", "band(a, b)", "按位与", FunctionSection.BITWISE, 2, ArityKind.BINARY),
        CalculatorFunction("bor", "bor(a, b)", "按位或", FunctionSection.BITWISE, 2, ArityKind.BINARY),
        CalculatorFunction("bxor", "bxor(a, b)", "按位异或", FunctionSection.BITWISE, 2, ArityKind.BINARY),
        CalculatorFunction("shl", "shl(a, n)", "左移 n 位", FunctionSection.BITWISE, 2, ArityKind.BINARY),
        CalculatorFunction("shr", "shr(a, n)", "右移 n 位", FunctionSection.BITWISE, 2, ArityKind.BINARY),
        CalculatorFunction("gcd", "gcd(a, b, …)", "最大公约数", FunctionSection.NUMBER_THEORY, 2, ArityKind.OPTIONAL),
        CalculatorFunction("lcm", "lcm(a, b, …)", "最小公倍数", FunctionSection.NUMBER_THEORY, 2, ArityKind.OPTIONAL),
        CalculatorFunction("min", "min(a, b, …)", "最小值", FunctionSection.STATISTICS, 1, ArityKind.OPTIONAL),
        CalculatorFunction("max", "max(a, b, …)", "最大值", FunctionSection.STATISTICS, 1, ArityKind.OPTIONAL),
        CalculatorFunction("sum", "sum(a, b, …)", "求和", FunctionSection.STATISTICS, 1, ArityKind.OPTIONAL),
        CalculatorFunction("mean", "mean(a, b, …)", "算术平均", FunctionSection.STATISTICS, 1, ArityKind.OPTIONAL),
        CalculatorFunction("median", "median(a, b, …)", "中位数", FunctionSection.STATISTICS, 1, ArityKind.OPTIONAL),
        CalculatorFunction("var", "var(a, b, …)", "样本方差", FunctionSection.STATISTICS, 2, ArityKind.OPTIONAL),
        CalculatorFunction("stdev", "stdev(a, b, …)", "样本标准差", FunctionSection.STATISTICS, 2, ArityKind.OPTIONAL),
    )

    val byName: Map<String, CalculatorFunction> = all.associateBy { it.name }

    /** 面板按分区展示，分区内保持 dex 原顺序 */
    val bySection: Map<FunctionSection, List<CalculatorFunction>> =
        FunctionSection.entries.associateWith { sec -> all.filter { it.section == sec } }
}
