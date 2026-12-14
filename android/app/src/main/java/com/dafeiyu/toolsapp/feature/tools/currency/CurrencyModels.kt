package com.dafeiyu.toolsapp.feature.tools.currency

import java.math.BigDecimal
import java.math.RoundingMode

data class Currency(val code: String, val label: String)

object CurrencyKit {
    /** 顺序与 dp2 静态初始化一致。 */
    val currencies = listOf(
        Currency("USD", "美元"),
        Currency("CNY", "人民币"),
        Currency("EUR", "欧元"),
        Currency("JPY", "日元"),
        Currency("GBP", "英镑"),
        Currency("KRW", "韩元"),
        Currency("HKD", "港币"),
        Currency("TWD", "新台币"),
        Currency("AUD", "澳元"),
        Currency("CAD", "加元"),
        Currency("CHF", "瑞士法郎"),
        Currency("SGD", "新加坡元"),
        Currency("THB", "泰铢"),
        Currency("MYR", "林吉特"),
        Currency("INR", "印度卢比"),
        Currency("RUB", "卢布"),
        Currency("MXN", "墨西哥比索"),
        Currency("BRL", "巴西雷亚尔"),
    )

    const val ENDPOINT_PREFIX = "https://open.er-api.com/v6/latest/"
    const val UPDATED_PREFIX = "更新于 "
    const val MSG_PARSE = "解析失败，请稍后重试"
    const val MSG_API = "API 返回错误"
    const val MSG_NETWORK = "网络请求失败"
    const val MSG_UNKNOWN = "未知错误"
    const val MSG_LOAD_FAILED = "加载失败"
    const val NO_RATES = "No rates data"
    const val RATE_SCALE = 4

    fun label(code: String): String = currencies.firstOrNull { it.code == code }?.label ?: code

    /** 汇率接口不可用时使用的内置示例汇率（以人民币为基准的近似值）。 */
    private val CNY_VALUE = mapOf(
        "USD" to 7.10, "CNY" to 1.0, "EUR" to 7.75, "JPY" to 0.047,
        "GBP" to 9.05, "KRW" to 0.0052, "HKD" to 0.91, "TWD" to 0.22,
        "AUD" to 4.65, "CAD" to 5.10, "CHF" to 8.15, "SGD" to 5.30,
        "THB" to 0.21, "MYR" to 1.62, "INR" to 0.085, "RUB" to 0.078,
        "MXN" to 0.36, "BRL" to 1.25,
    )

    fun offlineRates(base: String): Map<String, Double> {
        val baseValue = CNY_VALUE[base] ?: 1.0
        return currencies.associate { it.code to ((CNY_VALUE[it.code] ?: 1.0) / baseValue) }
    }

    /** 与 cp2 的换算一致：金额 × rates[目标]，四舍五入保留 4 位。 */
    fun convert(amount: Double, targetRate: Double?): BigDecimal? {
        if (targetRate == null) return null
        return BigDecimal.valueOf(amount)
            .multiply(BigDecimal.valueOf(targetRate))
            .setScale(RATE_SCALE, RoundingMode.HALF_UP)
    }

    fun rateText(rate: Double?): String =
        if (rate == null) "" else BigDecimal.valueOf(rate).setScale(RATE_SCALE, RoundingMode.HALF_UP).toPlainString()

    /**
     * dp2.e：把 "Thu, 11 Dec 2026 08:00:00 +0000" 折成
     * "更新于 2026 Dec 11 08:00 UTC"；不足 4 段时直接拼接前缀。
     */
    fun updatedText(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val parts = raw.split(" ")
        return if (parts.size >= 4) {
            val year = parts[1]
            val month = parts[2]
            val day = parts[3]
            val time = parts[4].take(5)
            "$UPDATED_PREFIX$year $month $day $time UTC"
        } else {
            UPDATED_PREFIX + raw
        }
    }
}
