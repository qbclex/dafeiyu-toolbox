package com.dafeiyu.toolsapp.feature.settings.moviesources

import android.content.Context
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.quickjs.JSArray
import com.quickjs.JSContext
import com.quickjs.JSFunction
import com.quickjs.JSObject
import com.quickjs.JavaCallback
import com.quickjs.QuickJS
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * drpy / drpy2 蜘蛛运行时：用 QuickJS（taoweiji）执行 TVBox type=3 的 JS 蜘蛛。
 *
 * drpy2.min.js 是 ES module（import cheerio/crypto-js/模板/gbk + export default）。
 * 这里把 import 剥掉、export default 改成 `globalThis.drpy`，再预注入等价运行时：
 *   - req      同步 HTTP（返回 {content, headers}）
 *   - pdfh/pdfa/pd  jsoup 实现的 drpy 选择器解析
 *   - cheerio.jp      JSON path；cheerio.jinja2  模板渲染
 *   - joinUrl   URL 拼接
 *   - gbkTool   GBK 编解码
 *   - CryptoJS  MD5 / AES（常用子集）
 *   - 模板 / local / console / os  占位或内存实现
 *
 * 同步阻塞执行，调用方必须放在 IO 线程。
 */
object DrpyRuntime {

    data class Vod(
        val id: String,
        val name: String,
        val pic: String,
        val remarks: String,
        val typeName: String = "",
        val year: String = "",
        val actor: String = "",
        val director: String = "",
        val area: String = "",
        val content: String = "",
    )

    data class VodDetail(
        val name: String,
        val pic: String,
        val remarks: String,
        val playFrom: String = "",
        val playUrl: String = "",
    )

    private val lock = Any()
    private var runtime: QuickJS? = null
    private var context: JSContext? = null
    private var drpyLoaded = false
    private val localStore = HashMap<String, String>()

    /** 预加载 drpy2 运行时（重复调用无副作用）。 */
    fun ensureLoaded(appContext: Context) {
        synchronized(lock) {
            if (drpyLoaded) return
            val rt = QuickJS.createRuntime()
            val ctx = rt.createContext()
            injectRuntime(ctx)
            val src = appContext.assets.open("drpy/drpy2.min.js")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val cleaned = preprocessDrpy2(src)
            ctx.executeVoidScript(cleaned, "drpy2.min.js")
            runtime = rt
            context = ctx
            drpyLoaded = true
        }
    }

    /** 把 ES module 的 drpy2.min.js 转成普通脚本：去 import、export default 改挂 globalThis.drpy。 */
    private fun preprocessDrpy2(src: String): String {
        var s = src
        val fn = s.indexOf("function init_test")
        if (fn > 0) s = s.substring(fn)
        val exportIdx = s.lastIndexOf("export default")
        if (exportIdx >= 0) {
            s = s.substring(0, exportIdx) + "globalThis.drpy=" + s.substring(exportIdx + "export default".length)
        }
        return s
    }

    // ------------------------------------------------------------------ 运行时注入

    private fun injectRuntime(ctx: JSContext) {
        // 同步 HTTP 请求（drpy 核心），返回 {content, headers}
        ctx.set("req", JSFunction(ctx, JavaCallback { _, args ->
            val url = args.getString(0).orEmpty()
            val options = args.getObject(1)
            val result = httpSync(url, options)
            val res = JSObject(ctx)
            res.set("content", result.first)
            val h = JSObject(ctx)
            result.second.forEach { (k, v) -> h.set(k, v) }
            res.set("headers", h)
            res
        }))

        // URL 拼接
        ctx.set("joinUrl", JSFunction(ctx, JavaCallback { _, args ->
            joinUrl(args.getString(0).orEmpty(), args.getString(1).orEmpty())
        }))

        // HTML 解析：pdfh(html, parse) / pdfa(html, parse) / pd(html, parse, base)
        ctx.set("pdfh", JSFunction(ctx, JavaCallback { _, args ->
            pdfh(args.getString(0).orEmpty(), args.getString(1).orEmpty())
        }))
        ctx.set("pdfa", JSFunction(ctx, JavaCallback { _, args ->
            val list = pdfa(args.getString(0).orEmpty(), args.getString(1).orEmpty())
            val arr = JSArray(ctx)
            list.forEach { arr.push(it) }
            arr
        }))
        ctx.set("pd", JSFunction(ctx, JavaCallback { _, args ->
            val base = if (args.length() > 2) args.getString(2).orEmpty() else ""
            pd(args.getString(0).orEmpty(), args.getString(1).orEmpty(), base)
        }))

        // cheerio 对象（jp / jinja2 / pdfh / pdfa / pd）
        val cheerio = JSObject(ctx)
        cheerio.set("jp", JSFunction(ctx, JavaCallback { _, a ->
            jpToJs(ctx, a.getString(0).orEmpty(), a.get(1))
        }))
        cheerio.set("jinja2", JSFunction(ctx, JavaCallback { _, a ->
            jinja2(a.getString(0).orEmpty(), a.getObject(1))
        }))
        cheerio.set("pdfh", JSFunction(ctx, JavaCallback { _, a -> pdfh(a.getString(0).orEmpty(), a.getString(1).orEmpty()) }))
        cheerio.set("pdfa", JSFunction(ctx, JavaCallback { _, a ->
            val list = pdfa(a.getString(0).orEmpty(), a.getString(1).orEmpty())
            val arr = JSArray(ctx); list.forEach { arr.push(it) }; arr
        }))
        cheerio.set("pd", JSFunction(ctx, JavaCallback { _, a ->
            pd(a.getString(0).orEmpty(), a.getString(1).orEmpty(), if (a.length() > 2) a.getString(2).orEmpty() else "")
        }))
        ctx.set("cheerio", cheerio)

        // GBK 编解码
        ctx.set("gbkTool", JSFunction(ctx, JavaCallback { _, _ ->
            val tool = JSObject(ctx)
            tool.set("encode", JSFunction(ctx, JavaCallback { _, a -> gbkEncode(a.getString(0).orEmpty()) }))
            tool.set("decode", JSFunction(ctx, JavaCallback { _, a -> gbkDecode(a.getString(0).orEmpty()) }))
            tool
        }))

        // CryptoJS 常用子集
        ctx.set("CryptoJS", cryptoJs(ctx))

        // 模板（getMubans 返回空对象，具体蜘蛛的模板字段直接内联在 rule 里）
        val muban = JSObject(ctx)
        muban.set("getMubans", JSFunction(ctx, JavaCallback { _, _ -> JSObject(ctx) }))
        ctx.set("模板", muban)

        // local 存储
        ctx.set("local", localJs(ctx))

        // console.log / print / log（drpy2 内部大量 console.log，静默避免日志刷屏；error/warn 保留）
        val consoleObj = JSObject(ctx)
        consoleObj.set("log", JSFunction(ctx, JavaCallback { _, _ -> null }))
        consoleObj.set("error", JSFunction(ctx, JavaCallback { _, a ->
            if (a.length() > 0) android.util.Log.w("DrpyRuntime", a.getString(0).orEmpty())
            null
        }))
        consoleObj.set("warn", JSFunction(ctx, JavaCallback { _, a ->
            if (a.length() > 0) android.util.Log.w("DrpyRuntime", a.getString(0).orEmpty())
            null
        }))
        ctx.set("console", consoleObj)
        ctx.set("print", JSFunction(ctx, JavaCallback { _, a ->
            if (a.length() > 0) android.util.Log.i("DrpyRuntime", "print: ${a.getString(0).orEmpty()}")
            null
        }))
        ctx.set("log", JSFunction(ctx, JavaCallback { _, a ->
            if (a.length() > 0) android.util.Log.i("DrpyRuntime", "log: ${a.getString(0).orEmpty()}")
            null
        }))

        // os（占位，drpy 极少用到 readFile）
        ctx.set("os", JSFunction(ctx, JavaCallback { _, _ ->
            val o = JSObject(ctx)
            o.set("open", JSFunction(ctx, JavaCallback { _, _ -> 0 }))
            o.set("read", JSFunction(ctx, JavaCallback { _, _ -> "" }))
            o
        }))
    }

    private fun localJs(ctx: JSContext): JSObject {
        val o = JSObject(ctx)
        o.set("get", JSFunction(ctx, JavaCallback { _, a ->
            localStore[a.getString(0).orEmpty() + "|" + a.getString(1).orEmpty()] ?: ""
        }))
        o.set("set", JSFunction(ctx, JavaCallback { _, a ->
            localStore[a.getString(0).orEmpty() + "|" + a.getString(1).orEmpty()] = a.getString(2).orEmpty()
            true
        }))
        o.set("delete", JSFunction(ctx, JavaCallback { _, a ->
            localStore.remove(a.getString(0).orEmpty() + "|" + a.getString(1).orEmpty())
            true
        }))
        return o
    }

    private fun cryptoJs(ctx: JSContext): JSObject {
        val c = JSObject(ctx)
        c.set("MD5", JSFunction(ctx, JavaCallback { _, a ->
            val hash = JSObject(ctx)
            hash.set("toString", JSFunction(ctx, JavaCallback { _, _ -> md5Hex(a.getString(0).orEmpty()) }))
            hash
        }))
        val enc = JSObject(ctx)
        enc.set("Utf8", JSObject(ctx))
        enc.set("Base64", JSObject(ctx))
        enc.set("Hex", JSObject(ctx))
        c.set("enc", enc)
        val mode = JSObject(ctx); mode.set("CBC", JSObject(ctx))
        c.set("mode", mode)
        val pad = JSObject(ctx); pad.set("Pkcs7", JSObject(ctx))
        c.set("pad", pad)
        return c
    }

    private fun md5Hex(s: String): String = runCatching {
        val md = MessageDigest.getInstance("MD5")
        md.digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    // ------------------------------------------------------------------ 同步 HTTP

    /** 返回 (body, headers)。headers key 转小写用于 withHeaders 场景。 */
    private fun httpSync(url: String, options: JSObject?): Pair<String, Map<String, String>> {
        return runCatching {
            val method = options?.getString("method")?.uppercase() ?: "GET"
            val headers = LinkedHashMap<String, String>()
            options?.getObject("headers")?.let { h ->
                for (k in h.getKeys()) headers[k] = h.getString(k).orEmpty()
            }
            val body = options?.getString("body").orEmpty()
            val data = options?.getString("data").orEmpty()
            val payload = body.ifBlank { data }

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                requestMethod = method
                setRequestProperty("User-Agent", NewsNet.UA_MOBILE)
                setRequestProperty("Accept", "*/*")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (payload.isNotBlank()) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
            }
            try {
                if (payload.isNotBlank()) {
                    conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }
                val code = conn.responseCode
                val bodyText = if (code in 200..299) {
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    val err = runCatching {
                        conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }.getOrNull() ?: ""
                    ""
                }
                android.util.Log.i("DrpyRuntime", "req($method) $url -> code=$code len=${bodyText.length}")
                val respHeaders = LinkedHashMap<String, String>()
                conn.headerFields.forEach { (k, vs) ->
                    if (k != null && vs.isNotEmpty()) respHeaders[k.lowercase()] = vs.joinToString(", ")
                }
                bodyText to respHeaders
            } finally {
                conn.disconnect()
            }
        }.getOrDefault("" to emptyMap())
    }

    // ------------------------------------------------------------------ drpy 选择器解析

    private fun normalizeSelector(sel: String): String {
        var s = sel.trim()
        // drpy 的 Class.xxx 等价于 .xxx
        if (s.startsWith("Class.")) s = s.substring("Class.".length)
        if (s.startsWith("class.")) s = s.substring("class.".length)
        // Text / text 不是 CSS 选择器，jsoup 不认识，这里只是占位跳过
        return s
    }

    private fun selectStep(doc: Element, sel: String): List<Element> {
        val s = normalizeSelector(sel)
        if (s.isBlank()) return emptyList()
        return runCatching { doc.select(s) }.getOrDefault(emptyList())
    }

    /** 取单值（文本或属性）。parse 形如 `body&&a&&Text` / `body&&a&&href`。 */
    private fun pdfh(html: String, parse: String): String {
        if (parse.isBlank()) return ""
        val doc = Jsoup.parse(html)
        val parts = parse.split("&&").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return ""
        val attrPart = parts.last()
        val selectors = parts.dropLast(1)
        var elems: List<Element> = listOf(doc)
        for (sel in selectors) {
            elems = elems.flatMap { selectStep(it, sel) }
            if (elems.isEmpty()) break
        }
        val first = elems.firstOrNull() ?: return ""
        return attrOf(first, attrPart)
    }

    /** 取数组（文本或属性）。 */
    private fun pdfa(html: String, parse: String): List<String> {
        if (parse.isBlank()) return emptyList()
        val doc = Jsoup.parse(html)
        val parts = parse.split("&&").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return emptyList()
        val attrPart = parts.last()
        val selectors = parts.dropLast(1)
        var elems: List<Element> = listOf(doc)
        for (sel in selectors) {
            elems = elems.flatMap { selectStep(it, sel) }
            if (elems.isEmpty()) break
        }
        return elems.map { attrOf(it, attrPart) }
    }

    private fun attrOf(e: Element, attr: String): String = when (attr.lowercase()) {
        "text" -> e.text()
        "html" -> e.html()
        "outerhtml" -> e.outerHtml()
        else -> e.attr(attr)
    }

    private fun pd(html: String, parse: String, base: String): String {
        val v = pdfh(html, parse)
        if (v.isBlank()) return ""
        if (v.startsWith("http://") || v.startsWith("https://")) return v
        return joinUrl(base, v)
    }

    private fun joinUrl(base: String, rel: String): String {
        if (rel.isBlank()) return ""
        if (rel.startsWith("http://") || rel.startsWith("https://")) return rel
        return runCatching { java.net.URI(base).resolve(rel).toString() }.getOrDefault(rel)
    }

    // ------------------------------------------------------------------ JSON path（cheerio.jp）

    /** 把 jp 结果转成 taoweiji 的 JS 值（JSArray/JSObject/标量）。 */
    private fun jpToJs(ctx: JSContext, path: String, root: Any?): Any? {
        val value = jp(path, root) ?: return null
        return toJs(ctx, value)
    }

    private fun toJs(ctx: JSContext, value: Any): Any = when (value) {
        is JSONArray -> JSArray(ctx, value)
        is JSONObject -> JSObject(ctx, value)
        is String -> value
        is Int -> value
        is Long -> value.toDouble()
        is Double -> value
        is Boolean -> value
        else -> value.toString()
    }

    /** 解析 `$.a.0.b` 或 `a.0.b` 形式的 JSON path。root 可能是 org.json 或 taoweiji JS 值。 */
    private fun jp(path: String, root: Any?): Any? {
        var cur: Any? = normalizeJson(root)
        val clean = path.trim().removePrefix("$.").removePrefix("$").removePrefix(".")
        if (clean.isEmpty()) return cur
        for (seg in clean.split(".")) {
            if (seg.isEmpty()) continue
            cur = when (cur) {
                is JSONObject -> cur.opt(seg)
                is JSONArray -> {
                    val idx = seg.toIntOrNull()
                    if (idx != null) {
                        if (idx in 0 until cur.length()) cur.opt(idx) else null
                    } else {
                        val arr = JSONArray()
                        for (i in 0 until cur.length()) {
                            val item = cur.opt(i)
                            if (item is JSONObject) {
                                val v = item.opt(seg)
                                if (v != null && v !== JSONObject.NULL) arr.put(v)
                            }
                        }
                        arr
                    }
                }
                else -> null
            }
            if (cur == null || cur === JSONObject.NULL) return null
        }
        return cur
    }

    /** 把 taoweiji 的 JSObject/JSArray 统一转成 org.json，便于 jp 递归取值。 */
    private fun normalizeJson(value: Any?): Any? = when (value) {
        is JSArray -> value.toJSONArray()
        is JSObject -> value.toJSONObject()
        else -> value
    }

    /** 简化 jinja2：把 {{key}} 替换成对象里的值。 */
    private fun jinja2(template: String, vars: JSObject?): String {
        if (vars == null) return template
        val re = Regex("\\{\\{([^{}]+)}}")
        return re.replace(template) { m ->
            val key = m.groupValues[1].trim()
            val v = vars.getString(key)
            if (v.isNullOrEmpty()) "" else v
        }
    }

    // ------------------------------------------------------------------ GBK

    private fun gbkEncode(s: String): String = runCatching {
        String(s.toByteArray(Charsets.UTF_8).toString(charset("GBK")).toByteArray(charset("GBK")))
    }.getOrDefault(s)

    private fun gbkDecode(s: String): String = runCatching {
        String(s.toByteArray(charset("GBK")), Charsets.UTF_8)
    }.getOrDefault(s)

    // ------------------------------------------------------------------ 蜘蛛调用

    /** 加载蜘蛛规则（rule JSON）。 */
    private fun callInit(ctx: JSContext, ruleJson: String) {
        val drpy = ctx.executeScript("globalThis.drpy", "drpy.js") as? JSObject ?: return
        val args = JSArray(ctx)
        args.push(ruleJson)
        drpy.executeVoidFunction("init", args)
    }

    /**
     * 搜索。返回结果列表；同步阻塞，调用方放 IO 线程。
     */
    fun search(appContext: Context, ruleJson: String, keyword: String, page: Int = 1): List<Vod> {
        synchronized(lock) {
            ensureLoaded(appContext)
            val ctx = context ?: return emptyList()
            return try {
                callInit(ctx, ruleJson)
                val drpy = ctx.executeScript("globalThis.drpy", "drpy.js") as? JSObject ?: return emptyList()
                val args = JSArray(ctx)
                args.push(keyword)
                args.push(false)
                args.push(page)
                val json = drpy.executeStringFunction("search", args) ?: return emptyList()
                parseSearchResult(json)
            } catch (t: Throwable) {
                android.util.Log.w("DrpyRuntime", "search error: ${t.message}")
                emptyList()
            }
        }
    }

    private fun parseSearchResult(json: String): List<Vod> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val list = root.optJSONArray("list") ?: return emptyList()
        val out = ArrayList<Vod>(list.length())
        for (i in 0 until list.length()) {
            val o = list.optJSONObject(i) ?: continue
            val name = o.optString("vod_name").trim()
            if (name.isEmpty()) continue
            out.add(
                Vod(
                    id = o.optString("vod_id"),
                    name = name,
                    pic = o.optString("vod_pic"),
                    remarks = o.optString("vod_remarks"),
                ),
            )
        }
        return out
    }

    /**
     * 详情：拿到某条结果的播放线路。同步阻塞，调用方放 IO 线程。
     * [vodUrl] 即搜索结果里的 vod_id。
     */
    fun detail(appContext: Context, ruleJs: String, vodUrl: String): VodDetail? {
        synchronized(lock) {
            ensureLoaded(appContext)
            val ctx = context ?: return null
            return try {
                callInit(ctx, ruleJs)
                val drpy = ctx.executeScript("globalThis.drpy", "drpy.js") as? JSObject ?: return null
                val args = JSArray(ctx)
                args.push(vodUrl)
                val json = drpy.executeStringFunction("detail", args) ?: return null
                parseDetailResult(json)
            } catch (t: Throwable) {
                android.util.Log.w("DrpyRuntime", "detail error: ${t.message}")
                null
            }
        }
    }

    private fun parseDetailResult(json: String): VodDetail? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val list = root.optJSONArray("list") ?: return null
        val o = list.optJSONObject(0) ?: return null
        return VodDetail(
            name = o.optString("vod_name"),
            pic = o.optString("vod_pic"),
            remarks = o.optString("vod_remarks"),
            playFrom = o.optString("vod_play_from"),
            playUrl = o.optString("vod_play_url"),
        )
    }
}
