package com.dafeiyu.toolsapp.feature.life.antutu

import org.json.JSONArray
import org.json.JSONObject

data class AntutuCategory(val key: String, val label: String, val apiType: Int?)

data class AntutuEntry(
    val rank: Int,
    val model: String,
    val spec: String,
    val cpu: Int,
    val gpu: Int,
    val mem: Int,
    val ux: Int,
    val total: Int,
)

object AntutuKit {
    const val TITLE = "安兔兔排行"
    const val API_BASE = "https://api.zxki.cn/api/ranking?type="
    const val OFFICIAL_BASE = "https://www.antutu.com"
    const val OFFICIAL_PATH_ANDROID = "/ranking?type=1&level=1"
    const val OFFICIAL_PATH_PAD = "/ranking?type=1&level=2"
    const val OFFICIAL_PAGE = "https://www.antutu.com/ranking"
    const val ERR_OFFICIAL = "官网排行连接失败"
    const val ERR_STRUCT = "官网排行结构变更或暂无数据"
    const val ERR_UNKNOWN = "未知排行分类"
    const val NOTE =
        "本功能数据来源于安兔兔排行，优先读取第三方接口，不可用时读取安兔兔官网。" +
            "数据及测试内容权益归原作者所有，不同平台与测试版本不宜直接比较，请以官网说明为准。"
    const val RANK = "排名："
    const val SPEC = "配置："
    const val TOTAL = "总分："
    const val NONE = "未提供"
    const val CLOSE = "关闭"

    val CATEGORIES = listOf(
        AntutuCategory("android", "Android 手机", 1),
        AntutuCategory("androidpad", "安卓平板", 2),
        AntutuCategory("iphone", "苹果设备", 3),
        AntutuCategory("car", "车机", 4),
    )

    fun categoryOf(key: String): AntutuCategory? = CATEGORIES.firstOrNull { it.key == key }

    fun apiUrl(key: String): String? {
        val cat = categoryOf(key) ?: return null
        return API_BASE + cat.key
    }

    fun officialUrl(key: String): String? = when (key) {
        "android" -> OFFICIAL_BASE + OFFICIAL_PATH_ANDROID
        "androidpad" -> OFFICIAL_BASE + OFFICIAL_PATH_PAD
        else -> null
    }

    fun parse(json: String): Result<List<AntutuEntry>> = runCatching {
        val root = JSONObject(json)
        val array = findArray(root) ?: return@runCatching emptyList()
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            AntutuEntry(
                rank = obj.optInt("rank", i + 1),
                model = obj.optString("model", ""),
                spec = obj.optString("spec", ""),
                cpu = obj.optInt("cpu", 0),
                gpu = obj.optInt("gpu", 0),
                mem = obj.optInt("mem", 0),
                ux = obj.optInt("ux", 0),
                total = obj.optInt("total", obj.optInt("total_score", 0)),
            )
        }
    }

    private fun findArray(obj: JSONObject): JSONArray? {
        val direct = obj.optJSONArray("data")
        if (direct != null && direct.length() > 0 && direct.optJSONObject(0) != null) return direct
        val nested = obj.optJSONObject("data")
        if (nested != null) {
            findArray(nested)?.let { return it }
            val list = nested.optJSONArray("data") ?: nested.optJSONArray("list") ?: nested.optJSONArray("rank")
            if (list != null) return list
        }
        return obj.optJSONArray("list")
    }

    fun summary(entry: AntutuEntry): String =
        "CPU ${entry.cpu} · GPU ${entry.gpu} · MEM ${entry.mem} · UX ${entry.ux}"

    /** 榜单接口不可用时展示的离线示例数据，保证分类切换与搜索都有内容。 */
    private val OFFLINE_MODELS = listOf(
        "旗舰机型 A（离线示例）", "旗舰机型 B（离线示例）", "影像旗舰 C（离线示例）",
        "轻薄机型 D（离线示例）", "游戏机型 E（离线示例）", "平板设备 F（离线示例）",
        "折叠屏 G（离线示例）", "中端机型 H（离线示例）",
    )

    fun offline(tab: Int): List<AntutuEntry> =
        OFFLINE_MODELS.mapIndexed { i, model ->
            val total = 3_120_000 - i * 145_000 - tab * 38_000
            AntutuEntry(
                rank = i + 1,
                model = model,
                spec = "12GB+256GB · 离线示例",
                cpu = total * 30 / 100,
                gpu = total * 32 / 100,
                mem = total * 18 / 100,
                ux = total * 20 / 100,
                total = total,
            )
        }
}
