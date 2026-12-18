package com.dafeiyu.toolsapp.feature.culture.novel.legado.source

import com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.AnalyzeContext
import com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.AnalyzeRule
import com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.JsEngine
import com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.LegadoHttp
import org.json.JSONObject
import java.net.URL

data class SearchBook(
    val name: String,
    val author: String,
    val cover: String,
    val intro: String,
    val url: String,
    val kind: String = "",
    val lastChapter: String = "",
)

data class BookInfo(
    val name: String,
    val author: String,
    val cover: String,
    val intro: String,
    val tocUrl: String,
    val chapters: List<TocChapter>,
)

data class TocChapter(val name: String, val url: String)

private data class RequestSpec(
    val url: String,
    val method: String = "GET",
    val body: String? = null,
    val headers: Map<String, String> = emptyMap(),
)

/** 用标准 Legado 书源规则完成搜索 / 详情 / 目录 / 正文。 */
object BookSourceEngine {

    fun search(source: BookSource, key: String, page: Int = 1): List<SearchBook> = runCatching {
        val spec = resolveSearchUrl(source, key, page)
        val response = LegadoHttp.request(spec.url, spec.method, emptyMap(), spec.headers, spec.body)
        val ctx = AnalyzeContext(source).apply {
            this.key = key
            this.page = page
            baseUrl = response.url
            html = response.body
            url = response.url
            result = response.body
        }
        val listRule = source.ruleSearch["bookList"].orEmpty()
        if (listRule.isBlank()) return emptyList()
        val list = AnalyzeRule.create(ctx).getList(listRule)
        list.mapNotNull { item ->
            val r = AnalyzeRule.create(ctx).setResult(item)
            val name = r.getString(source.ruleSearch["name"]).trim()
            if (name.isBlank()) return@mapNotNull null
            val rawUrl = r.getString(source.ruleSearch["bookUrl"]).trim()
            SearchBook(
                name = name,
                author = r.getString(source.ruleSearch["author"]).trim(),
                cover = absolute(r.getString(source.ruleSearch["coverUrl"]).trim(), response.url),
                intro = r.getString(source.ruleSearch["intro"]).trim(),
                url = absolute(rawUrl, response.url),
                kind = r.getString(source.ruleSearch["kind"]).trim(),
                lastChapter = r.getString(source.ruleSearch["lastChapter"]).trim(),
            )
        }.filter { it.url.isNotBlank() }
    }.getOrDefault(emptyList())

    fun bookInfo(source: BookSource, bookUrl: String, nameHint: String = ""): BookInfo = runCatching {
        val response = LegadoHttp.get(bookUrl, headers(source))
        val ctx = AnalyzeContext(source).apply {
            baseUrl = response.url
            html = response.body
            url = response.url
            result = response.body
            book["origin"] = source.url
            book["bookUrl"] = bookUrl
            book["name"] = nameHint
        }
        source.ruleBookInfo["init"]?.takeIf { it.isNotBlank() }?.let {
            ctx.result = AnalyzeRule.create(ctx).get(it)
        }
        val r = AnalyzeRule.create(ctx)
        val tocUrl = absolute(r.getString(source.ruleBookInfo["tocUrl"]).trim(), response.url)
            .ifBlank { bookUrl }
        BookInfo(
            name = r.getString(source.ruleBookInfo["name"]).ifBlank { nameHint },
            author = r.getString(source.ruleBookInfo["author"]),
            cover = absolute(r.getString(source.ruleBookInfo["coverUrl"]).trim(), response.url),
            intro = r.getString(source.ruleBookInfo["intro"]),
            tocUrl = tocUrl,
            chapters = toc(source, tocUrl, response.url),
        )
    }.getOrElse { BookInfo(nameHint, "", "", "", bookUrl, emptyList()) }

    fun toc(source: BookSource, tocUrl: String, base: String = tocUrl): List<TocChapter> = runCatching {
        val out = LinkedHashMap<String, TocChapter>()
        var next = absolute(tocUrl, base)
        val listRule = source.ruleToc["chapterList"].orEmpty()
        val nextRule = source.ruleToc["nextTocUrl"].orEmpty()
        repeat(60) {
            if (next.isBlank()) return@repeat
            val response = LegadoHttp.get(next, headers(source))
            val ctx = AnalyzeContext(source).apply {
                baseUrl = response.url
                html = response.body
                url = response.url
                result = response.body
            }
            source.ruleToc["init"]?.takeIf { it.isNotBlank() }?.let {
                ctx.result = AnalyzeRule.create(ctx).get(it)
            }
            val items = AnalyzeRule.create(ctx).getList(listRule)
            items.forEach { item ->
                val r = AnalyzeRule.create(ctx).setResult(item)
                val name = r.getString(source.ruleToc["chapterName"]).trim()
                val url = absolute(r.getString(source.ruleToc["chapterUrl"]).trim(), response.url)
                if (name.isNotBlank() && url.isNotBlank() && !out.containsKey(url)) {
                    out[url] = TocChapter(name, url)
                }
            }
            if (nextRule.isBlank()) return@repeat
            val raw = AnalyzeRule.create(ctx).setResult(response.body).getString(nextRule).trim()
            val absoluteNext = absolute(raw, response.url)
            if (absoluteNext.isBlank() || absoluteNext == next) return@repeat
            next = absoluteNext
        }
        out.values.toList()
    }.getOrDefault(emptyList())

    fun content(source: BookSource, chapterUrl: String, chapterTitle: String): String = runCatching {
        val sb = StringBuilder()
        var next = chapterUrl
        val contentRule = source.ruleContent["content"].orEmpty()
        val nextRule = source.ruleContent["nextContentUrl"].orEmpty()
        repeat(30) {
            if (next.isBlank()) return@repeat
            val response = LegadoHttp.get(next, headers(source))
            val ctx = AnalyzeContext(source).apply {
                baseUrl = response.url
                html = response.body
                url = response.url
                result = response.body
                book["durChapterTitle"] = chapterTitle
                book["durChapterUrl"] = chapterUrl
            }
            source.ruleContent["init"]?.takeIf { it.isNotBlank() }?.let {
                ctx.result = AnalyzeRule.create(ctx).get(it)
            }
            var text = AnalyzeRule.create(ctx).getString(contentRule)
            val replace = source.ruleContent["replaceRegex"]
            if (!text.isBlank() && !replace.isNullOrBlank()) {
                text = AnalyzeRule.create(ctx).setResult(text).getString(replace)
            }
            if (text.isNotBlank()) sb.append(text).append("\n\n")
            if (nextRule.isBlank()) return@repeat
            val raw = AnalyzeRule.create(ctx).setResult(response.body).getString(nextRule).trim()
            val absoluteNext = absolute(raw, response.url)
            if (absoluteNext.isBlank() || absoluteNext == next) return@repeat
            next = absoluteNext
        }
        sb.toString().trim()
    }.getOrDefault("")

    // ------------------------------------------------------------------ URL 规则

    private fun headers(source: BookSource): Map<String, String> {
        val raw = source.header.trim()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            JSONObject(raw).let { o -> o.keys().asSequence().associateWith { o.optString(it) } }
        }.getOrDefault(emptyMap())
    }

    private fun resolveSearchUrl(source: BookSource, key: String, page: Int): RequestSpec {
        val raw = source.searchUrl.trim()
        val ctx = AnalyzeContext(source).apply {
            this.key = key
            this.page = page
        }
        var scriptTail: String? = null

        var text = AnalyzeRule.create(ctx).templates(raw)

        val jsBlock = Regex("(?s)<js>(.*?)</js>").find(text)
        if (jsBlock != null) {
            val script = jsBlock.groupValues[1]
            val parsed = parseScriptUrl(script)
            if (parsed != null) {
                text = parsed.first
                scriptTail = parsed.second
            } else {
                text = JsEngine.string(AnalyzeRule.create(ctx).get(raw))
            }
        } else if (text.startsWith("@js:")) {
            val script = text.removePrefix("@js:")
            val parsed = parseScriptUrl(script)
            if (parsed != null) {
                text = parsed.first
                scriptTail = parsed.second
            } else {
                val out = AnalyzeRule.create(ctx).get(raw)
                text = JsEngine.string(ctx.store["url"] ?: out)
            }
        }

        if (!scriptTail.isNullOrBlank()) {
            runCatching { AnalyzeRule.create(ctx).get("@js:$scriptTail") }
            ctx.store["url"]?.let { text = JsEngine.string(it) }
        }

        val optionsStart = text.indexOf(",{")
        var options: JSONObject? = null
        if (optionsStart > 0) {
            val end = matchingBrace(text, optionsStart + 1)
            if (end > optionsStart) {
                options = runCatching { JSONObject(text.substring(optionsStart + 1, end + 1)) }.getOrNull()
                text = text.substring(0, optionsStart)
            }
        }
        val method = options?.optString("method", "GET")?.uppercase() ?: "GET"
        val body = options?.optString("body")?.takeIf { it.isNotBlank() }
        val hs = LinkedHashMap<String, String>()
        options?.optJSONObject("headers")?.let { h ->
            h.keys().forEach { k -> hs[k] = h.optString(k) }
        }
        options?.optString("charset")?.takeIf { it.isNotBlank() }?.let { hs["charset"] = it }
        val url = absolute(text.trim(), source.url)
        return RequestSpec(url, method, body, hs)
    }

    /** 从 JS 脚本头部抠出形如 "url,{...};" 的字面量 URL 与参数。 */
    private fun parseScriptUrl(script: String): Pair<String, String>? {
        val s = script.trim()
        val quote = s.firstOrNull()?.takeIf { it == '"' || it == '\'' }
        val urlEnd = if (quote != null) {
            val end = s.indexOf(quote, 1)
            if (end < 0) return null else { quote to end }
        } else {
            val end = s.indexOfFirst { it == ',' || it == ';' || it == '=' }
            if (end < 0) return null else { null to end }
        }
        val url = s.substring(if (quote != null) 1 else 0, urlEnd.second).trim()
        if (url.isBlank() || url.contains("\n")) return null
        var i = urlEnd.second + if (quote != null) 1 else 0
        while (i < s.length && s[i].isWhitespace()) i++
        if (i >= s.length || s[i] != ',') return null
        i++
        while (i < s.length && s[i].isWhitespace()) i++
        if (i >= s.length || s[i] != '{') return null
        val end = matchingBrace(s, i)
        if (end < 0) return null
        var tail = s.substring(end + 1).trim()
        if (tail.startsWith(";")) tail = tail.substring(1).trim()
        return url to tail
    }

    private fun matchingBrace(text: String, start: Int): Int {
        var depth = 0
        var quoted = false
        for (i in start until text.length) {
            when (text[i]) {
                '"' -> quoted = !quoted
                '{' -> if (!quoted) depth++
                '}' -> if (!quoted) { depth--; if (depth == 0) return i }
            }
        }
        return -1
    }

    private fun absolute(url: String, base: String): String {
        if (url.isBlank()) return ""
        if (url.startsWith("http://", true) || url.startsWith("https://", true)) return url
        return runCatching {
            URL(URL(base), url).toString()
        }.getOrDefault(url)
    }
}
