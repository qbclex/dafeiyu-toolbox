package com.dafeiyu.toolsapp.feature.media

import com.dafeiyu.toolsapp.feature.news.HostHeaders
import java.net.HttpURLConnection
import java.net.URL

/** 组 M 共用：二进制下载与 multipart 上传（HttpURLConnection）。 */
object MediaNet {
    fun getBytes(
        url: String,
        headers: Map<String, String> = emptyMap(),
        userAgent: String = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36",
        readTimeoutMs: Int = 10_000,
    ): Result<ByteArray> = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4_000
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
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    fun postMultipart(
        url: String,
        fieldName: String,
        fileName: String,
        mime: String,
        bytes: ByteArray,
        headers: Map<String, String> = emptyMap(),
    ): Result<String> = runCatching {
        val boundary = "----DaFeiYuBoundary" + System.nanoTime()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("User-Agent", "DaFeiYuTools/4.1.1")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            connection.outputStream.use { out ->
                val head = "--$boundary\r\nContent-Disposition: form-data; name=\"$fieldName\"; filename=\"$fileName\"\r\nContent-Type: $mime\r\n\r\n"
                out.write(head.toByteArray(Charsets.UTF_8))
                out.write(bytes)
                out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) error("HTTP $code $text")
            text
        } finally {
            connection.disconnect()
        }
    }
}
