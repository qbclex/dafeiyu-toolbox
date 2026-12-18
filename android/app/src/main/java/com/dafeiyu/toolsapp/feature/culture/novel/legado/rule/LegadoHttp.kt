package com.dafeiyu.toolsapp.feature.culture.novel.legado.rule

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

/** 书源请求结果。 charset 用于 GBK 站点的正确解码。 */
data class HttpResult(val body: String, val url: String, val headers: Map<String, String>)

/** Legado 书源的网络层：支持 GET/POST、自定义头、body、charset、跳转后的最终 URL。 */
object LegadoHttp {

    private const val UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun get(url: String, headers: Map<String, String> = emptyMap()): HttpResult =
        request(url, "GET", emptyMap(), headers)

    fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): HttpResult =
        request(url, "POST", emptyMap(), headers, body)

    fun request(
        url: String,
        method: String = "GET",
        query: Map<String, String> = emptyMap(),
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
    ): HttpResult {
        val finalUrl = buildUrl(url, query)
        val charsetName = headers.firstNotNullOfOrNull { (k, v) ->
            if (k.equals("charset", true)) v else null
        }
        val h = headers.filterNot { it.key.equals("charset", true) }
        val builder = Request.Builder().url(finalUrl)
        h.forEach { (k, v) ->
            if (k.equals("User-Agent", true)) return@forEach
            runCatching { builder.header(k, v) }
        }
        builder.header("User-Agent", h.firstNotNullOfOrNull { (k, v) ->
            if (k.equals("User-Agent", true)) v else null
        } ?: UA)
        builder.header("Accept", h.firstNotNullOfOrNull { (k, v) ->
            if (k.equals("Accept", true)) v else null
        } ?: "*/*")

        val upper = method.uppercase()
        val contentType = h.firstNotNullOfOrNull { (k, v) ->
            if (k.equals("Content-Type", true)) v else null
        } ?: "application/x-www-form-urlencoded"
        if (body != null) {
            builder.method(upper, body.toRequestBody(contentType.toMediaTypeOrNull()))
        } else if (upper == "GET" || upper == "HEAD") {
            builder.method(upper, null)
        } else {
            builder.method(upper, "".toRequestBody(contentType.toMediaTypeOrNull()))
        }

        client.newCall(builder.build()).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            val charset = charsetName?.let { runCatching { Charset.forName(it) }.getOrNull() }
                ?: detectCharset(bytes, response.header("Content-Type"))
            val text = String(bytes, charset)
            val hs = LinkedHashMap<String, String>()
            response.headers.forEach { (k, v) -> hs[k.lowercase()] = v }
            return HttpResult(text, response.request.url.toString(), hs)
        }
    }

    private fun buildUrl(url: String, query: Map<String, String>): String {
        if (query.isEmpty()) return url
        val sep = if (url.contains('?')) '&' else '?'
        return url + sep + query.map { (k, v) ->
            "${java.net.URLEncoder.encode(k, "UTF-8")}=${java.net.URLEncoder.encode(v, "UTF-8")}"
        }.joinToString("&")
    }

    private fun detectCharset(bytes: ByteArray, contentType: String?): Charset {
        contentType?.let { ct ->
            Regex("charset\\s*=\\s*[\"']?([\\w-]+)", RegexOption.IGNORE_CASE)
                .find(ct)?.groupValues?.get(1)?.let { runCatching { Charset.forName(it) }.getOrNull() }?.let { return it }
        }
        // HTML meta charset
        val head = String(bytes.copyOf(minOf(bytes.size, 2048)), Charsets.ISO_8859_1)
        Regex("""(?i)charset\s*=\s*["']?([\w-]+)""").find(head)?.groupValues?.get(1)
            ?.let { runCatching { Charset.forName(it) }.getOrNull() }?.let { return it }
        return Charsets.UTF_8
    }
}
