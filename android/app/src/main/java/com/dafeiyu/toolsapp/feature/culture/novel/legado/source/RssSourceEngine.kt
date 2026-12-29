package com.dafeiyu.toolsapp.feature.culture.novel.legado.source

import com.dafeiyu.toolsapp.feature.culture.novel.NovelKit
import com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.AnalyzeContext
import com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.AnalyzeRule
import com.dafeiyu.toolsapp.feature.culture.novel.legado.rule.LegadoHttp
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import org.json.JSONObject
import java.net.URL

data class RssArticle(
    val title: String,
    val link: String,
    val pubDate: String = "",
    val image: String = "",
)

data class RssArticleDetail(val title: String, val content: String)

/**
 * 订阅源（RSS）解析引擎。复用 Legado 的规则解析器：
 * - 有 ruleArticles 的订阅源，按列表规则解析文章列表
 * - 标准 RSS（无 ruleArticles）用默认 RSS XML 解析
 * - 详情用 ruleDescription（描述）或 ruleContent（内容）规则
 */
object RssSourceEngine {

    /** 订阅源复用书源规则解析器时，临时转成一个只有 header/url 的 BookSource。 */
    private fun toBookSource(s: RssSource): BookSource = BookSource(
        name = s.name, url = s.url, type = 0, group = s.group, order = s.order, weight = 0,
        searchUrl = "", header = s.header, loginUrl = "", bookUrlPattern = "",
        ruleSearch = emptyMap(), ruleBookInfo = emptyMap(),
        ruleToc = emptyMap(), ruleContent = emptyMap(), raw = s.raw,
    )

    fun articles(s: RssSource): List<RssArticle> = runCatching {
        val response = LegadoHttp.get(s.url, headers(s))
        if (s.ruleArticles.isBlank()) {
            parsePlainRss(response.body)
        } else {
            val ctx = AnalyzeContext(toBookSource(s)).apply {
                baseUrl = response.url
                html = response.body
                url = response.url
                result = response.body
            }
            val list = AnalyzeRule.create(ctx).getList(s.ruleArticles)
            list.mapNotNull { item ->
                val r = AnalyzeRule.create(ctx).setResult(item)
                val title = NovelKit.cleanInline(r.getStringFirst(s.ruleTitle))
                    .replace("\n", " ").trim()
                val link = absolute(r.getStringFirst(s.ruleLink).trim(), response.url)
                if (title.isBlank() || link.isBlank()) null else RssArticle(
                    title = title,
                    link = link,
                    pubDate = NovelKit.cleanInline(r.getStringFirst(s.rulePubDate)).trim(),
                    image = absolute(r.getStringFirst(s.ruleImage).trim(), response.url),
                )
            }
        }
    }.getOrDefault(emptyList())

    /** 解析文章详情：优先描述规则，其次内容规则；两者都没有则返回空（由 UI 提示打开原网页）。 */
    fun detail(s: RssSource, link: String, title: String): RssArticleDetail = runCatching {
        val response = LegadoHttp.get(link, headers(s))
        val ctx = AnalyzeContext(toBookSource(s)).apply {
            baseUrl = response.url
            html = response.body
            url = response.url
            result = response.body
        }
        val rule = when {
            s.ruleDescription.isNotBlank() -> s.ruleDescription
            s.ruleContent.isNotBlank() -> s.ruleContent
            else -> ""
        }
        val content = if (rule.isBlank()) "" else {
            val text = AnalyzeRule.create(ctx).getString(rule)
            // 规则可能返回 HTML 片段，转成可阅读的纯文本
            if (text.contains('<') && text.contains('>')) NovelKit.cleanInline(text) else text
        }
        RssArticleDetail(title, content.trim())
    }.getOrDefault(RssArticleDetail(title, ""))

    /** 标准 RSS 源：只填了 sourceName/sourceUrl，用默认 RSS XML 解析。 */
    private fun parsePlainRss(xml: String): List<RssArticle> = runCatching {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        doc.select("item").mapNotNull { item ->
            val title = item.selectFirst("title")?.text()?.trim().orEmpty()
            val link = item.selectFirst("link")?.text()?.trim().orEmpty()
            val pubDate = item.selectFirst("pubDate")?.text()?.trim().orEmpty()
            if (title.isBlank() || link.isBlank()) null else RssArticle(title, link, pubDate, "")
        }
    }.getOrDefault(emptyList())

    private fun headers(s: RssSource): Map<String, String> {
        val raw = s.header.trim()
        val parsed = when {
            raw.isBlank() -> emptyMap()
            else -> runCatching {
                val obj = JSONObject(raw)
                obj.keys().asSequence().associateWith { obj.optString(it) }
                    .filterValues { it.isNotBlank() }
            }.getOrDefault(emptyMap())
        }.toMutableMap()
        if (parsed.keys.none { it.equals("referer", true) }) {
            parsed["Referer"] = s.url
        }
        return parsed
    }

    private fun absolute(url: String, base: String): String {
        if (url.isBlank()) return ""
        if (url.startsWith("http://", true) || url.startsWith("https://", true)) return url
        return runCatching { URL(URL(base), url).toString() }.getOrDefault(url)
    }
}
