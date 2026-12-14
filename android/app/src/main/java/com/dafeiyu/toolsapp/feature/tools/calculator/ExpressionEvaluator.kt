package com.dafeiyu.toolsapp.feature.tools.calculator

import ch.obermuhlner.math.big.BigDecimalMath
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * 表达式求值器。
 *
 * 语义来自装置实测对齐（work/device/baseline*.json），关键结论：
 *  - `-2^2 = -4`      -> 一元负号优先级低于 `^`
 *  - `2^3^2 = 512`    -> `^` 右结合
 *  - `200*15% = 30`   -> `%` 是后缀，作用于前一个操作数（除以 100）
 *  - `1/3` -> 0.333333333333 -> 显示 12 位有效数字（计算内部用高精度）
 *  - 除零返回 null，界面显示占位符 `—`
 *
 * 数值后端使用 ch.obermuhlner:big-math（APK 依赖清单中的真实依赖）。
 */
object ExpressionEvaluator {

    /** 内部计算精度：取自设置面板「运算精度」，实测为 34（= DECIMAL128） */
    fun contextOf(settings: CalculatorSettings): MathContext =
        MathContext(settings.precision, RoundingMode.HALF_UP)

    sealed interface Result {
        data class Ok(val value: BigDecimal) : Result
        data class Err(val reason: String) : Result
    }

    fun evaluate(
        expression: String,
        settings: CalculatorSettings = CalculatorSettings(),
        ans: BigDecimal? = null,
        mem: BigDecimal? = null,
        x: BigDecimal? = null,
    ): Result {
        val src = expression.trim()
        if (src.isEmpty()) return Result.Err("空表达式")
        return try {
            val parser = Parser(src, settings, contextOf(settings), ans, mem, x)
            val v = parser.parseExpression()
            parser.skipSpaces()
            if (!parser.atEnd()) return Result.Err("多余的字符: ${parser.rest()}")
            // 非有限值 / 超范围由 big-math 抛异常，这里统一收敛
            if (v.abs() > MAX_VALUE) return Result.Err("数值溢出")
            Result.Ok(v)
        } catch (e: ArithmeticException) {
            Result.Err(e.message ?: "运算错误")
        } catch (e: IllegalArgumentException) {
            Result.Err(e.message ?: "非法参数")
        } catch (e: Exception) {
            Result.Err("无法解析")
        }
    }

    private val MAX_VALUE: BigDecimal = BigDecimal("1E100000")

    // ---------------------------------------------------------------- 解析

    private class Parser(
        private val s: String,
        private val settings: CalculatorSettings,
        private val mc: MathContext,
        private val ans: BigDecimal?,
        private val mem: BigDecimal?,
        private val x: BigDecimal? = null,
    ) {
        private var i = 0

        fun atEnd() = i >= s.length
        fun rest() = s.substring(i)
        fun skipSpaces() { while (i < s.length && s[i].isWhitespace()) i++ }
        private fun peek(): Char? { skipSpaces(); return if (i < s.length) s[i] else null }

        /** expression := term (('+'|'-') term)* */
        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+', '＋' -> { i++; left = left.add(parseTerm(), mc) }
                    '-', '−', '－' -> { i++; left = left.subtract(parseTerm(), mc) }
                    else -> return left
                }
            }
        }

        /** term := unary (('*'|'/') unary | 隐式乘法)* */
        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val c = peek() ?: return left
                when (c) {
                    '*', '×', '·' -> { i++; left = left.multiply(parseUnary(), mc) }
                    '/', '÷' -> {
                        i++
                        val d = parseUnary()
                        if (d.signum() == 0) throw ArithmeticException("除数为零")
                        left = left.divide(d, mc)
                    }
                    else -> {
                        // 隐式乘法：2π、3(1+2)、2sin(x)
                        if (startsPrimary(c)) {
                            left = left.multiply(parseUnary(), mc)
                        } else {
                            return left
                        }
                    }
                }
            }
        }

        /** 下一个字符能否开启一个 primary（用于隐式乘法判定） */
        private fun startsPrimary(c: Char): Boolean {
            if (c.isDigit() || c == '(' || c == '（') return true
            if (c == '√' || c == 'π' || c == 'τ' || c == 'φ') return true
            // 字母开头的标识符（函数名或常量名）
            return c.isLetter()
        }

        /** unary := ('-'|'+') unary | power  —— 负号优先级低于 ^：-2^2 = -4 */
        private fun parseUnary(): BigDecimal {
            return when (peek()) {
                '-', '−' -> { i++; parseUnary().negate() }
                '+' -> { i++; parseUnary() }
                else -> parsePower()
            }
        }

        /** power := postfix ('^' unary)?  —— 右结合：2^3^2 = 512 */
        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            if (peek() == '^') {
                i++
                val exp = parseUnary()
                return power(base, exp, mc)
            }
            return base
        }

        /** postfix := primary ('!' | '%')* */
        private fun parsePostfix(): BigDecimal {
            var v = parsePrimary()
            while (true) {
                when (peek()) {
                    '!' -> {
                        i++
                        v = factorial(v, mc)
                    }
                    '%' -> { i++; v = v.divide(HUNDRED, mc) }
                    else -> return v
                }
            }
        }

        private fun parsePrimary(): BigDecimal {
            skipSpaces()
            if (i >= s.length) throw IllegalArgumentException("表达式不完整")
            val c = s[i]
            if (c == '(' || c == '（') {
                i++
                val v = parseExpression()
                skipSpaces()
                if (i >= s.length || (s[i] != ')' && s[i] != '）'))
                    throw IllegalArgumentException("括号不匹配")
                i++
                return v
            }
            if (c == '√') {
                i++
                val v = parseUnary()
                if (v.signum() < 0) throw ArithmeticException("负数不能开平方")
                return BigDecimalMath.sqrt(v, mc)
            }
            if (c.isDigit() || c == '.') return parseNumber()
            if (c.isLetter() || c == 'π' || c == 'τ' || c == 'φ' || c == 'ħ') return parseIdentifierOrCall()
            throw IllegalArgumentException("无法解析: $c")
        }

        private fun parseNumber(): BigDecimal {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            // 科学计数法：1E10 / 1.5E-3
            if (i < s.length && (s[i] == 'E' || s[i] == 'e')) {
                val save = i
                i++
                if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                if (i < s.length && s[i].isDigit()) {
                    while (i < s.length && s[i].isDigit()) i++
                } else {
                    i = save           // 不是指数，回退（例如 5!e 这种非法也交给上层报错）
                }
            }
            val text = s.substring(start, i)
            return try {
                BigDecimal(text)
            } catch (e: NumberFormatException) {
                throw IllegalArgumentException("非法数字: $text")
            }
        }

        private fun parseIdentifierOrCall(): BigDecimal {
            val start = i
            while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_' ||
                        s[i] == 'π' || s[i] == 'τ' || s[i] == 'φ' || s[i] == 'ħ')
            ) i++
            val name = s.substring(start, i)
            skipSpaces()

            // ans / mem / 自变量 x（图像、求解、微积分页复用同一表达式）
            if (name == "ans") return ans ?: throw ArithmeticException("ans 为空")
            if (name == "mem") return mem ?: BigDecimal.ZERO
            if (name == "x") return x ?: throw ArithmeticException("x 未赋值")

            // 函数调用
            if (i < s.length && (s[i] == '(' || s[i] == '（')) {
                i++
                val args = mutableListOf<BigDecimal>()
                skipSpaces()
                if (i < s.length && (s[i] == ')' || s[i] == '）')) {
                    i++
                } else {
                    while (true) {
                        args += parseExpression()
                        skipSpaces()
                        if (i < s.length && (s[i] == ',' || s[i] == '，' || s[i] == '、')) { i++; continue }
                        if (i < s.length && (s[i] == ')' || s[i] == '）')) { i++; break }
                        throw IllegalArgumentException("函数参数不完整")
                    }
                }
                return Functions.invoke(name, args, settings, mc)
            }

            // 常量
            return Constants.value(name, mc)
                ?: throw IllegalArgumentException("未知标识符: $name")
        }
    }

    // ---------------------------------------------------------------- 运算

    private val HUNDRED = BigDecimal(100)

    private fun power(base: BigDecimal, exp: BigDecimal, mc: MathContext): BigDecimal {
        if (exp.scale() <= 0 && exp.abs() <= BigDecimal.valueOf(10000)) {
            return base.pow(exp.toInt(), mc)
        }
        if (base.signum() < 0 && exp.stripTrailingZeros().scale() > 0)
            throw ArithmeticException("负数不能开非整数次方")
        return BigDecimalMath.pow(base, exp, mc)
    }

    private fun factorial(v: BigDecimal, mc: MathContext): BigDecimal {
        if (v.stripTrailingZeros().scale() > 0 || v.signum() < 0)
            throw ArithmeticException("阶乘需要非负整数")
        return BigDecimalMath.factorial(v, mc)
    }

    /** 常量取值：数值来自 big-math 的高精度常量与 SI 定义值 */
    private object Constants {
        private val TABLE: Map<String, BigDecimal> = mapOf(
            "c" to BigDecimal("299792458"),
            "h" to BigDecimal("6.62607015E-34"),
            "ħ" to BigDecimal("1.054571817E-34"),
            "hbar" to BigDecimal("1.054571817E-34"),
            "qe" to BigDecimal("1.602176634E-19"),
            "k" to BigDecimal("1.380649E-23"),
            "NA" to BigDecimal("6.02214076E23"),
            "R" to BigDecimal("8.314462618"),
            "F" to BigDecimal("96485.33212"),
            "g" to BigDecimal("9.80665"),
            "atm" to BigDecimal("101325"),
        )

        fun value(name: String, mc: MathContext): BigDecimal? = when (name) {
            "π", "pi" -> BigDecimalMath.pi(mc)
            "e" -> BigDecimalMath.e(mc)
            "τ", "tau" -> BigDecimalMath.pi(mc).multiply(BigDecimal(2), mc)
            "φ", "phi" -> BigDecimal("1.6180339887498948482045868343656381")
            else -> TABLE[name]
        }
    }

    /** 55 个函数的分派（名称与 CalculatorFunctionTable 一一对应） */
    private object Functions {

        fun invoke(name: String, a: List<BigDecimal>, settings: CalculatorSettings, mc: MathContext): BigDecimal {
            fun one(): BigDecimal = a.singleOrNull()
                ?: throw IllegalArgumentException("$name 需要 1 个参数")

            fun two(): Pair<BigDecimal, BigDecimal> = if (a.size == 2) a[0] to a[1]
            else throw IllegalArgumentException("$name 需要 2 个参数")

            fun toRad(x: BigDecimal): BigDecimal = when (settings.angleMode) {
                AngleMode.DEGREE -> BigDecimalMath.toRadians(x, mc)
                AngleMode.RADIAN -> x
                AngleMode.GRADIAN -> x.multiply(BigDecimalMath.pi(mc), mc).divide(BigDecimal(200), mc)
            }
            fun fromRad(x: BigDecimal): BigDecimal = when (settings.angleMode) {
                AngleMode.DEGREE -> BigDecimalMath.toDegrees(x, mc)
                AngleMode.RADIAN -> x
                AngleMode.GRADIAN -> x.multiply(BigDecimal(200), mc).divide(BigDecimalMath.pi(mc), mc)
            }

            return when (name) {
                "sin" -> BigDecimalMath.sin(toRad(one()), mc)
                "cos" -> BigDecimalMath.cos(toRad(one()), mc)
                "tan" -> BigDecimalMath.tan(toRad(one()), mc)
                "csc" -> BigDecimal(1).divide(BigDecimalMath.sin(toRad(one()), mc), mc)
                "sec" -> BigDecimal(1).divide(BigDecimalMath.cos(toRad(one()), mc), mc)
                "cot" -> BigDecimalMath.cot(toRad(one()), mc)
                "asin" -> fromRad(BigDecimalMath.asin(one(), mc))
                "acos" -> fromRad(BigDecimalMath.acos(one(), mc))
                "atan" -> fromRad(BigDecimalMath.atan(one(), mc))
                "atan2" -> { val (y, x) = two(); fromRad(BigDecimalMath.atan2(y, x, mc)) }
                "deg" -> BigDecimalMath.toDegrees(one(), mc)
                "rad" -> BigDecimalMath.toRadians(one(), mc)

                "sinh" -> BigDecimalMath.sinh(one(), mc)
                "cosh" -> BigDecimalMath.cosh(one(), mc)
                "tanh" -> BigDecimalMath.tanh(one(), mc)
                "coth" -> BigDecimalMath.coth(one(), mc)
                "asinh" -> BigDecimalMath.asinh(one(), mc)
                "acosh" -> BigDecimalMath.acosh(one(), mc)
                "atanh" -> BigDecimalMath.atanh(one(), mc)

                "exp" -> BigDecimalMath.exp(one(), mc)
                "ln" -> BigDecimalMath.log(one(), mc)
                "log" -> BigDecimalMath.log10(one(), mc)
                "log2" -> BigDecimalMath.log2(one(), mc)
                "logb" -> { val (x, b) = two(); BigDecimalMath.log(x, mc).divide(BigDecimalMath.log(b, mc), mc) }
                "sqrt" -> BigDecimalMath.sqrt(one(), mc)
                "cbrt" -> BigDecimalMath.root(one(), BigDecimal(3), mc)
                "root" -> { val (x, n) = two(); BigDecimalMath.root(x, n, mc) }
                "pow" -> { val (x, y) = two(); BigDecimalMath.pow(x, y, mc) }
                "hypot" -> {
                    val (x, y) = two()
                    BigDecimalMath.sqrt(x.multiply(x, mc).add(y.multiply(y, mc), mc), mc)
                }

                "abs" -> one().abs()
                "sign" -> BigDecimal(one().signum())
                "floor" -> one().setScale(0, RoundingMode.FLOOR)
                "ceil" -> one().setScale(0, RoundingMode.CEILING)
                "trunc" -> one().setScale(0, RoundingMode.DOWN)
                "frac" -> one().subtract(one().setScale(0, RoundingMode.DOWN), mc)

                "fact" -> BigDecimalMath.factorial(one(), mc)
                "gamma" -> BigDecimalMath.gamma(one(), mc)
                "ncr" -> {
                    val (n, r) = two()
                    BigDecimalMath.factorial(n, mc).divide(
                        BigDecimalMath.factorial(r, mc).multiply(BigDecimalMath.factorial(n - r, mc), mc), mc)
                }
                "npr" -> {
                    val (n, r) = two()
                    BigDecimalMath.factorial(n, mc).divide(BigDecimalMath.factorial(n - r, mc), mc)
                }

                "gcd" -> a.reduce { x, y -> BigDecimal(intGcd(x.toBigInteger(), y.toBigInteger())) }
                "lcm" -> a.reduce { x, y ->
                    val g = intGcd(x.toBigInteger(), y.toBigInteger())
                    x.multiply(y).abs().divide(BigDecimal(g), mc)
                }
                "mod" -> { val (x, y) = two(); x.remainder(y) }

                "min" -> a.minOrNull() ?: throw IllegalArgumentException("min 需要参数")
                "max" -> a.maxOrNull() ?: throw IllegalArgumentException("max 需要参数")
                "sum" -> a.fold(BigDecimal.ZERO) { acc, v -> acc.add(v, mc) }
                "mean" -> a.fold(BigDecimal.ZERO) { acc, v -> acc.add(v, mc) }
                    .divide(BigDecimal(a.size), mc)
                "median" -> a.sorted().let {
                    if (it.size % 2 == 1) it[it.size / 2]
                    else it[it.size / 2 - 1].add(it[it.size / 2], mc).divide(BigDecimal(2), mc)
                }
                "var" -> sampleVariance(a, mc)
                "stdev" -> BigDecimalMath.sqrt(sampleVariance(a, mc), mc)

                "band" -> BigDecimal(a.map { it.toLong() }.reduce { x, y -> x and y })
                "bor" -> BigDecimal(a.map { it.toLong() }.reduce { x, y -> x or y })
                "bxor" -> BigDecimal(a.map { it.toLong() }.reduce { x, y -> x xor y })
                "bnot" -> BigDecimal(a.single().toLong().inv())
                "shl" -> { val (x, n) = two(); BigDecimal(x.toLong() shl n.toInt()) }
                "shr" -> { val (x, n) = two(); BigDecimal(x.toLong() shr n.toInt()) }

                "round" -> {
                    if (a.isEmpty()) throw IllegalArgumentException("round 需要参数")
                    val digits = if (a.size > 1) a[1].toInt() else 0
                    a[0].setScale(digits, RoundingMode.HALF_UP)
                }
                "rand" -> BigDecimal.valueOf(kotlin.random.Random.nextDouble())
                "randint" -> {
                    val (lo, hi) = two()
                    val l = lo.toLong(); val h = hi.toLong()
                    BigDecimal(kotlin.random.Random.nextLong(l, h + 1))
                }

                else -> throw IllegalArgumentException("未知函数: $name")
            }
        }

        /** 欧几里得求最大公约数 —— Android 的 BigDecimal 没有 gcd() */
        private fun intGcd(a: java.math.BigInteger, b: java.math.BigInteger): java.math.BigInteger {
            var x = a.abs(); var y = b.abs()
            while (y.signum() != 0) { val t = x.mod(y); x = y; y = t }
            return x
        }

        private fun sampleVariance(a: List<BigDecimal>, mc: MathContext): BigDecimal {
            if (a.size < 2) throw IllegalArgumentException("样本方差至少需要 2 个数")
            val mean = a.fold(BigDecimal.ZERO) { acc, v -> acc.add(v, mc) }
                .divide(BigDecimal(a.size), mc)
            val sq = a.fold(BigDecimal.ZERO) { acc, v ->
                val d = v.subtract(mean, mc); acc.add(d.multiply(d, mc), mc)
            }
            return sq.divide(BigDecimal(a.size - 1), mc)
        }
    }
}
