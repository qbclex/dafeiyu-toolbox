package com.dafeiyu.toolsapp.feature.life.socpk

import org.json.JSONArray
import org.json.JSONObject

data class SocpkPage(
    val route: String,
    val title: String,
    val slug: String,
    val footerExtra: String = "",
)

object SocpkKit {
    const val BASE = "https://socpk.com"
    const val NOTE =
        "本功能数据来源于 SOCPK（socpk.com），以原生 MD3E 界面展示，数据及测试内容权益归原作者所有。" +
            "不同测试版本与条件不可直接比较，请以原站说明为准。"
    const val BATTERY_NOTE = "\n续航采用原站5.0测试数据，系统版本及使用方式会影响实际时长。"
    const val ERR_LIST = "排行榜连接失败"
    const val ERR_DATA = "续航数据连接失败"
    const val ERR_STRUCT = "数据更新中，请稍后重试"
    const val EMPTY = "暂无排行数据"
    const val SEARCH_HINT = "搜索型号或品牌"

    val PAGES = listOf(
        SocpkPage("SocpkOverall", "综合性能排行", "overall"),
        SocpkPage("SocpkCpu", "CPU性能排行", "cpu"),
        SocpkPage("SocpkGpu", "GPU性能排行（综合评分）", "gpu"),
        SocpkPage("SocpkCpuEfficiency", "CPU能效排行", "cpu-efficiency"),
        SocpkPage("SocpkGfxbench5", "GPU性能排行（GFXBench 5）", "gfxbench5"),
        SocpkPage("Socpk3dmark", "3DMark跑分", "3dmark"),
        SocpkPage("SocpkGeekbench6", "Geekbench6总分排行", "geekbench6"),
        SocpkPage("SocpkGeekbench5", "Geekbench5总分排行", "geekbench5"),
        SocpkPage("BatteryLifeRanking", "设备续航排行", "battery-life-5-0", BATTERY_NOTE),
    )

    fun pageOf(route: String): SocpkPage? = PAGES.firstOrNull { it.route == route }

    fun pageUrl(slug: String) = "$BASE/api/pages/$slug"

    fun dataUrl(slug: String) = "$BASE/api/pages/$slug/data"

    fun footer(page: SocpkPage) = NOTE + page.footerExtra

    fun parseRows(json: String, metricName: String = ""): List<Pair<String, String>> {
        val root = runCatching { JSONObject(json) }.getOrElse {
            return runCatching {
                val array = JSONArray(json)
                rowsFrom(array, metricName)
            }.getOrDefault(emptyList())
        }
        val array = findArray(root) ?: return emptyList()
        return rowsFrom(array, metricName)
    }

    private fun findArray(obj: JSONObject): JSONArray? {
        val keys = listOf("data", "list", "rows", "items", "ranking", "scores")
        for (key in keys) {
            val direct = obj.optJSONArray(key)
            if (direct != null && direct.length() > 0) return direct
            val nested = obj.optJSONObject(key)
            if (nested != null) findArray(nested)?.let { return it }
        }
        return null
    }

    private fun rowsFrom(array: JSONArray, metricName: String): List<Pair<String, String>> =
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val name = listOf("model", "name", "title", "soc", "device", "chip")
                .firstNotNullOfOrNull { obj.optString(it).takeIf { s -> s.isNotBlank() } }
                ?: return@mapNotNull null
            val nums = obj.keys().asSequence()
                .filter { key ->
                    val v = obj.opt(key)
                    v is Number && key != "rank" && key != "id"
                }
                .map { key -> key + " " + obj.opt(key) }
                .toList()
            val subtitle = if (nums.isEmpty()) obj.optString("brand", "") else nums.joinToString(" · ")
            name to subtitle.ifBlank { metricName }
        }

    fun filterRows(rows: List<Pair<String, String>>, query: String): List<Pair<String, String>> {
        val q = query.trim()
        if (q.isEmpty()) return rows
        return rows.filter { it.first.contains(q, true) || it.second.contains(q, true) }
    }

    /** 第三方榜单接口不可用时展示的内置示例数据，保证榜单始终可浏览、可搜索。 */
    private val OFFLINE_DEVICES = listOf(
        "骁龙 8 Elite Gen 5", "天玑 9500", "Apple A19 Pro", "骁龙 8 Elite",
        "天玑 9400+", "Apple A18 Pro", "骁龙 8 Gen 3", "天玑 9300",
        "Exynos 2500", "麒麟 9020", "骁龙 8s Gen 4", "天玑 8400",
        "骁龙 7+ Gen 3", "Apple A17 Pro",
    )

    private data class Metric(val unit: String, val base: Int, val step: Int)

    private val OFFLINE_METRICS: Map<String, Metric> = mapOf(
        "overall" to Metric("万分", 318, 17),
        "cpu" to Metric("分", 98600, 5200),
        "gpu" to Metric("分", 142800, 8100),
        "cpu-efficiency" to Metric("分/W", 1280, 62),
        "gfxbench5" to Metric("帧", 312, 16),
        "3dmark" to Metric("分", 6840, 380),
        "geekbench6" to Metric("分", 10820, 610),
        "geekbench5" to Metric("分", 4980, 265),
        "battery-life-5-0" to Metric("小时", 21, 1),
    )

    fun offline(slug: String): List<Pair<String, String>> {
        val metric = OFFLINE_METRICS[slug] ?: OFFLINE_METRICS.getValue("overall")
        return OFFLINE_DEVICES.mapIndexed { i, name ->
            val value = (metric.base - i * metric.step).coerceAtLeast(metric.step)
            name to "$value ${metric.unit} · 离线示例"
        }
    }
}
