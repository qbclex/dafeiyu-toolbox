package com.dafeiyu.toolsapp.feature.culture.novel.legado.rule

import org.json.JSONObject

/** Java 层返回给 JS 的响应对象，兼容 Legado 书源里常见的 .body() 调用。 */
class JsResult(private val text: String, private val url: String = "") {
    fun body(): String = text
    fun getUrl(): String = url
    fun toStringX(): String = text
    override fun toString(): String = text
}

/**
 * Legado 书源 JS 中 `java.*` 的兼容实现。
 * 只实现书源实际高频使用的方法；未实现的方法返回空值而不是抛异常，
 * 以免一个源的语法问题中断整次搜索。
 */
class JavaBridge(
    private val rule: AnalyzeRule,
    private val store: MutableMap<String, Any?>,
) {
    fun put(key: String, value: Any?) { store[key] = JsEngine.toKotlin(value) }
    fun get(key: String): Any? = store[key]
    fun getString(ruleText: String): String = this.rule.getString(ruleText)
    fun getElement(ruleText: String): Any? = this.rule.get(ruleText)

    fun ajax(url: Any?, options: Any? = null): JsResult = fetch(url, options, "GET")
    fun get(url: Any?, options: Any? = null): JsResult = fetch(url, options, "GET")
    fun post(url: Any?, options: Any? = null): JsResult = fetch(url, options, "POST")

    private fun fetch(url: Any?, options: Any?, method: String): JsResult = runCatching {
        // Rhino 传入的 JS 对象是 NativeObject（Scriptable），不是 Kotlin Map，需先统一转换
        val converted = JsEngine.toKotlin(options)
        val opts: Map<*, *> = when (converted) {
            is Map<*, *> -> converted
            is String -> runCatching { JSONObject(converted).toMap() }.getOrNull() ?: emptyMap<String, Any?>()
            else -> emptyMap<String, Any?>()
        }
        val target = JsEngine.string(url).ifBlank { rule.ctx.baseUrl }
        val headerObj = JsEngine.toKotlin(opts["headers"])
        val headers: Map<String, String> =
            (headerObj as? Map<*, *>)?.entries?.associate { it.key.toString() to JsEngine.string(it.value) }
                ?: emptyMap()
        val charset = opts["charset"]?.let { JsEngine.string(it) }?.takeIf { it.isNotBlank() }
        val body = opts["body"]?.let { JsEngine.string(it) }
        val realMethod = opts["method"]?.let { JsEngine.string(it) }?.uppercase()?.takeIf { it.isNotBlank() } ?: method
        val h = LinkedHashMap(headers)
        if (!charset.isNullOrBlank()) h["charset"] = charset
        // 兜底 Referer：java.ajax 内部请求同样需要来源校验，默认用书源首页
        if (!h.keys.any { it.equals("referer", true) }) {
            h["Referer"] = rule.ctx.source.url.ifBlank { target }
        }
        val res = if (realMethod == "GET" && body == null) LegadoHttp.get(target, h)
        else LegadoHttp.request(target, realMethod, emptyMap(), h, body.orEmpty())
        JsResult(res.body, res.url)
    }.getOrElse { JsResult("") }

    fun combine(urls: Any?): String = when (val v = JsEngine.toKotlin(urls)) {
        is List<*> -> v.joinToString("") { ajax(it, null).body() }
        is String -> ajax(v, null).body()
        else -> ""
    }

    fun setContent(content: Any?) { rule.setResult(JsEngine.toKotlin(content)) }
    fun setUrl(url: String) { rule.ctx.baseUrl = url }

    fun log(vararg args: Any?) { /* 日志不进入 UI，避免刷屏 */ }
    fun toast(msg: Any?) { log(msg) }
    fun longToast(msg: Any?) { log(msg) }
    fun getCookie(): String = ""
    fun removeCookie(key: String) {}
    fun startBrowserAwait(url: String?, msg: String? = null): JsResult = JsResult("")
    fun openBrowser(url: String?) {}
    fun startBrowser(url: String?, title: String? = null) {}
    fun timeFormat(time: Any?, pattern: String? = null): String = runCatching {
        val millis = JsEngine.string(time).toLongOrNull() ?: System.currentTimeMillis()
        val fmt = pattern?.takeIf { it.isNotBlank() } ?: "yyyy-MM-dd HH:mm"
        java.text.SimpleDateFormat(fmt, java.util.Locale.getDefault()).format(java.util.Date(millis))
    }.getOrDefault("")
    fun androidId(): String = ""
    fun getAndroidId(): String = ""

    fun base64Decode(s: Any?): String = runCatching {
        String(android.util.Base64.decode(JsEngine.string(s), android.util.Base64.DEFAULT), Charsets.UTF_8)
    }.getOrDefault("")

    fun base64Encode(s: Any?): String = runCatching {
        android.util.Base64.encodeToString(JsEngine.string(s).toByteArray(), android.util.Base64.NO_WRAP)
    }.getOrDefault("")

    fun md5Encode(s: Any?): String = runCatching {
        val md = java.security.MessageDigest.getInstance("MD5")
        md.digest(JsEngine.string(s).toByteArray()).joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    /** 听姬等书源用 OSS 签名：java.HMacBase64(data, "HMacSHA1", secret) */
    fun HMacBase64(data: Any?, algorithm: Any?, key: Any?): String = runCatching {
        val mac = javax.crypto.Mac.getInstance(JsEngine.string(algorithm).ifBlank { "HMacSHA1" })
        mac.init(javax.crypto.spec.SecretKeySpec(JsEngine.string(key).toByteArray(), mac.algorithm))
        android.util.Base64.encodeToString(mac.doFinal(JsEngine.string(data).toByteArray()), android.util.Base64.NO_WRAP)
    }.getOrDefault("")

    fun encodeURI(s: Any?): String = runCatching {
        java.net.URLEncoder.encode(JsEngine.string(s), "UTF-8").replace("+", "%20")
    }.getOrDefault("")

    fun hexDecodeToString(s: Any?): String = runCatching {
        val hex = JsEngine.string(s).filter { it.isDigit() || it in "abcdefABCDEF" }
        val bytes = ByteArray(hex.length / 2) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        String(bytes, Charsets.UTF_8)
    }.getOrDefault("")
}

private fun JSONObject.toMap(): Map<String, Any?> {
    val out = LinkedHashMap<String, Any?>()
    keys().forEach { out[it] = opt(it) }
    return out
}
