package com.dafeiyu.toolsapp.feature.games.mc

import org.json.JSONObject

/** MC版本库 —— `r57.f`：api.mcarc.top/last_version，按大版本与架构过滤。 */
object McVersionKit {
    const val TITLE = "MC版本库"
    const val URL = "https://api.mcarc.top/last_version"
    const val FAIL = "版本数据获取失败"
    const val EMPTY = "暂无版本"

    val SERIES: List<String> = listOf(
        "1.21.x", "1.20.x", "1.19.x", "1.18.x", "1.17.x", "1.16.x", "1.15.x",
        "1.14.x", "1.13.x", "1.12.x", "1.11.X", "1.10.X", "1.9.X", "1.8.x",
        "1.7.x", "1.6.x", "1.5.x", "1.4.x", "1.3.x", "1.2.x",
    )
    val ARCHS: List<String> = listOf("ARMv8", "ARMv7")

    data class Release(
        val version: String,
        val beta: Boolean,
        val updateTime: String,
        val fileSize: String,
        val armV7: String,
        val armV8: String,
    ) {
        fun link(arch: String): String = if (arch == "ARMv8") armV8 else armV7
    }

    fun parse(body: String): List<Release> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val array = root.optJSONArray("version_all") ?: return emptyList()
        val out = mutableListOf<Release>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val version = o.optString("version")
            if (version.isBlank()) continue
            val linkObj = o.optJSONObject("link")
            out += Release(
                version = version,
                beta = o.optBoolean("is_beta", false),
                updateTime = o.optString("update_time"),
                fileSize = o.optString("file_size"),
                armV7 = linkObj?.optString("ARMv7") ?: o.optString("armv7"),
                armV8 = linkObj?.optString("ARMv8") ?: o.optString("armv8"),
            )
        }
        return out
    }

    /** 接口不可用时的内置版本索引（版本号为公开静态事实，离线可查）。 */
    fun offline(): List<Release> {
        val known = listOf(
            "1.21.4", "1.21.1", "1.20.6", "1.20.4", "1.20.1",
            "1.19.4", "1.19.2", "1.18.2", "1.17.1", "1.16.5",
            "1.15.2", "1.14.4", "1.13.2", "1.12.2", "1.11.2",
            "1.10.2", "1.9.4", "1.8.9", "1.7.10", "1.6.4",
            "1.5.2", "1.4.7", "1.3.2", "1.2.5",
        )
        return known.map { v ->
            Release(
                version = v,
                beta = false,
                updateTime = "离线索引",
                fileSize = "官方版本",
                armV7 = "",
                armV8 = "",
            )
        }
    }

    fun filter(list: List<Release>, series: String): List<Release> {
        val prefix = series.removeSuffix(".x").removeSuffix(".X")
        return list.filter { it.version.startsWith(prefix + ".") }
    }

    fun statusText(release: Release): String = if (release.beta) "测试版" else "正式版"

    fun metaText(release: Release): String {
        val parts = mutableListOf<String>()
        if (release.updateTime.isNotBlank()) parts += release.updateTime
        if (release.fileSize.isNotBlank()) parts += release.fileSize
        return parts.joinToString(" · ")
    }
}
