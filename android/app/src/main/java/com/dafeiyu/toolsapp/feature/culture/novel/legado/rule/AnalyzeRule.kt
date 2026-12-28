package com.dafeiyu.toolsapp.feature.culture.novel.legado.rule

import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSource
import com.jayway.jsonpath.JsonPath
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.ScriptableObject
import org.w3c.dom.NodeList
import org.xml.sax.InputSource
import java.io.StringReader
import java.net.URLEncoder
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.xpath.XPathConstants
import javax.xml.xpath.XPathFactory

/** 一次规则求值需要的上下文；同一本书的搜索/目录/正文可以共享 java.put 的临时变量。 */
class AnalyzeContext(val source: BookSource) {
    var result: Any? = null
    var baseUrl: String = source.url
    var key: String = ""
    var page: Int = 1
    var html: String = ""
    var url: String = ""
    var chapterIndex: Int = 0
    var chapterTitle: String = ""
    var jsLibInjected: Boolean = false
    val store = mutableMapOf<String, Any?>()
    val book = LinkedHashMap<String, Any?>()
    val scope: Scriptable = JsEngine.newScope()
}

/**
 * 精简但覆盖主流 Legado 语法的规则解析器。
 * 支持：JSONPath、CSS、Legado 选择器链、XPath、正则替换、模板变量、
 * <js>..</js> 与 @js: 脚本、&& / || 组合。
 */
class AnalyzeRule private constructor(val ctx: AnalyzeContext) {

    private val bridge = JavaBridge(this, ctx.store)

    companion object {
        private val ATTR_NAMES = setOf(
            "href", "src", "alt", "title", "value", "content", "id", "name",
            "data-original", "data-src", "data-echo", "data-url", "data-bid",
            "data-cid", "data-id", "srcset", "style", "rel", "data-original-src",
        )

        fun create(source: BookSource) = AnalyzeRule(AnalyzeContext(source))
        fun create(ctx: AnalyzeContext) = AnalyzeRule(ctx)
    }

    fun setResult(value: Any?): AnalyzeRule {
        ctx.result = JsEngine.toKotlin(value)
        return this
    }

    fun getString(rule: String?): String = JsEngine.string(get(rule.orEmpty()))

    /** 取规则的第一个结果。用于书名/作者/URL 等单值字段：
     *  规则如 tag.a@href 常命中多个元素，getString 会把它们用换行拼起来，
     *  导致 URL 变成一长串拼接值而请求失败。 */
    fun getStringFirst(rule: String?): String {
        // 空规则必须返回空：get("") 语义是「返回当前 result」，会把整个页面当成一个字段值
        if (rule.isNullOrBlank()) return ""
        val v = JsEngine.toKotlin(get(rule))
        return when (v) {
            is List<*> -> v.firstNotNullOfOrNull { it?.let { x -> JsEngine.string(x).takeIf { s -> s.isNotBlank() } } }.orEmpty()
            is Map<*, *> -> v.values.firstNotNullOfOrNull { it?.let { x -> JsEngine.string(x).takeIf { s -> s.isNotBlank() } } }.orEmpty()
            else -> JsEngine.string(v)
        }
    }

    fun getList(rule: String?): List<Any?> {
        if (rule.isNullOrBlank()) return emptyList()
        return when (val v = get(rule)) {
            null -> emptyList()
            is List<*> -> v
            else -> listOf(v)
        }
    }

    fun get(rule: String): Any? {
        var text = rule.trim()
        if (text.isEmpty()) return ctx.result

        // @put:{key:path,key2:path2}：把当前条目的字段暂存到 store，供后续 {{@get:{key}}} 或 {{book.xxx}} 使用
        val putStart = text.indexOf("@put:{")
        if (putStart >= 0) {
            val putEnd = text.indexOf('}', putStart + 6)
            if (putEnd > putStart + 6) {
                val item = ctx.result
                text.substring(putStart + 6, putEnd).split(',').forEach { pair ->
                    val idx = pair.indexOf(':')
                    if (idx > 0) {
                        val k = pair.substring(0, idx).trim()
                        val path = pair.substring(idx + 1).trim()
                        if (k.isNotEmpty() && path.isNotEmpty()) {
                            val v = runCatching { AnalyzeRule(ctx).setResult(item).get(path) }.getOrNull()
                            if (v != null) {
                                val s = JsEngine.string(v)
                                ctx.store[k] = v
                                JsEngine.put(ctx.scope, k, s)
                            }
                        }
                    }
                }
                text = (text.substring(0, putStart) + text.substring(putEnd + 1)).trim()
                if (text.isEmpty()) return item
            }
        }

        text = templates(text)

        // <js> 代码块：先执行，把返回值作为后续规则的输入
        val jsBlock = Regex("(?s)<js>(.*?)</js>").find(text)
        if (jsBlock != null) {
            val output = runJs(jsBlock.groupValues[1], ctx.result)
            val rest = text.removeRange(jsBlock.range).trim()
            if (rest.isEmpty()) return output
            ctx.result = output
            text = rest
        }

        // @js: 后置脚本：前缀先跑正则替换/选择器链，再把结果交给 JS
        val jsAt = indexOfOutside(text, "@js:")
        val rulePart = if (jsAt >= 0) text.substring(0, jsAt).trim() else text
        val base = if (rulePart.isEmpty()) ctx.result else evalRulePart(rulePart)
        if (jsAt >= 0) return runJs(text.substring(jsAt + 4), base)
        return base
    }

    private fun evalRulePart(text: String): Any? {
        // 正则替换：##正则##替换
        val first = text.indexOf("##")
        if (first >= 0) {
            val second = text.indexOf("##", first + 2)
            if (second > first) {
                val prefix = text.substring(0, first).trim()
                val pattern = text.substring(first + 2, second)
                var replacement = text.substring(second + 2)
                // Legado 规则常写成 ##正则##$1###@js:，末尾的 ###/## 只是分隔符
                if (replacement.endsWith("###")) replacement = replacement.dropLast(3)
                else if (replacement.endsWith("##")) replacement = replacement.dropLast(2)
                val base = if (prefix.isEmpty()) ctx.result else chain(prefix)
                return regexReplace(base, pattern, replacement)
            }
        }
        return chain(text)
    }

    // -------------------------------------------------------------- 组合规则

    private fun chain(text: String): Any? {
        var t = text.trim()
        // 前缀里的 @ 是语法标记，不是链式分隔符
        if (t.startsWith("@css:", true)) t = "__css__" + t.removePrefix("@css:")
        else if (t.startsWith("@XPath:", true)) t = "__xpath__" + t.removePrefix("@XPath:")
        val parts = splitTop(t, '@')
        var current = ctx.result
        parts.forEach { part ->
            val token = part.trim()
            if (token.isEmpty()) return@forEach
            current = token(token, current)
        }
        return current
    }

    private fun token(text: String, input: Any?): Any? {
        val t = text.trim()
        if (t.isEmpty()) return input

        if (t.startsWith("get:{")) {
            val end = t.indexOf('}')
            if (end > 5) {
                val key = t.substring(5, end).trim()
                return ctx.store[key]
            }
        }

        val orParts = splitTop(t, '|').filter { it.isNotBlank() }
        if (orParts.size > 1) {
            // || 表示依次尝试，取第一个非空结果
            return orParts.firstNotNullOfOrNull { part ->
                val v = token(part, input)
                if (isBlankResult(v)) null else v
            }
        }

        val andParts = splitTop(t, '&').filter { it.isNotBlank() }
        if (andParts.size > 1) {
            val out = ArrayList<Any?>()
            andParts.forEach { part ->
                val v = token(part, input)
                if (v is List<*>) out.addAll(v) else if (!isBlankResult(v)) out.add(v)
            }
            return out
        }

        // $1 / $2 引用正则捕获组
        if (t.matches(Regex("\\$\\d+"))) {
            val idx = t.substring(1).toIntOrNull() ?: return null
            return (input as? List<*>)?.getOrNull(idx)
        }

        val (base, modifier) = splitModifier(t)
        var value = when {
            base.startsWith("__css__") -> css(nodes(input), base.removePrefix("__css__").trim())
            base.startsWith("@css:") -> css(nodes(input), base.removePrefix("@css:").trim())
            base.startsWith("__xpath__") || base.startsWith("@XPath:") || base.startsWith("//") ->
                xpath(input, base.removePrefix("__xpath__").removePrefix("@XPath:").trim())
            base.startsWith("$") -> jsonPath(input, base)
            isLiteral(base) -> base
            base.startsWith(":") -> regexGroups(input, base.removePrefix(":"))
            isAttributeName(base) -> attribute(nodes(input), base)
            else -> selector(input, base)
        }
        if (modifier != null) value = applyModifier(value, modifier)
        return value
    }

    private fun isBlankResult(v: Any?): Boolean = when (v) {
        null -> true
        is String -> v.isBlank()
        is List<*> -> v.isEmpty()
        else -> false
    }

    // -------------------------------------------------------------- 选择器

    private fun selector(input: Any?, token: String): Any? {
        val t = token.trim()
        if (t.equals("text", true)) return textOf(input)
        if (t.equals("html", true) || t.equals("all", true)) return htmlOf(input)
        if (t.equals("textNodes", true)) return textNodes(input)

        val css = when {
            t.startsWith("tag.", true) -> t.substring(4)
            t.startsWith("class.", true) -> "." + t.substring(6)
            t.startsWith("id.", true) -> "#" + t.substring(3)
            else -> t
        }
        return css(nodes(input), css)
    }

    private fun css(input: List<Any?>, query: String): Any? {
        if (query.isBlank()) return input
        // 老书源常写 class.X，但站点把类名改成了 X2/X3（如 DivTd -> DivTd3）。
        // 精确匹配不到时，回退到「class 包含」以适配过时规则（比原版 legado 更宽容）。
        var effectiveQuery = query
        if (query.matches(Regex("\\.[\\w-]+")) && selectCss(input, query).isEmpty()) {
            effectiveQuery = "[class*=${query.removePrefix(".")}]"
        }
        val out = selectCss(input, effectiveQuery)
        return when (out.size) {
            0 -> emptyList<Any?>()
            1 -> out[0]
            else -> out
        }
    }

    /** 在给定节点集合上执行 CSS 选择器，返回命中的节点列表。 */
    private fun selectCss(input: List<Any?>, query: String): List<Any?> {
        val out = ArrayList<Any?>()
        input.forEach { node ->
            when (node) {
                is Element -> runCatching {
                    // legado 的 tag./class. 规则作用于当前节点时也应命中自身；
                    // Jsoup element.select() 不含自身，会导致 tag.a@href 在 <a> 上取不到值。
                    if (node.`is`(query)) out.add(node)
                    out.addAll(node.select(query))
                }
                is String -> if (looksHtml(node)) {
                    runCatching { out.addAll(Jsoup.parse(node).select(query)) }
                } else {
                    out.add(node)
                }
                else -> out.add(node)
            }
        }
        return out
    }

    private fun isLiteral(t: String): Boolean =
        t.startsWith("http://", true) || t.startsWith("https://", true) ||
            t.startsWith("/") && !t.startsWith("//") || t.startsWith("./") ||
            t.startsWith("?") || t.contains("?") && !t.contains("[")

    private fun isAttributeName(name: String): Boolean =
        ATTR_NAMES.contains(name.lowercase()) || name.startsWith("data-")

    private fun attribute(input: List<Any?>, name: String): Any? {
        val out = ArrayList<Any?>()
        input.forEach { node ->
            when (node) {
                is Element -> out.add(node.attr(name))
                is String -> out.add(node)
                else -> out.add(node)
            }
        }
        return when (out.size) {
            0 -> emptyList<Any?>()
            1 -> out[0]
            else -> out
        }
    }

    private fun regexGroups(input: Any?, pattern: String): Any? {
        val texts: List<String> = when (input) {
            is String -> listOf(input)
            is List<*> -> input.map { JsEngine.string(it) }
            else -> listOf(JsEngine.string(input))
        }
        val out = ArrayList<List<String>>()
        texts.forEach { text ->
            runCatching {
                Regex(pattern).findAll(text).forEach { m ->
                    out.add(listOf(m.groupValues[0]) + m.groupValues.drop(1))
                }
            }
        }
        // 单个匹配时直接展开为捕获组，方便 $1/$2 取值
        return if (out.size == 1) out[0] else out
    }

    private fun textOf(input: Any?): Any? = when (input) {
        is Element -> input.text()
        is String -> input
        is List<*> -> input.map(::textOf)
        else -> input?.toString().orEmpty()
    }

    private fun htmlOf(input: Any?): Any? = when (input) {
        is Element -> input.html()
        is String -> input
        is List<*> -> input.map(::htmlOf)
        else -> input?.toString().orEmpty()
    }

    private fun textNodes(input: Any?): Any? = when (input) {
        is Element -> input.textNodes().map { it.text() }.filter { it.isNotBlank() }
        is String -> listOf(input)
        is List<*> -> input.flatMap { textNodes(it) as? List<*> ?: listOf(textNodes(it)) }
        else -> emptyList<Any?>()
    }

    private fun nodes(input: Any?): List<Any?> = when (input) {
        null -> emptyList()
        is Element -> listOf(input)
        is org.jsoup.nodes.Document -> listOf(input)
        is org.jsoup.select.Elements -> input.toList()
        is List<*> -> input.flatMap(::nodes)
        is Map<*, *> -> listOf(input)
        is String -> if (looksHtml(input)) listOf(Jsoup.parse(input)) else listOf(input)
        else -> listOf(input)
    }

    private fun looksHtml(s: String): Boolean =
        s.length > 4 && s.contains('<') && s.contains('>') &&
            Regex("</?[a-zA-Z][\\w-]*(\\s|>|/)").containsMatchIn(s.take(4096))

    private fun applyModifier(value: Any?, modifier: String): Any? {
        val list = if (value is List<*>) value else listOf(value)
        return when {
            modifier.startsWith("[") && modifier.endsWith("]") -> {
                val range = modifier.substring(1, modifier.length - 1)
                val parts = range.split(":").map { it.trim() }
                if (parts.size == 2) {
                    val from = parts[0].toIntOrNull() ?: 0
                    val to = parts[1].toIntOrNull() ?: list.size
                    val start = if (from < 0) (list.size + from).coerceAtLeast(0) else from.coerceAtMost(list.size)
                    val end = if (to < 0) (list.size + to).coerceAtLeast(0) else to.coerceAtMost(list.size)
                    if (from < 0 && to < 0 || from > to) list.asReversed().let { it.subList(start, end) } else list.subList(start, end)
                } else {
                    val i = range.toIntOrNull() ?: 0
                    list.getOrNull(if (i < 0) list.size + i else i)
                }
            }
            modifier.startsWith("!") -> {
                val skip = modifier.substring(1).toIntOrNull() ?: -1
                list.filterIndexed { i, _ -> i != skip }
            }
            modifier.matches(Regex("-?\\d+")) -> list.getOrNull(modifier.toInt())
            else -> value
        }
    }

    private fun splitModifier(token: String): Pair<String, String?> {
        // 结尾的 .0 / !0 / [-1:0] 视为索引修饰；其它情况保持原样
        val m = Regex("(?:\\.(\\d+)|!(\\d+)|\\[([\\d:-]+)\\])$").find(token) ?: return token to null
        val head = token.removeRange(m.range)
        if (head.isBlank()) return token to null
        val modifier = when {
            m.groupValues[2].isNotBlank() -> "!" + m.groupValues[2]
            m.groupValues[3].isNotBlank() -> "[" + m.groupValues[3] + "]"
            else -> m.groupValues[1]
        }
        return head to modifier
    }

    // -------------------------------------------------------------- JSON / XPath

    private fun jsonPath(input: Any?, path: String): Any? {
        val json = when (input) {
            is String -> input.trim()
            is Map<*, *> -> org.json.JSONObject(input).toString()
            is Collection<*> -> org.json.JSONArray(input).toString()
            else -> input?.toString().orEmpty()
        }
        if (json.isEmpty() || !(json.startsWith("{") || json.startsWith("["))) return null
        return runCatching {
            val config = com.jayway.jsonpath.Configuration.defaultConfiguration()
                .addOptions(com.jayway.jsonpath.Option.SUPPRESS_EXCEPTIONS)
            val v = JsonPath.parse(json, config).read<Any>(path) as Any?
            when (v) {
                is Collection<*> -> v.toList()
                else -> v
            }
        }.getOrNull()
    }

    private fun xpath(input: Any?, path: String): Any? {
        val html = when (input) {
            is String -> input
            is Element -> input.outerHtml()
            is List<*> -> input.joinToString("") { v -> xpath(v, path)?.let { JsEngine.string(it) }.orEmpty() }
            else -> return null
        }
        if (html.isBlank()) return null
        return runCatching {
            val xml = Jsoup.parse(html, "", Parser.xmlParser()).outerHtml()
            val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }
            val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
            val nodes = XPathFactory.newInstance().newXPath().evaluate(path, doc, XPathConstants.NODESET) as NodeList
            val out = (0 until nodes.length).map { i ->
                val node = nodes.item(i)
                node.nodeValue ?: node.textContent
            }
            when (out.size) {
                0 -> emptyList<Any?>()
                1 -> out[0]
                else -> out
            }
        }.getOrNull()
    }

    // -------------------------------------------------------------- 正则 / 模板 / JS

    private fun regexReplace(base: Any?, pattern: String, replacement: String): Any? {
        val doOne: (Any?) -> Any? = { v ->
            when (v) {
                is String -> runCatching {
                    Regex(pattern).replace(v, replacement.replace("\\n", "\n"))
                }.getOrDefault(v)
                else -> v
            }
        }
        return when (base) {
            is List<*> -> base.map(doOne)
            else -> doOne(base)
        }
    }

    fun templates(text: String): String {
        var out = text
        repeat(3) {
            val m = Regex("\\{\\{([^{}]+)\\}\\}").find(out) ?: return@repeat
            val inner = m.groupValues[1].trim()
            val value = when {
                inner.equals("key", true) -> URLEncoder.encode(ctx.key, "UTF-8")
                inner.equals("page", true) -> ctx.page.toString()
                inner.equals("baseUrl", true) -> ctx.baseUrl
                inner.startsWith("book.") -> JsEngine.string(ctx.book[inner.removePrefix("book.")])
                inner.startsWith("@get:{") && inner.endsWith("}") ->
                    JsEngine.string(ctx.store[inner.removePrefix("@get:{").removeSuffix("}").trim()])
                inner.startsWith("$") -> {
                    val json = ctx.result
                    val value = AnalyzeRule.create(ctx).setResult(json).get(inner)
                    JsEngine.string(value)
                }
                else -> JsEngine.string(JsEngine.eval(ctx.scope, inner))
            }
            out = out.removeRange(m.range).replaceRange(m.range.first, m.range.first, value)
        }
        return out
    }

    private fun runJs(script: String, input: Any?): Any? {
        if (script.isBlank()) return input
        // 关键：javaToJS / objectOf 都要求当前线程已进入 Rhino Context，
        // 否则抛 "No Context associated with current Thread"。
        // 必须在整个 setup + eval 期间持有 Context（JsEngine.eval 内部会再 enter/exit，可嵌套）。
        val cx = org.mozilla.javascript.Context.enter()
        try {
            cx.languageVersion = org.mozilla.javascript.Context.VERSION_ES6
            cx.optimizationLevel = -1
            ctx.scope.let { scope ->
                // 首次运行规则前把书源自带的公共 JS 库（jsLib）注入同一个作用域
                if (!ctx.jsLibInjected) {
                    ctx.jsLibInjected = true
                    val lib = ctx.source.jsLib
                    if (lib.isNotBlank()) {
                        runCatching { cx.evaluateString(scope, lib, "jsLib", 1, null) }
                    }
                }
                ScriptableObject.putProperty(scope, "result", toJs(input, scope))
                ScriptableObject.putProperty(scope, "key", toJs(ctx.key, scope))
                ScriptableObject.putProperty(scope, "page", toJs(ctx.page, scope))
                ScriptableObject.putProperty(scope, "baseUrl", toJs(ctx.baseUrl, scope))
                ScriptableObject.putProperty(scope, "java", toJs(bridge, scope))
                ScriptableObject.putProperty(scope, "source", JsEngine.objectOf(scope, sourceVars()))
                val bookVars = LinkedHashMap<String, Any?>(ctx.book)
                if (!bookVars.containsKey("durChapterIndex")) bookVars["durChapterIndex"] = ctx.chapterIndex
                if (!bookVars.containsKey("durChapterTitle")) bookVars["durChapterTitle"] = ctx.chapterTitle
                ScriptableObject.putProperty(scope, "book", JsEngine.objectOf(scope, bookVars))
                ScriptableObject.putProperty(
                    scope, "chapter",
                    JsEngine.objectOf(scope, mapOf(
                        "index" to ctx.chapterIndex,
                        "title" to ctx.chapterTitle,
                        "url" to ctx.baseUrl,
                    )),
                )
            }
            // Legado 语义：@js: 脚本的返回值 = 最后一条表达式的值；
            // 若脚本显式给 result 赋值，则优先用 result。
            // 关键：必须用 eval(脚本文本)，因为函数体里的裸表达式不会隐式返回，
            // 而 eval 会返回最后一条表达式的值（大量书源靠这一行拼 URL）。
            val scriptLiteral = org.json.JSONObject.quote(script)
            val wrapped = """
                (function(){
                  function Map(k){ return ''; }
                  var __input = result;
                  try {
                    var __out = eval($scriptLiteral);
                    return (typeof result !== 'undefined' && result !== __input) ? result : __out;
                  } catch (e) {
                    return __input;
                  }
                })()
            """.trimIndent()
            val out = JsEngine.evalRaw(ctx.scope, wrapped)
            ctx.result = out
            return out
        } finally {
            org.mozilla.javascript.Context.exit()
        }
    }

    private fun toJs(value: Any?, scope: Scriptable): Any? =
        if (value is Scriptable) value else org.mozilla.javascript.Context.javaToJS(value, scope)

    private fun sourceVars(): Map<String, Any?> = mapOf(
        "bookSourceName" to ctx.source.name,
        "bookSourceUrl" to ctx.source.url,
        "bookSourceGroup" to ctx.source.group,
        "loginUrl" to ctx.source.loginUrl,
        "getKey" to ctx.source.key,
    )

    // -------------------------------------------------------------- 工具

    private fun indexOfOutside(text: String, marker: String): Int {
        var depth = 0
        var i = 0
        while (i <= text.length - marker.length) {
            when {
                text.startsWith("{{", i) -> { depth++; i += 2 }
                text.startsWith("}}", i) -> { depth--; i += 2 }
                depth == 0 && text.startsWith(marker, i) -> return i
                else -> i++
            }
        }
        return -1
    }

    /** 按分隔符切分，但忽略 JS 块和 {{}} 模板内部的分隔符。 */
    private fun splitTop(text: String, separator: Char): List<String> {
        val out = ArrayList<String>()
        var depth = 0
        var js = false
        val sb = StringBuilder()
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("{{", i) -> { depth++; sb.append("{{"); i += 2 }
                text.startsWith("}}", i) -> { depth--; sb.append("}}"); i += 2 }
                text.startsWith("<js>", i, ignoreCase = true) -> { js = true; sb.append(text.substring(i, i + 4)); i += 4 }
                text.startsWith("</js>", i, ignoreCase = true) -> { js = false; sb.append(text.substring(i, i + 5)); i += 5 }
                !js && depth == 0 && text[i] == separator -> {
                    if (separator == '|' && text.getOrNull(i + 1) != '|') {
                        sb.append(text[i]); i++
                    } else if (separator == '&' && text.getOrNull(i + 1) != '&') {
                        sb.append(text[i]); i++
                    } else {
                        out.add(sb.toString()); sb.setLength(0)
                        i += if (separator == '|' || separator == '&') 2 else 1
                    }
                }
                else -> { sb.append(text[i]); i++ }
            }
        }
        out.add(sb.toString())
        return out
    }
}
