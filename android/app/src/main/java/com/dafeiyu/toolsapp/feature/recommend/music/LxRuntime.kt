package com.dafeiyu.toolsapp.feature.recommend.music

import com.fongmi.quickjs.QuickJS
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * 洛雪（LX Music）音源脚本运行时：基于 FongMi QuickJS（CatVod 同款，QuickJS-NG）。
 *
 * 与 taoweiji 的区别：taoweiji 的 executeScript 只调 JS_Eval、不 drain Promise 微任务，
 * 导致洛雪 async 脚本 `await` 之后的 `send`/`return` 不执行；FongMi 的 evaluate 返回
 * CompletableFuture 并 await JavaScript Promise，能完整跑洛雪/MusicFree 的 async 音源。
 *
 * 洛雪脚本协议（globalThis.lx）：
 *   - on(EVENT_NAMES.request, handler)：注册 action 处理器（handler 常为 async，返回 Promise）；
 *   - send(EVENT_NAMES.inited, {status, sources})：声明支持的音源；
 *   - request(url, options, callback)：回调式 HTTP，callback(err, resp)，resp.body 已 JSON 解析；
 *   - EVENT_NAMES / utils / env / version。
 *
 * 同步阻塞执行，调用方必须放 IO 线程。
 */
object LxRuntime {

    data class Source(val name: String, val actions: List<String>, val qualitys: List<String>)

    @Volatile private var runtime: QuickJS? = null
    @Volatile private var requestHandler: QuickJS.Callback? = null
    @Volatile private var initedJson: String = ""

    private const val TAG = "LxRuntime"

    /**
     * 加载脚本，返回支持的音源列表（来自 send(inited) 的 sources）。
     * 失败返回空列表。
     */
    fun load(script: String): List<Source> {
        close()
        val rt = QuickJS()
        runtime = rt
        return try {
            installLx(rt)
            rt.evaluate(script).join()
            // 部分脚本（如 juhe）inited 是异步发送的，等 init 请求 + then 回调完成
            Thread.sleep(1200L)
            parseSources()
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "load error: ${t.message}")
            emptyList()
        }
    }

    /**
     * 触发 musicUrl action：用 [musicInfoJson]（如 {"songmid":"186016"} 或 {"hash":"xxx"}）
     * 请求 [source] 音源、[quality] 音质（128k/320k/flac 等）的播放直链。
     * 失败返回 null。
     */
    fun musicUrl(source: String, musicInfoJson: String, quality: String): String? {
        val rt = runtime ?: return null
        val handler = requestHandler ?: return null
        return try {
            val arg = QuickJS.Json(
                """{"action":"musicUrl","source":"$source","info":{"type":"$quality","musicInfo":$musicInfoJson}}""",
            )
            val result = handler.call(arg).get(12, TimeUnit.SECONDS)
            result as? String
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "musicUrl error: ${t.message}")
            null
        }
    }

    fun isLoaded(): Boolean = runtime != null

    fun close() {
        requestHandler = null
        initedJson = ""
        runtime?.let { runCatching { it.close() } }
        runtime = null
    }

    // ------------------------------------------------------------ 注入

    private fun installLx(rt: QuickJS) {
        // request(url, options, callback) —— 同步 HTTP，再回调 callback
        rt.bind("__lxRequest", QuickJS.Function { args ->
            val url = args[0] as? String
            val optionsJson = (args[1] as? QuickJS.Json)?.text() ?: "{}"
            val callback = args[2] as? QuickJS.Callback
            if (url.isNullOrEmpty() || callback == null) return@Function null
            val resp = QuickJS.Json(httpToJson(url, optionsJson))
            try {
                callback.call(null, resp).get(10, TimeUnit.SECONDS)
            } catch (e: Exception) {
                runCatching { callback.call("request error: ${e.message}", null).get(5, TimeUnit.SECONDS) }
            }
            null
        }).join()

        // on(event, handler) —— 记录 request 事件的 handler
        rt.bind("__lxOn", QuickJS.Function { args ->
            if (args[0] == "request") requestHandler = args[1] as? QuickJS.Callback
            null
        }).join()

        // send(event, data) —— 记录 inited 声明的音源
        rt.bind("__lxSend", QuickJS.Function { args ->
            if (args[0] == "inited") {
                initedJson = (args[1] as? QuickJS.Json)?.text().orEmpty()
            }
            null
        }).join()

        // 组装 globalThis.lx（+ 安全 console，避免脚本 console.log 报错）
        rt.evaluate(
            "globalThis.lx = {" +
                " EVENT_NAMES:{request:'request',response:'response',inited:'inited',updateAlert:'updateAlert'}," +
                " request:__lxRequest, on:__lxOn, send:__lxSend," +
                " utils:{crypto:{}}, env:'mobile', version:'2.10.0'};" +
                "globalThis.console = {log:function(){},warn:function(){},error:function(){},group:function(){},groupEnd:function(){}};",
        ).join()
    }

    // ------------------------------------------------------------ HTTP

    /** 同步 HTTP，返回 resp JSON 字符串：{statusCode, body(已解析 JSON), headers}。 */
    private fun httpToJson(url: String, optionsJson: String): String {
        return try {
            val opt = JSONObject(optionsJson)
            val method = opt.optString("method", "GET").uppercase()
            val body = opt.optString("body", "")
            val headers = opt.optJSONObject("headers")

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                requestMethod = method
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                setRequestProperty("Accept", "*/*")
                headers?.keys()?.forEach { k -> setRequestProperty(k, headers.optString(k)) }
                if (body.isNotBlank()) {
                    doOutput = true
                    if (getRequestProperty("Content-Type") == null) {
                        setRequestProperty("Content-Type", "application/json")
                    }
                }
            }
            try {
                if (body.isNotBlank()) {
                    conn.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
                }
                val code = conn.responseCode
                val text = if (code in 200..299) {
                    conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                }
                val respObj = JSONObject()
                respObj.put("statusCode", code)
                respObj.put("body", parseBody(text))
                respObj.put("headers", JSONObject())
                respObj.toString()
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            """{"statusCode":0,"body":"","headers":{},"error":"${e.message?.replace("\"", "'")}"}"""
        }
    }

    /** body 尝试解析 JSON，失败返回原字符串。 */
    private fun parseBody(text: String): Any {
        val trimmed = text.trim()
        if (trimmed.startsWith("{")) {
            runCatching { JSONObject(trimmed) }.getOrNull()?.let { return it }
        } else if (trimmed.startsWith("[")) {
            runCatching { JSONArray(trimmed) }.getOrNull()?.let { return it }
        }
        return text
    }

    // ------------------------------------------------------------ 解析

    private fun parseSources(): List<Source> {
        if (initedJson.isBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(initedJson)
            val sources = root.optJSONObject("sources") ?: return emptyList()
            val out = ArrayList<Source>(sources.length())
            for (key in sources.keys()) {
                val o = sources.optJSONObject(key) ?: continue
                val actions = o.optJSONArray("actions")?.let { a ->
                    (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotBlank() } }
                } ?: emptyList()
                val qualitys = o.optJSONArray("qualitys")?.let { a ->
                    (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotBlank() } }
                } ?: emptyList()
                out.add(Source(name = key, actions = actions, qualitys = qualitys))
            }
            out
        }.getOrDefault(emptyList())
    }
}
