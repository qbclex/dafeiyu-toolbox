package com.dafeiyu.toolsapp.feature.news

import java.net.HttpURLConnection
import java.net.URL

/**
 * 原包对各图源附带的请求头（从 classes.dex 的 kc8 数组逐条还原）。
 * 缺了这些头，站点直接 401/403 或返回空壳，是所有图源「加载不出来」的根因。
 * Host/Connection/Origin 属于 HttpURLConnection 的受限头，不下发（实测只需其余头即可通过）。
 */
object HostHeaders {
    private const val UA_PIXEL = "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private data class Rule(val host: String, val headers: Map<String, String>)

    private val RULES = listOf(
        Rule("stokie.app", mapOf(
            "User-Agent" to UA_PIXEL,
            "Accept" to "application/json",
        )),
        Rule("lagguy.xyz", mapOf(
            "Authorization" to "Token f38b74f2e101b093b3a706dabf224f7c844762be",
            "User-Agent" to "okhttp/4.11.0",
        )),
        Rule("wallspic.com", mapOf(
            "user-agent" to "okhttp/5.0.0-alpha.7",
        )),
        Rule("api.unsplash.com", mapOf(
            "authorization" to "Client-ID ece4fa5efbe76bcec26bf982d7b7ef8b27bd80d832dbe8a40bd954448fc4320a",
            "user-agent" to "okhttp/5.0.0-alpha.10",
            "content-type" to "application/json",
            "accept-version" to "v1",
        )),
        Rule("api.pexels.com", mapOf(
            "Authorization" to "563492ad6f917000010000013717fe34c2b64f698ef4cd2c0a772e6e",
            "User-Agent" to "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0.6099.144 Mobile Safari/537.36",
        )),
        Rule("tophdwalls.com", mapOf(
            "User-Agent" to UA_PIXEL,
            "Accept" to "application/json, text/plain, */*",
            "Referer" to "https://tophdwalls.com/",
        )),
        Rule("appixo.dev", mapOf(
            "User-Agent" to UA_PIXEL,
            "Accept" to "application/json, text/plain, */*",
        )),
        Rule("m.douban.com", mapOf(
            "Referer" to "https://m.douban.com/",
            "User-Agent" to "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/100.0 Mobile Safari/537.36",
            "Accept" to "application/json",
        )),
        Rule("doubanio.com", mapOf(
            "Referer" to "https://m.douban.com/",
            "User-Agent" to "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/100.0 Mobile Safari/537.36",
        )),
        Rule("api.nguaduot.cn", mapOf(
            "Timeline-Client" to "6d8l97",
            "Timeline-Device" to "3f2a6c9d1b7e4a58c9d0e1f2a3b4c5d6",
        )),
    )

    fun forUrl(url: String): Map<String, String> {
        val host = runCatching { URL(url).host.lowercase() }.getOrNull() ?: return emptyMap()
        return RULES.firstOrNull { host == it.host || host.endsWith("." + it.host) }?.headers ?: emptyMap()
    }
}

/** 组 I 共用：轻量 GET/POST（平台 HttpURLConnection，不引入额外网络栈）。 */
object NewsNet {
    const val UA_MOBILE = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    const val UA_DESKTOP = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36 Edg/124.0.0.0"

    fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        userAgent: String = UA_MOBILE,
        readTimeoutMs: Int = 6_000,
        connectTimeoutMs: Int = 4_000,
    ): Result<String> = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept", "*/*")
            HostHeaders.forUrl(url).forEach { (k, v) -> setRequestProperty(k, v) }
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    fun postJson(url: String, body: String, headers: Map<String, String> = emptyMap()): Result<String> = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 10_000
            doOutput = true
            setRequestProperty("User-Agent", UA_MOBILE)
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            HostHeaders.forUrl(url).forEach { (k, v) -> setRequestProperty(k, v) }
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
