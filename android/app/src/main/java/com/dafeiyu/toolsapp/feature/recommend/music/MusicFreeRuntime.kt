package com.dafeiyu.toolsapp.feature.recommend.music

import com.fongmi.quickjs.QuickJS
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * MusicFree 音源插件运行时：基于 FongMi QuickJS（QuickJS-NG，await Promise）。
 *
 * MusicFree 插件是 commonjs 模块（`module.exports = { search, getMediaSource, … }`），
 * 与洛雪（globalThis.lx 事件式）是两套协议：洛雪脚本只负责取址（musicUrl），搜索由 App 内置；
 * MusicFree 插件自带 search + getMediaSource，是「搜索 + 播放」的完整音源。
 *
 * 加载方式：把插件代码包成 commonjs（module/exports 局部变量），执行后从 module.exports 拿插件对象，
 * 再通过 invoke("__plugin", "search"/"getMediaSource", …) 调用其方法。
 *
 * 注入：浏览器风格 fetch（bindAsync → Promise，Java 侧同步 HTTP），console、setTimeout、
 * encodeURIComponent 等全局，让现成插件尽量不改就能跑。
 *
 * 同步阻塞执行，调用方必须放 IO 线程。
 */
object MusicFreeRuntime {

    data class MfSong(
        val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val duration: Int,
        val artwork: String,
    )

    @Volatile private var runtime: QuickJS? = null

    private const val TAG = "MusicFreeRuntime"

    /** 加载插件脚本；成功返回 true。 */
    fun load(script: String): Boolean {
        close()
        val rt = QuickJS()
        runtime = rt
        return try {
            installEnv(rt)
            val wrapped = "(function(){var module={exports:{}};var exports=module.exports;" +
                script +
                ";globalThis.__plugin=module.exports;})();"
            rt.evaluate(wrapped).join()
            // 确认拿到了插件对象（evaluate 返回 Boolean 或 String，两种都接受）
            val check = rt.evaluate("typeof globalThis.__plugin === 'object' && globalThis.__plugin !== null").join()
            check == true || check == "true"
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "load error: ${t.message}")
            close()
            false
        }
    }

    /**
     * 调用插件的 search(query, page, type) 搜索歌曲。
     * 返回统一结构的歌曲列表（id/title/artist/album/duration/artwork）。
     */
    fun search(keyword: String, page: Int = 1): List<MfSong> {
        val rt = runtime ?: return emptyList()
        return try {
            val result = rt.invoke("__plugin", "search", keyword, page, "music")
                .get(20, TimeUnit.SECONDS)
            parseSearch(result)
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "search error: ${t.message}")
            emptyList()
        }
    }

    /**
     * 调用插件的 getMediaSource(musicItem, quality) 取播放直链。
     * [musicItemJson] 是插件的歌曲项（如 {"id":"186016","title":"晴天"}）。
     * [quality] 传 MusicFree 音质档（low/standard/high/super）。
     */
    fun getMediaSource(musicItemJson: String, quality: String = "standard"): String? {
        val rt = runtime ?: return null
        return try {
            val result = rt.invoke("__plugin", "getMediaSource", QuickJS.Json(musicItemJson), quality)
                .get(20, TimeUnit.SECONDS)
            parseMediaSource(result)
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "getMediaSource error: ${t.message}")
            null
        }
    }

    fun isLoaded(): Boolean = runtime != null

    fun close() {
        runtime?.let { runCatching { it.close() } }
        runtime = null
    }

    // ------------------------------------------------------------ 注入

    private fun installEnv(rt: QuickJS) {
        // fetch native（bindAsync → JS Promise）：返回 {status, body} JSON 字符串
        rt.bindAsync("__mfFetch", QuickJS.AsyncFunction { args ->
            val url = args[0] as? String ?: ""
            val optsJson = (args[1] as? QuickJS.Json)?.text() ?: "{}"
            java.util.concurrent.CompletableFuture.supplyAsync { httpSync(url, optsJson) }
        }).join()

        // encodeURIComponent / decodeURIComponent（Java 实现，保证中文正确编码）
        rt.bind("__enc", QuickJS.Function { args ->
            URLEncoder.encode(args[0] as? String ?: "", "UTF-8").replace("+", "%20")
        }).join()
        rt.bind("__dec", QuickJS.Function { args ->
            java.net.URLDecoder.decode(args[0] as? String ?: "", "UTF-8")
        }).join()

        // 组装浏览器风格 fetch + 全局环境
        rt.evaluate(
            "globalThis.fetch = function(url, options) {" +
                "  var o = options || {};" +
                "  var oj = JSON.stringify({method: o.method || 'GET', headers: o.headers || {}, body: o.body || ''});" +
                "  return __mfFetch(url, oj).then(function(r) {" +
                "    var obj = (typeof r === 'string') ? JSON.parse(r) : r;" +
                "    return {" +
                "      ok: obj.status >= 200 && obj.status < 300," +
                "      status: obj.status," +
                "      json: function() { return Promise.resolve(JSON.parse(obj.body || 'null')); }," +
                "      text: function() { return Promise.resolve(obj.body || ''); }" +
                "    };" +
                "  });" +
                "};" +
                "globalThis.encodeURIComponent = __enc;" +
                "globalThis.decodeURIComponent = __dec;" +
                "globalThis.console = {log:function(){},warn:function(){},error:function(){},info:function(){},debug:function(){}};" +
                "globalThis.setTimeout = function(fn, ms){ if (typeof fn === 'function') { try { fn(); } catch(e){} } return 0; };" +
                "globalThis.clearTimeout = function(){};" +
                // 轻量 axios 兼容（fetch 包装 get/post/request），供 require('axios') 的插件使用
                "globalThis.__axios = {" +
                "  get: function(url, config) { var o = config || {};" +
                "    return __mfFetch(url, JSON.stringify({method:'GET', headers:o.headers||{}, body:''})).then(function(r) {" +
                "      var obj = (typeof r==='string')?JSON.parse(r):r; return {data:JSON.parse(obj.body||'null'),status:obj.status,statusText:'',headers:{},config:{}};});}," +
                "  post: function(url, data, config) { var o = config || {};" +
                "    var body = (typeof data === 'string') ? data : JSON.stringify(data || {});" +
                "    return __mfFetch(url, JSON.stringify({method:'POST', headers:o.headers||{'Content-Type':'application/json'}, body:body})).then(function(r) {" +
                "      var obj = (typeof r==='string')?JSON.parse(r):r; return {data:JSON.parse(obj.body||'null'),status:obj.status,statusText:'',headers:{},config:{}};});}," +
                "  request: function(config) { var o = config || {}; var m = (o.method||'get').toLowerCase();" +
                "    return m === 'post' ? globalThis.__axios.post(o.url, o.data, o) : globalThis.__axios.get(o.url, o); }" +
                "};" +
                // CommonJS require：axios 用上面的兼容实现，其余库返回空对象（真实插件若依赖 cheerio/dayjs 等仍不可用）
                "globalThis.require = function(name) { if (name === 'axios') return globalThis.__axios; return {}; };",
        ).join()
    }

    // ------------------------------------------------------------ HTTP

    /** 同步 HTTP，返回 {status, body} JSON 字符串（body 为原始文本，fetch.json() 自己解析）。 */
    private fun httpSync(url: String, optsJson: String): String {
        return try {
            val opt = JSONObject(optsJson)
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
                JSONObject().put("status", code).put("body", text).toString()
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            """{"status":0,"body":"","error":"${e.message?.replace("\"", "'")}"}"""
        }
    }

    // ------------------------------------------------------------ 解析

    /** search 返回 {isEnd, data:[{id,title,artist,album,duration,artwork,…}]}。 */
    private fun parseSearch(result: Any?): List<MfSong> {
        val json = when (result) {
            is QuickJS.Json -> result.text()
            is String -> result
            else -> return emptyList()
        }
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("data") ?: return emptyList()
        val out = ArrayList<MfSong>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val title = o.optString("title").ifBlank { o.optString("name") }.trim()
            if (title.isEmpty()) continue
            val artist = when (val a: Any? = o.opt("artist")) {
                is JSONArray -> (0 until a.length())
                    .map { a.optString(it) }.filter { it.isNotBlank() }.joinToString("、")
                is String -> a
                else -> ""
            }
            val artwork = o.optString("artwork").ifBlank { o.optString("artworkUrl").ifBlank { o.optString("pic") } }
                .let { if (it.startsWith("http://")) "https://" + it.substring(7) else it }
            out.add(
                MfSong(
                    id = o.optString("id"),
                    title = title,
                    artist = artist,
                    album = o.optString("album"),
                    duration = o.optInt("duration", 0),
                    artwork = artwork,
                ),
            )
        }
        return out
    }

    /** getMediaSource 返回 {url, quality, headers, userAgent}。 */
    private fun parseMediaSource(result: Any?): String? {
        val json = when (result) {
            is QuickJS.Json -> result.text()
            is String -> result
            else -> return null
        }
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val url = root.optString("url")
        return if (url.startsWith("http")) url else null
    }
}
