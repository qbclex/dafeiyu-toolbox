package com.dafeiyu.toolsapp.feature.tools.finance

import java.util.Locale
import kotlin.math.floor
import kotlin.math.pow

/** 金融计算内核，对齐 x1.B(IDDDIZ) 的参数序与异常文案。 */
object FinanceKit {
    const val MODE_LOAN = 0
    const val MODE_COMPOUND = 1
    const val MODE_DCA = 2
    const val MODE_ANNUALIZED = 3

    val tabs = listOf("贷款", "复利", "定投", "年化")

    val hints = listOf(
        "贷款金额单位为万元，固定年利率；按月还款，可选等额本息或等额本金。不含手续费、保险及提前还款。预设利率仅为示例，不代表实时银行报价。",
        "按名义年利率和结息频率复利计算，利息继续计息。按日采用一年 365 天，不含税费。",
        "假设每期末投入、固定有效年化收益率，按频率折算周期收益。预期收益并非保证收益，不含税费。",
        "收益金额可为负数。简单年化按收益比例折算，复合年化假设收益持续复投；一年按 365 天，仅供估算，不构成投资建议。",
    )

    data class Frequency(val label: String, val perYear: Int)

    val frequencies = listOf(
        Frequency("年", 1),
        Frequency("半年", 2),
        Frequency("季", 4),
        Frequency("月", 12),
        Frequency("日", 365),
    )

    const val ERR_PRINCIPAL = "本金须大于 0 且不超过一万亿元"
    const val ERR_PERIOD = "期限须大于 0"
    const val ERR_DAYS = "持有天数须为 1 至 365000 的整数"
    const val ERR_LOSS = "亏损不能超过本金"
    const val ERR_YEARS = "年限须为 1 至 100 的整数"
    const val ERR_RATE = "年利率须为 0 至 100%"
    const val ERR_RANGE = "结果超出计算范围，请调整参数"

    /**
     * @param mode 0=贷款 1=复利 2=定投 3=年化
     * @param principal 本金（贷款时为元；定投时为每期投入）
     * @param rate 年利率百分数；年化模式为收益金额
     * @param duration 贷款/复利/定投为年限；年化为持有天数
     * @param frequency 每年结息/投入次数
     * @param equalPrincipal 贷款：true=等额本金，false=等额本息
     */
    fun compute(
        mode: Int,
        principal: Double,
        rate: Double,
        duration: Double,
        frequency: Int,
        equalPrincipal: Boolean,
    ): List<Pair<String, Double>> {
        require(principal > 0 && principal <= 1e12) { ERR_PRINCIPAL }
        require(duration > 0) { ERR_PERIOD }

        val results: List<Pair<String, Double>> = if (mode == MODE_ANNUALIZED) {
            require(duration <= 365000 && floor(duration) == duration) { ERR_DAYS }
            require(rate >= -principal) { ERR_LOSS }
            val ratio = rate / principal
            val holding = ratio * 100
            val simple = ratio * 365 / duration * 100
            val compound = Math.expm1(Math.log1p(ratio) * 365 / duration) * 100
            listOf(
                "持有收益率（%）" to holding,
                "简单年化（%）" to simple,
                "复合年化（%）" to compound,
                "期末金额（元）" to (principal + rate),
            )
        } else {
            require(duration <= 100 && floor(duration) == duration) { ERR_YEARS }
            require(rate >= 0 && rate <= 100) { ERR_RATE }
            val r = rate / 100
            when (mode) {
                MODE_LOAN -> loan(principal, r, duration.toInt(), equalPrincipal)
                MODE_COMPOUND -> compound(principal, r, duration.toInt(), frequency)
                else -> dca(principal, r, duration.toInt(), frequency)
            }
        }

        results.forEach { (_, value) ->
            require(value.isFinite()) { ERR_RANGE }
        }
        return results
    }

    private fun loan(p: Double, annualRate: Double, years: Int, equalPrincipal: Boolean): List<Pair<String, Double>> {
        val months = years * 12
        val monthly = annualRate / 12
        return if (equalPrincipal) {
            val monthlyPrincipal = p / months
            val first = monthlyPrincipal + p * monthly
            val last = (1.0 + monthly) * monthlyPrincipal
            val decrease = monthlyPrincipal * monthly
            val totalInterest = p * monthly * (months + 1) / 2
            listOf(
                "首月还款（元）" to first,
                "末月还款（元）" to last,
                "每月递减（元）" to decrease,
                "总利息（元）" to totalInterest,
                "还款总额（元）" to (p + totalInterest),
            )
        } else {
            val monthlyPay = if (monthly == 0.0) {
                p / months
            } else {
                p * monthly / (1 - (1 + monthly).pow(-months))
            }
            val total = monthlyPay * months
            listOf(
                "月供（元）" to monthlyPay,
                "总利息（元）" to (total - p),
                "还款总额（元）" to total,
            )
        }
    }

    private fun compound(p: Double, annualRate: Double, years: Int, frequency: Int): List<Pair<String, Double>> {
        val n = years * frequency
        val final = p * (1 + annualRate / frequency).pow(n)
        return listOf(
            "投入本金（元）" to p,
            "利息（元）" to (final - p),
            "到期本息（元）" to final,
        )
    }

    private fun dca(p: Double, annualRate: Double, years: Int, frequency: Int): List<Pair<String, Double>> {
        val n = years * frequency
        val perPeriod = Math.expm1(Math.log1p(annualRate) / frequency)
        val final = if (perPeriod == 0.0) {
            n * p
        } else {
            p * Math.expm1(Math.log1p(perPeriod) * n) / perPeriod
        }
        return listOf(
            "投入期数" to n.toDouble(),
            "累计本金（元）" to (p * n),
            "预期收益（元）" to (final - p * n),
            "期末总额（元）" to final,
        )
    }

    fun format(value: Double): String =
        if (value.isNaN()) "NaN" else String.format(Locale.US, "%.2f", value)
}
