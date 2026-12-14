package com.dafeiyu.toolsapp.feature.find.carrank

import org.json.JSONObject

/**
 * 汽车销量排行 —— 接口实证：`https://cars.app.autohome.com.cn/carext/carseriesrank/list`
 * 参数 pageindex/pagesize/pm/typeid/price/fcttypeid（来自 `ai1` 的 URL 拼接）；
 * 响应 result.list[] 字段实证：lefttitle / seriesname / seriesid / priceinfo / righttitle /
 * rightsubtitle / seriesimage / pricelinkurl / rightpricetitle / energetype；分页字段 pagecount。
 * 分类 id 来自 `ci1` 的「标签→id」表；pm 与分类的对应为推断。
 */

data class CarCategory(val label: String, val typeId: String)

data class CarSeries(
    val id: String,
    val name: String,
    val price: String,
    val rankLabel: String,
    val rightText: String,
    val subtitle: String,
    val imageUrl: String,
)

data class CarRankPage(val items: List<CarSeries>, val pageCount: Int)

object CarRankKit {
    const val TITLE = "汽车排行"
    const val TAB_SALES = "销量排行"
    const val TAB_ATTENTION = "关注度"
    const val POWER_SALES = 1
    const val POWER_ATTENTION = 2
    const val EMPTY = "暂无排行数据"
    const val LOAD_FAIL = "排行获取失败，请稍后重试"
    const val SOURCE = "数据来源于汽车之家公开排行接口，仅供参考。"
    const val UNIT_TEN_THOUSAND = "万"
    const val BASE = "https://cars.app.autohome.com.cn/carext/carseriesrank/list"
    const val UA = "Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.6422.165 Mobile Safari/537.36"

    val categories: List<CarCategory> = listOf(
        CarCategory("全部", "0"),
        CarCategory("微型车", "1"),
        CarCategory("小型车", "2"),
        CarCategory("紧凑型", "3"),
        CarCategory("中型车", "4"),
        CarCategory("中大型", "5"),
        CarCategory("大型车", "6"),
        CarCategory("轿车", "16"),
        CarCategory("小型SUV", "17"),
        CarCategory("紧凑型SUV", "18"),
        CarCategory("中型SUV", "19"),
        CarCategory("中大型SUV", "20"),
        CarCategory("MPV", "21"),
        CarCategory("微面", "11"),
        CarCategory("全部新能源", "201908"),
        CarCategory("纯电车", "202104"),
        CarCategory("插电混动", "202105"),
        CarCategory("增程式", "202106"),
    )

    val prices: List<CarCategory> = listOf(
        CarCategory("全部价格", ""),
        CarCategory("5万以下", "0-5"),
        CarCategory("5-8万", "5-8"),
        CarCategory("8-10万", "8-10"),
        CarCategory("10-15万", "10-15"),
        CarCategory("15-20万", "15-20"),
        CarCategory("20-25万", "20-25"),
        CarCategory("25-35万", "25-35"),
        CarCategory("35-50万", "35-50"),
        CarCategory("50-100万", "50-100"),
        CarCategory("100万以上", "100-5000"),
    )

    val origins: List<CarCategory> = listOf(
        CarCategory("全部", ""),
        CarCategory("合资", "1"),
        CarCategory("自主", "2"),
        CarCategory("国产", "3"),
    )

    fun url(page: Int, power: Int, typeId: String, price: String, fctTypeId: String): String {
        val sb = StringBuilder(BASE)
        sb.append("?pageindex=").append(page)
        sb.append("&pagesize=50&pm=").append(power)
        sb.append("&pluginversion=11.26.5&&typeid=").append(typeId)
        if (price.isNotBlank()) sb.append("&price=").append(price)
        if (fctTypeId.isNotBlank()) sb.append("&fcttypeid=").append(fctTypeId)
        sb.append("&subrank=0&issale=1&cityid=110100&provinceid=1100")
        return sb.toString()
    }

    fun parse(text: String): CarRankPage? = runCatching {
        val root = JSONObject(text)
        val result = root.optJSONObject("result") ?: return null
        val array = result.optJSONArray("list") ?: return null
        val items = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("seriesname")
                if (name.isBlank()) continue
                add(
                    CarSeries(
                        id = obj.optString("seriesid"),
                        name = name,
                        price = obj.optString("priceinfo"),
                        rankLabel = obj.optString("lefttitle"),
                        rightText = rightText(obj),
                        subtitle = obj.optString("rightsubtitle"),
                        imageUrl = obj.optString("seriesimage"),
                    )
                )
            }
        }
        CarRankPage(items = items, pageCount = result.optInt("pagecount", 1))
    }.getOrNull()

    private fun rightText(obj: JSONObject): String {
        val right = obj.optString("righttitle")
        val subtitle = obj.optString("rightsubtitle")
        if (right.isNotBlank()) return right
        val pv = obj.opt("PvCount")
        if (pv is Number) {
            val value = pv.toDouble()
            return if (value >= 10_000) String.format("%.1f%s", value / 10_000, UNIT_TEN_THOUSAND)
            else String.format("%.0f", value)
        }
        return subtitle
    }
}
