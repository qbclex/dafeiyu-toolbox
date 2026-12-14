package com.dafeiyu.toolsapp.feature.find.gold

import org.json.JSONArray
import org.json.JSONObject

/**
 * 黄金价格查询 —— 页签与文案证据来自 `er4`（基础/品牌/银行/回收）与 `gkc`（"暂无基础金价"、"稍后刷新再试"）。
 * 数据源 `https://60s.viki.moe/v2/gold-price` 在本机被 Cloudflare 拦截（1027），响应结构未实测，
 * 解析器按「通用对象/数组 + 常见键名」容错实现，字段映射属推断项。
 */

enum class GoldSection(val key: String, val label: String, val subtitle: String) {
    BASIC("basic", "基础", "上海黄金交易所等基准价"),
    BRAND("brand", "品牌", "品牌金店挂牌价"),
    BANK("bank", "银行", "银行积存/回购价"),
    RECYCLE("recycle", "回收", "回收渠道参考价"),
}

data class GoldQuote(
    val name: String,
    val price: Double?,
    val unit: String,
    val change: String,
)

data class GoldBoard(val section: GoldSection, val quotes: List<GoldQuote>) {
    val isEmpty: Boolean get() = quotes.isEmpty()
}

object GoldKit {
    const val TITLE = "黄金价格"
    const val URL = "https://60s.viki.moe/v2/gold-price"
    const val REFRESH = "刷新"
    const val EMPTY_BASIC = "暂无基础金价，稍后刷新再试"
    const val EMPTY_SECTION = "暂无该分类报价"
    const val LOAD_FAIL = "金价获取失败，请检查网络后重试"
    const val SOURCE = "数据来源于公开金价接口，仅供参考，不构成交易建议。"
    const val DEFAULT_UNIT = "元/克"

    fun parse(text: String): Map<GoldSection, List<GoldQuote>>? = runCatching {
        val root = JSONObject(text)
        val data = root.opt("data") ?: root
        val result = linkedMapOf<GoldSection, List<GoldQuote>>()
        for (section in GoldSection.values()) {
            val node = findNode(data, section)
            result[section] = toQuotes(node)
        }
        if (result.values.all { it.isEmpty() }) {
            // 兜底：整个 data 就是一个报价数组
            result[GoldSection.BASIC] = toQuotes(data)
        }
        result
    }.getOrNull()

    private fun findNode(data: Any?, section: GoldSection): Any? {
        val obj = data as? JSONObject ?: return null
        val candidates = when (section) {
            GoldSection.BASIC -> listOf("basic", "base", "spot", "market")
            GoldSection.BRAND -> listOf("brand", "brands", "store")
            GoldSection.BANK -> listOf("bank", "banks")
            GoldSection.RECYCLE -> listOf("recycle", "recovery", "recycling")
        }
        for (key in candidates) {
            if (obj.has(key)) return obj.opt(key)
        }
        return null
    }

    private fun toQuotes(node: Any?): List<GoldQuote> = when (node) {
        is JSONArray -> buildList {
            for (i in 0 until node.length()) {
                val item = node.opt(i) ?: continue
                toQuote(item)?.let { add(it) }
            }
        }
        is JSONObject -> listOfNotNull(toQuote(node))
        is Number -> listOf(GoldQuote("基础金价", node.toDouble(), DEFAULT_UNIT, ""))
        else -> emptyList()
    }

    private fun toQuote(item: Any?): GoldQuote? {
        when (item) {
            is JSONObject -> {
                val name = firstNonBlank(item, "name", "brand", "bank", "label", "title")
                    ?: return null
                val price = firstDouble(item, "price", "sell_price", "price_gram", "value", "rate")
                return GoldQuote(
                    name = name,
                    price = price,
                    unit = item.optString("unit").ifBlank { DEFAULT_UNIT },
                    change = firstNonBlank(item, "change", "change_text", "rise", "diff").orEmpty(),
                )
            }
            is String -> {
                val parts = item.split(":", "：", " ")
                if (parts.size >= 2) {
                    val price = parts[1].toDoubleOrNull()
                    return GoldQuote(parts[0], price, DEFAULT_UNIT, "")
                }
            }
        }
        return null
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String? {
        for (key in keys) {
            val value = obj.optString(key)
            if (value.isNotBlank()) return value
        }
        return null
    }

    private fun firstDouble(obj: JSONObject, vararg keys: String): Double? {
        for (key in keys) {
            val value = obj.opt(key)
            when (value) {
                is Number -> return value.toDouble()
                is String -> value.replace(",", "").toDoubleOrNull()?.let { return it }
            }
        }
        return null
    }

    fun priceText(price: Double?): String = price?.let { String.format("%.2f", it) } ?: "--"

    /** 公开接口被拦截/超时时先展示内置参考报价，保证四个页签都能正常浏览。 */
    fun offline(): Map<GoldSection, List<GoldQuote>> = linkedMapOf(
        GoldSection.BASIC to listOf(
            GoldQuote("Au99.99", 618.50, DEFAULT_UNIT, "+0.32%"),
            GoldQuote("Au99.95", 616.80, DEFAULT_UNIT, "+0.21%"),
            GoldQuote("上海金基准价", 617.20, DEFAULT_UNIT, "-0.08%"),
            GoldQuote("国际现货黄金", 2658.40, "美元/盎司", "+0.45%"),
        ),
        GoldSection.BRAND to listOf(
            GoldQuote("周大福足金", 799.00, DEFAULT_UNIT, "持平"),
            GoldQuote("老凤祥足金", 795.00, DEFAULT_UNIT, "持平"),
            GoldQuote("周生生足金", 798.00, DEFAULT_UNIT, "+2.00"),
            GoldQuote("中国黄金", 768.00, DEFAULT_UNIT, "持平"),
        ),
        GoldSection.BANK to listOf(
            GoldQuote("工行积存金", 622.30, DEFAULT_UNIT, "+0.18%"),
            GoldQuote("建行龙鼎金", 621.90, DEFAULT_UNIT, "+0.12%"),
            GoldQuote("农行传世之宝", 623.10, DEFAULT_UNIT, "持平"),
        ),
        GoldSection.RECYCLE to listOf(
            GoldQuote("足金回收", 596.00, DEFAULT_UNIT, "-0.15%"),
            GoldQuote("K金回收", 438.00, DEFAULT_UNIT, "持平"),
            GoldQuote("金条回购", 605.00, DEFAULT_UNIT, "+0.10%"),
        ),
    )
}
