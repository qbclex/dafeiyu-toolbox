package com.dafeiyu.toolsapp.feature.tools.time

import org.json.JSONException
import org.json.JSONObject

/** 十二星座 —— `ild` 的 `ZodiacSign(name, symbol, apiKey)`。 */
data class ZodiacSign(val key: String, val name: String, val symbol: String)

data class HoroscopeData(
    val date: String,
    val summary: String,
    val overall: String,
    val love: String,
    val work: String,
    val money: String,
    val health: String,
    val luckyColor: String,
    val luckyNumber: String,
    val luckySign: String,
    val healthIndex: String,
)

object HoroscopeKit {
    const val PREFS = "horoscope_prefs"
    const val KEY_SELECTED_SIGN = "selected_sign"
    const val DEFAULT_SIGN = "射手座"
    const val ENDPOINT = "https://api.pearapi.ai/api/xzys?xz="
    const val ERROR_NO_DATA = "暂无数据"
    const val ERROR_CONNECT = "服务器连接失败"
    const val TITLE_SUFFIX = " · 今日运势"

    val signs: List<ZodiacSign> = listOf(
        ZodiacSign("白羊", "白羊座", "♈"),
        ZodiacSign("金牛", "金牛座", "♉"),
        ZodiacSign("双子", "双子座", "♊"),
        ZodiacSign("巨蟹", "巨蟹座", "♋"),
        ZodiacSign("狮子", "狮子座", "♌"),
        ZodiacSign("处女", "处女座", "♍"),
        ZodiacSign("天秤", "天秤座", "♎"),
        ZodiacSign("天蝎", "天蝎座", "♏"),
        ZodiacSign("射手", "射手座", "♐"),
        ZodiacSign("摩羯", "摩羯座", "♑"),
        ZodiacSign("水瓶", "水瓶座", "♒"),
        ZodiacSign("双鱼", "双鱼座", "♓"),
    )

    fun signByName(name: String): ZodiacSign =
        signs.firstOrNull { it.name == name } ?: signs.first { it.name == DEFAULT_SIGN }

    fun urlFor(sign: ZodiacSign): String = ENDPOINT + sign.name

    /**
     * 11 个 `optString` 全部取 `""` 兜底；外层的连接异常统一为"服务器连接失败"。
     */
    fun parse(body: String): HoroscopeData {
        val root = try {
            JSONObject(body)
        } catch (e: JSONException) {
            throw IllegalStateException(ERROR_CONNECT)
        }
        val data = root.optJSONObject("data")
            ?: throw IllegalStateException(root.optString("msg", ERROR_NO_DATA).ifBlank { ERROR_NO_DATA })
        return HoroscopeData(
            date = data.optString("time"),
            summary = data.optString("shortcomment"),
            overall = data.optString("alltext"),
            love = data.optString("lovetext"),
            work = data.optString("worktext"),
            money = data.optString("moneytext"),
            health = data.optString("healthtxt"),
            luckyColor = data.optString("luckycolor"),
            luckyNumber = data.optString("luckynumber"),
            luckySign = data.optString("luckyconstellation"),
            healthIndex = data.optString("health"),
        )
    }

    /** 详情页：命中"今日运势"标题的星座名。 */
    fun titleOf(sign: ZodiacSign): String = sign.name + TITLE_SUFFIX
}
