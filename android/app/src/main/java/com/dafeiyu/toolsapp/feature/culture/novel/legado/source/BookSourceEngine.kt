package com.dafeiyu.toolsapp.feature.culture.novel.legado.source

import com.dafeiyu.toolsapp.feature.culture.novel.NovelKit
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
    /** 搜索结果的所有规则字段值，透传给详情/目录规则（{{book.xxx}}）。 */
    val extra: Map<String, String> = emptyMap(),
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

/** 可交给 media3 播放的媒体地址及请求头。 */
data class MediaPlay(
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    /** 书源规则返回的非链接提示（例如“需登录”），用于在播放页直接展示给用户。 */
    val message: String = "",
)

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
            // 规则结果常带 HTML 片段（<table>/<div>/<li> 等），统一清洗后再展示，
            // 否则搜索卡片会出现一坨标签源码。书名/作者只取第一行，避免多行拼接。
            fun clean(v: String): String = NovelKit.cleanInline(v)
                .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
            // 第一遍：解析除 bookUrl 外的字段并写入 ctx.book。
            // Legado 中 bookUrl 常写成 {{book.kind}} 这类模板，必须先拿到 kind。
            ctx.book.clear()
            val extraMap = LinkedHashMap<String, String>()
            source.ruleSearch.forEach { (field, rule) ->
                if (field == "bookList" || field == "bookUrl" || rule.isBlank()) return@forEach
                // 单值字段取第一个结果：多值拼接会让 {{book.xxx}} 模板和 URL 失效
                val v = if (field == "intro") clean(r.getString(rule))
                        else clean(r.getStringFirst(rule))
                if (v.isNotBlank()) {
                    extraMap[field] = v.take(200)
                    ctx.book[field] = v
                }
            }
            val name = extraMap["name"].orEmpty().take(80)
            if (name.isBlank()) return@mapNotNull null
            // 第二遍：此时 book.kind 等已就绪，可正确解析 bookUrl 模板。
            val rawUrl = clean(r.getStringFirst(source.ruleSearch["bookUrl"]))
            extraMap["name"] = name
            extraMap["bookUrl"] = absolute(rawUrl, response.url)
            ctx.book["name"] = name
            ctx.book["bookUrl"] = extraMap["bookUrl"]!!
            SearchBook(
                name = name,
                author = clean(r.getStringFirst(source.ruleSearch["author"])).take(40),
                cover = absolute(clean(r.getStringFirst(source.ruleSearch["coverUrl"])), response.url),
                intro = clean(r.getString(source.ruleSearch["intro"])).take(160),
                url = absolute(rawUrl, response.url),
                kind = clean(r.getStringFirst(source.ruleSearch["kind"])).take(40),
                lastChapter = clean(r.getStringFirst(source.ruleSearch["lastChapter"])).take(40),
                extra = extraMap,
            )
        }.filter { it.url.isNotBlank() }
    }.getOrElse {
        emptyList()
    }

    fun bookInfo(
        source: BookSource,
        bookUrl: String,
        nameHint: String = "",
        extra: Map<String, String> = emptyMap(),
    ): BookInfo = runCatching {
        val response = fetch(source, bookUrl, source.url)
        val ctx = AnalyzeContext(source).apply {
            baseUrl = response.url
            html = response.body
            url = response.url
            result = response.body
            book["origin"] = source.url
            book["bookUrl"] = bookUrl
            book["name"] = nameHint
            book["durChapterIndex"] = 0
            // 透传搜索结果字段：许多书源的目录 URL / 章节 URL 依赖 {{book.kind}} 等
            extra.forEach { (k, v) -> book[k] = v }
        }
        source.ruleBookInfo["init"]?.takeIf { it.isNotBlank() }?.let {
            ctx.result = AnalyzeRule.create(ctx).get(it)
        }
        fun clean(v: String): String = NovelKit.cleanInline(v)
            .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        val r = AnalyzeRule.create(ctx)
        val tocUrl = absolute(clean(r.getStringFirst(source.ruleBookInfo["tocUrl"])), response.url)
            .ifBlank { bookUrl }
        val info = BookInfo(
            name = clean(r.getStringFirst(source.ruleBookInfo["name"])).ifBlank { nameHint }.take(80),
            author = clean(r.getStringFirst(source.ruleBookInfo["author"])).take(40),
            cover = absolute(clean(r.getStringFirst(source.ruleBookInfo["coverUrl"])), response.url),
            intro = clean(r.getString(source.ruleBookInfo["intro"])).take(300),
            tocUrl = tocUrl,
            chapters = emptyList(),
        )
        val bookVars = LinkedHashMap<String, Any?>()
        bookVars.putAll(extra)
        bookVars.putAll(ctx.book)
        bookVars["bookUrl"] = bookUrl
        info.copy(chapters = toc(source, tocUrl, response.url, extra, bookVars))
    }.getOrElse {
        BookInfo(nameHint, "", "", "", bookUrl, emptyList())
    }

    fun toc(
        source: BookSource,
        tocUrl: String,
        base: String = tocUrl,
        extra: Map<String, String> = emptyMap(),
        bookVars: Map<String, Any?> = emptyMap(),
    ): List<TocChapter> = runCatching {
        val out = LinkedHashMap<String, TocChapter>()
        var next = absolute(tocUrl, base)
        val listRule = source.ruleToc["chapterList"].orEmpty()
        val nextRule = source.ruleToc["nextTocUrl"].orEmpty()
        val visited = HashSet<String>()
        repeat(60) {
            if (next.isBlank() || !visited.add(next)) return@repeat
            val response = fetch(source, next, base)
            val ctx = AnalyzeContext(source).apply {
                baseUrl = response.url
                html = response.body
                url = response.url
                result = response.body
                bookVars.forEach { (k, v) -> book[k] = v }
                extra.forEach { (k, v) -> book[k] = v }
            }
            source.ruleToc["init"]?.takeIf { it.isNotBlank() }?.let {
                ctx.result = AnalyzeRule.create(ctx).get(it)
            }
            val items = AnalyzeRule.create(ctx).getList(listRule)
            val before = out.size
            items.forEach { item ->
                val r = AnalyzeRule.create(ctx).setResult(item)
                val name = NovelKit.cleanInline(r.getStringFirst(source.ruleToc["chapterName"]))
                    .replace("\n", " ").trim().take(80)
                val url = NovelKit.cleanInline(r.getStringFirst(source.ruleToc["chapterUrl"])).trim()
                val absoluteUrl = absoluteChapter(url, response.url)
                if (name.isNotBlank() && absoluteUrl.isNotBlank() && !out.containsKey(absoluteUrl)) {
                    out[absoluteUrl] = TocChapter(name, absoluteUrl)
                }
            }
            if (nextRule.isBlank()) return@repeat
            // 用 getStringFirst 取 next：空规则/多值都不会把整页 body 当成 URL
            val raw = AnalyzeRule.create(ctx).setResult(response.body).getStringFirst(nextRule).trim()
            val absoluteNext = absolute(raw, response.url)
            if (absoluteNext.isBlank() || absoluteNext == next || !visited.add(absoluteNext)) return@repeat
            next = absoluteNext
            // 若这一页没新增章节，继续翻页意义不大
            if (out.size == before) return@repeat
        }
        out.values.toList()
    }.getOrElse {
        emptyList()
    }

    fun content(source: BookSource, chapterUrl: String, chapterTitle: String): String = runCatching {
        val sb = StringBuilder()
        var next = chapterUrl
        val contentRule = source.ruleContent["content"].orEmpty()
        val nextRule = source.ruleContent["nextContentUrl"].orEmpty()
        val visited = HashSet<String>()
        repeat(30) {
            if (next.isBlank() || !visited.add(next)) return@repeat
            val response = fetch(source, next, if (next == chapterUrl) source.url else chapterUrl)
            val ctx = AnalyzeContext(source).apply {
                baseUrl = response.url
                html = response.body
                url = response.url
                result = response.body
                this.chapterTitle = chapterTitle
                book["durChapterTitle"] = chapterTitle
                book["durChapterUrl"] = chapterUrl
                book["durChapterIndex"] = 0
            }
            source.ruleContent["init"]?.takeIf { it.isNotBlank() }?.let {
                ctx.result = AnalyzeRule.create(ctx).get(it)
            }
            var text = AnalyzeRule.create(ctx).getString(contentRule)
            val replace = source.ruleContent["replaceRegex"]
            if (!text.isBlank() && !replace.isNullOrBlank()) {
                text = AnalyzeRule.create(ctx).setResult(text).getString(replace)
            }
            // 兜底清洗：部分源正文规则返回的是 HTML 片段，转成纯文本再排版
            if (text.contains('<') && text.contains('>')) {
                text = NovelKit.cleanInline(text)
            }
            if (text.isNotBlank()) sb.append(text).append("\n\n")
            if (nextRule.isBlank()) return@repeat
            val raw = AnalyzeRule.create(ctx).setResult(response.body).getStringFirst(nextRule).trim()
            val absoluteNext = absolute(raw, response.url)
            if (absoluteNext.isBlank() || absoluteNext == next || !visited.add(absoluteNext)) return@repeat
            next = absoluteNext
        }
        sb.toString().trim()
    }.getOrDefault("")

    /**
     * 解析音频/短剧章节的真实媒体地址（mp3/m4a/m3u8/mp4…）。
     * Legado 的音频/视频源里，ruleContent 通常返回播放直链，也可能直接是章节 URL 本身。
     */
    fun mediaUrl(
        source: BookSource,
        chapterUrl: String,
        chapterTitle: String,
        bookUrl: String = "",
        extra: Map<String, String> = emptyMap(),
    ): MediaPlay = runCatching {
        val contentRule = source.ruleContent["content"].orEmpty().trim()
        val sourceRegex = source.ruleContent["sourceRegex"].orEmpty().trim()
        val spec = chapterRequestSpec(chapterUrl)
        val rawUrl = spec?.url ?: absolute(chapterUrl, source.url)
        val baseHeaders = headers(source, rawUrl)
        val headers = if (spec != null) baseHeaders + spec.headers else baseHeaders

        // 规则为空或只是返回 baseUrl 时，章节 URL 本身就是播放地址（80s 等直链源）
        if (contentRule.isBlank()) {
            if (spec == null && isDirectMedia(rawUrl)) return@runCatching MediaPlay(rawUrl, headers)
            val response = fetch(source, chapterUrl, source.url)
            val out = extractMediaUrl(response.body, response.url, sourceRegex).ifBlank { rawUrl }
            return@runCatching MediaPlay(out, headers)
        }
        if (spec == null && isDirectMedia(rawUrl) && !contentRule.contains("http") &&
            !contentRule.contains("java.") && !contentRule.contains("get(")
        ) {
            return@runCatching MediaPlay(rawUrl, headers)
        }

        val response = fetch(source, chapterUrl, source.url)
        val ctx = AnalyzeContext(source).apply {
            baseUrl = response.url
            html = response.body
            url = response.url
            result = response.body
            this.chapterTitle = chapterTitle
            book["bookUrl"] = bookUrl
            book["durChapterTitle"] = chapterTitle
            book["durChapterUrl"] = chapterUrl
            book["durChapterIndex"] = 0
            extra.forEach { (k, v) -> book[k] = v }
        }
        source.ruleContent["init"]?.takeIf { it.isNotBlank() }?.let {
            ctx.result = AnalyzeRule.create(ctx).get(it)
        }
        val text = AnalyzeRule.create(ctx).getString(contentRule)
        var url = extractMediaUrl(text, response.url, sourceRegex)
        if (url.isBlank() && sourceRegex.isNotBlank()) {
            url = extractMediaUrl(response.body, response.url, sourceRegex)
        }
        if (url.isBlank()) {
            if (text.isNotBlank()) {
                // 规则明确返回了提示文案（如“需登录”），不要把整段文案继续当作 URL 丢给播放器。
                val note = text.trim().take(300)
                return@runCatching MediaPlay("", headers, note)
            }
            // 规则没有产出内容时，兜底从播放页 HTML 里找媒体地址
            url = extractMediaUrl(response.body, response.url, sourceRegex)
        }
        MediaPlay(url, headers, if (url.isBlank()) "没有从书源规则中解析到可播放的媒体地址" else "")
    }.getOrElse { MediaPlay("", emptyMap()) }

    /** 兼容旧命名：取有声书/短剧的播放地址。 */
    fun mediaPlayUrl(source: BookSource, chapterUrl: String, chapterTitle: String): String =
        mediaUrl(source, chapterUrl, chapterTitle).url

    private fun isDirectMedia(url: String): Boolean {
        val path = url.substringBefore('#').substringBefore('?').lowercase()
        return path.endsWith(".mp3") || path.endsWith(".m4a") || path.endsWith(".aac") ||
            path.endsWith(".wav") || path.endsWith(".ogg") || path.endsWith(".flac") ||
            path.endsWith(".mp4") || path.endsWith(".m3u8") || path.endsWith(".flv") ||
            path.endsWith(".mkv") || path.endsWith(".webm")
    }

    private fun extractMediaUrl(raw: String, base: String, sourceRegex: String = ""): String {
        var text = raw.trim()
        if (text.isBlank()) return ""
        // JSON 里的转义斜杠：https:\/\/cdn.example.com\/a.m3u8
        text = text.replace("\\/", "/")
        if (sourceRegex.isNotBlank()) {
            runCatching {
                val m = Regex(sourceRegex).find(text)
                val hit = m?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: m?.value.orEmpty()
                if (hit.isNotBlank()) {
                    val cleaned = cleanUrlCandidate(hit, base)
                    if (cleaned.isNotBlank() && !looksLikeImage(cleaned)) return cleaned
                }
            }
        }
        val candidates = Regex("""https?://[^\s"'<>\\]+""").findAll(text)
            .map { cleanUrlCandidate(it.value, base) }
            .filter { it.isNotBlank() && !looksLikeImage(it) && !looksLikePage(it) }
            .toList()
        val best = candidates.firstOrNull { c ->
            val lc = c.substringBefore('?').lowercase()
            lc.endsWith(".mp3") || lc.endsWith(".m4a") || lc.endsWith(".aac") || lc.endsWith(".wav") ||
                lc.endsWith(".ogg") || lc.endsWith(".flac") || lc.endsWith(".mp4") || lc.endsWith(".m3u8") ||
                lc.endsWith(".flv") || lc.endsWith(".mkv") || lc.endsWith(".webm") ||
                lc.contains("m3u8") || lc.contains("/play") || lc.contains("video")
        } ?: candidates.firstOrNull()
        if (best != null) return best
        // 纯相对路径或整段就是地址
        val oneLine = text.lines().map { it.trim() }.firstOrNull { it.isNotBlank() && !it.contains('<') }.orEmpty()
        if (oneLine.startsWith("/") || oneLine.startsWith("http")) return cleanUrlCandidate(oneLine, base)
        val jsonUrl = Regex("""(?i)"(?:url|playUrl|play_url|src|audio|video|m3u8)"\s*:\s*"([^"]+)" """.trim())
            .find(text)?.groupValues?.getOrNull(1).orEmpty()
        if (jsonUrl.isNotBlank()) return cleanUrlCandidate(jsonUrl, base)
        return ""
    }

    private fun cleanUrlCandidate(raw: String, base: String): String {
        var s = raw.trim()
        // 去掉 Markdown/标点尾巴与书源里常见的 ### 分隔符
        while (s.isNotEmpty() && (s.last() in "\"'“”‘’）)。，,;；#、]" || s.endsWith("###"))) {
            if (s.endsWith("###")) { s = s.dropLast(3); continue }
            s = s.dropLast(1)
        }
        if (s.startsWith("//")) s = "https:$s"
        if (s.startsWith("/")) s = absolute(s, base)
        return s
    }

    private fun looksLikeImage(url: String): Boolean {
        val p = url.substringBefore('?').lowercase()
        return p.endsWith(".jpg") || p.endsWith(".jpeg") || p.endsWith(".png") ||
            p.endsWith(".webp") || p.endsWith(".gif") || p.endsWith(".svg") || p.endsWith(".ico")
    }

    private fun looksLikePage(url: String): Boolean {
        val p = url.substringBefore('?').lowercase()
        return p.endsWith(".html") || p.endsWith(".htm") || p.endsWith(".php") ||
            p.contains("/api/book/") && !p.contains("play")
    }

    // ------------------------------------------------------------------ URL 规则

    private fun fetch(source: BookSource, rawUrl: String, base: String): com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.HttpResult {
        val spec = chapterRequestSpec(rawUrl)
        val resolvedUrl = if (spec != null) {
            absolute(spec.url, base).also { /* url part of spec */ }
        } else {
            absolute(rawUrl, base)
        }
        val hs = headers(source, resolvedUrl)
        if (spec != null) {
            val merged = LinkedHashMap<String, String>(hs)
            merged.putAll(spec.headers)
            val target = if (spec.url.startsWith("http")) spec.url else resolvedUrl
            return LegadoHttp.request(target, spec.method, emptyMap(), merged, spec.body)
        }
        return LegadoHttp.get(resolvedUrl, hs)
    }

    /**
     * 把书源 header 解析成请求头。
     * 关键：很多书源（如 QQ浏览器）把 header 写成 `@js:JSON.stringify({...})` 脚本，
     * 直接用 JSONObject 解析会失败，导致 Referer/UA 丢失，服务器返回 "incorrect referer"。
     * 这里先执行 @js 脚本拿到 JSON，再兜底补 Referer。
     */
    private fun headers(source: BookSource, requestUrl: String = ""): Map<String, String> {
        fun parseJson(text: String): Map<String, String> = runCatching {
            val obj = JSONObject(text)
            obj.keys().asSequence().associateWith { obj.optString(it) }
                .filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())

        val raw = source.header.trim()
        val parsed = when {
            raw.isBlank() -> emptyMap()
            raw.startsWith("@js:", true) || raw.startsWith("<js>", true) -> {
                val script = raw.removePrefix("@js:").removePrefix("<js>").removeSuffix("</js>").trim()
                val ctx = AnalyzeContext(source).apply {
                    url = requestUrl
                    baseUrl = source.url
                }
                val out = runCatching { JsEngine.string(AnalyzeRule.create(ctx).get("@js:$script")) }
                    .getOrDefault("")
                parseJson(out)
            }
            else -> parseJson(raw)
        }.toMutableMap()

        // 兜底 Referer：书源站点自己的首页，兼容需要校验来源的服务器
        if (!parsed.keys.any { it.equals("referer", true) }) {
            parsed["Referer"] = source.url.ifBlank { requestUrl }
        }
        return parsed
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

    /** 章节 URL 可能是 "url,{method/body/headers}" 形式，只把 url 部分绝对化，保留选项串。 */
    private fun absoluteChapter(raw: String, base: String): String {
        val text = raw.trim()
        val comma = text.indexOf(",{")
        if (comma > 0 && text.endsWith("}")) {
            val head = absolute(text.substring(0, comma).trim(), base)
            return head + text.substring(comma)
        }
        return absolute(text, base)
    }

    /** 解析 "url,{...}" 形式的章节 URL；不是该形式时返回 null。 */
    private fun chapterRequestSpec(raw: String): RequestSpec? {
        val comma = raw.indexOf(",{")
        if (comma <= 0 || !raw.trim().endsWith("}")) return null
        val url = raw.substring(0, comma).trim()
        val jsonText = raw.substring(comma + 1).trim()
        val opt = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val method = opt.optString("method", "GET").uppercase().takeIf { it.isNotBlank() } ?: "GET"
        // body 可能是字符串或对象
        val bodyObj = opt.opt("body")
        val body = when (bodyObj) {
            is String -> bodyObj.takeIf { it.isNotBlank() }
            is org.json.JSONObject -> bodyObj.toString()
            else -> null
        }
        val hs = LinkedHashMap<String, String>()
        opt.optJSONObject("headers")?.let { h ->
            h.keys().forEach { k -> hs[k] = h.optString(k) }
        }
        opt.optString("charset").takeIf { it.isNotBlank() }?.let { hs["charset"] = it }
        return RequestSpec(url, method, body, hs)
    }

    private fun absolute(url: String, base: String): String {
        if (url.isBlank()) return ""
        if (url.startsWith("http://", true) || url.startsWith("https://", true)) return url
        return runCatching {
            URL(URL(base), url).toString()
        }.getOrDefault(url)
    }
}
