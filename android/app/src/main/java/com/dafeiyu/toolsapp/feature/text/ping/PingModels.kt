package com.dafeiyu.toolsapp.feature.text.ping

import java.net.URI

/** 网站测速 —— `ncd`：主机解析与 RTT 统计。 */
object PingEngine {

    const val HINT = "远程 Ping 延迟，仅供参考"
    const val TIMEOUT = "远程服务未返回有效延迟，可能超时或目标禁止 Ping"

    fun normalize(raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return ""
        return if (text.startsWith("http://", true) || text.startsWith("https://", true)) text
        else "https://$text"
    }

    fun hostOf(raw: String): String? {
        val url = normalize(raw)
        if (url.isEmpty()) return null
        return runCatching {
            URI(url).host?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: runCatching {
            URI("https://$url").host?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    data class Stats(val min: Long, val max: Long, val avg: Long)

    fun stats(samples: List<Long>): Stats? {
        if (samples.isEmpty()) return null
        return Stats(min = samples.min(), max = samples.max(), avg = samples.sum() / samples.size)
    }
}
