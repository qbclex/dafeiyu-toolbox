package com.dafeiyu.toolsapp.feature.find

import java.net.HttpURLConnection
import java.net.URL

/** 组 F 共用：轻量 GET（不引入额外网络栈，走平台 HttpURLConnection）。 */
fun findHttpGet(url: String, userAgent: String = "DaFeiYuApp/1.0"): String {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 20_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", userAgent)
        setRequestProperty("Accept", "*/*")
    }
    return try {
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
        connection.disconnect()
    }
}
