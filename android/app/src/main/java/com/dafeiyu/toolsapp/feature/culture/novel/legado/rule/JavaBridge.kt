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
        val opts = when (options) {
            is Map<*, *> -> options
            is String -> runCatching { JSONObject(options).toMap() }.getOrDefault(emptyMap())
            else -> emptyMap()
        }
        val target = JsEngine.string(url).ifBlank { rule.ctx.baseUrl }
        val headers: Map<String, String> = (opts["headers"] as? Map<*, *>).orEmpty()
            .map { it.key.toString() to JsEngine.string(it.value) }.toMap()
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
