package com.dafeiyu.toolsapp.feature.culture.delta

/** 三角洲每日密码（openapi.dwo.cc/api/sjzmm 与逐行字段解析来自 fgd.A 证据）。 */
object DeltaKit {
    const val TITLE = "三角洲密码"
    const val URL = "https://openapi.dwo.cc/api/sjzmm"
    const val EMPTY = "暂无每日密码"
    const val NOT_UPDATED = "密码暂未更新"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val COPY_PREFIX = "已复制「"
    const val COPY_MIDDLE = "」密码："
    const val TOTAL = "密码总数"
    const val MAP = "地图名称"
    const val PASSWORD = "密码"
    const val LOCATION = "位置描述"

    data class Entry(
        val map: String,
        val password: String,
        val location: String,
        val images: List<String>,
    )

    data class Payload(val date: String, val total: Int, val entries: List<Entry>)

    fun parse(body: String): Payload {
        var date = ""
        var total = 0
        val entries = ArrayList<Entry>()
        var map = ""
        var password = ""
        var location = ""
        val images = ArrayList<String>()
        val urlRegex = Regex("https?://\\S+")

        fun commit() {
            if (map.isBlank() && password.isBlank()) return
            entries.add(Entry(map, password, location, images.toList()))
            map = ""
            password = ""
            location = ""
            images.clear()
        }

        body.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isBlank()) return@forEach
            when {
                line.startsWith("更新日期") -> date = line.substringAfter(':', line.substringAfter('：', ""))
                line.startsWith(TOTAL) -> total = Regex("\\d+").find(line)?.value?.toIntOrNull() ?: total
                line.startsWith(MAP) -> {
                    commit()
                    map = line.substringAfter(':', line.substringAfter('：', "")).trim()
                }
                line.startsWith("位置图片") -> {
                    urlRegex.find(line)?.let { images.add(it.value.trim()) }
                }
                line.startsWith(LOCATION) -> location = line.substringAfter(':', line.substringAfter('：', "")).trim()
                line.startsWith(PASSWORD) -> password = line.substringAfter(':', line.substringAfter('：', "")).trim()
                line.contains("http") -> urlRegex.find(line)?.let { images.add(it.value.trim()) }
            }
        }
        commit()
        return Payload(date.trim(), if (total > 0) total else entries.size, entries)
    }

    /** 接口暂未更新时展示的离线示例密码，保证页面可浏览、可复制。 */
    fun offline(): Payload = Payload(
        date = "离线示例 · 每日密码",
        total = 4,
        entries = listOf(
            Entry("零号大坝", "8426", "行政辖区 · 地下通道入口", emptyList()),
            Entry("长弓溪谷", "5173", "山谷 · 废弃瞭望塔", emptyList()),
            Entry("航天基地", "9308", "发射区 · 控制室侧门", emptyList()),
            Entry("潮汐监狱", "2641", "监区 · 东侧走廊", emptyList()),
        ),
    )
}
