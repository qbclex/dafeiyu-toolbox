package com.dafeiyu.toolsapp.feature.files.books

import java.net.URLEncoder

/**
 * 搜书 —— `qld.g` 屏 + `kd` 搜索抓取 + `p7` 详情解析。
 * 站点固定 https://zxcs.zip：搜索页 /search?q=&page=，详情页 /book/{id}.html，
 * 封面 /images/cover/{id}.jpg；详情页提供 *.txt 下载直链。
 */

data class BookItem(
    val id: String,
    val title: String,
    val description: String,
    val updated: String,
    val coverUrl: String,
)

data class BookDetail(
    val id: String,
    val title: String,
    val author: String,
    val proofreader: String,
    val introduction: String,
    val wordCount: String,
    val status: String,
    val txtSize: String,
    val category: String,
    val downloadUrl: String,
)

object BookKit {
    const val BASE = "https://zxcs.zip"
    const val SEARCH_PATH = "/search"
    const val BOOK_PATH = "/book/"
    const val COVER_PATH = "https://zxcs.zip/images/cover/"
    const val TITLE = "搜书"
    const val SEARCH_HINT = "输入书名、作者或关键词"
    const val SEARCH_ACTION = "搜索"
    const val VIEW_DETAIL = "查看书籍详情"
    const val LOAD_FAIL = "搜书页面暂时不可用，请稍后重试"
    const val EMPTY_RESULT = "换个关键词再试试"
    const val DETAIL_INCOMPLETE = "书籍详情不完整，请重试"
    const val DETAIL_MISSING = "未找到这本书的详情"
    const val DOWNLOAD_TXT = "下载 TXT"
    const val DOWNLOAD_STARTED = "已交给系统下载"
    const val BACK = "返回"
    const val PAGE = "第"
    const val PREV = "上一页"
    const val NEXT = "下一页"
    const val AUTHOR = "作者"
    const val PROOFREADER = "校对"
    const val INTRO = "内容简介"
    const val WORDS = "字数"
    const val STATUS = "状态"
    const val TXT_SIZE = "TXT大小"
    const val CATEGORY = "分类"

    fun searchUrl(query: String, page: Int): String =
        "$BASE$SEARCH_PATH?q=${URLEncoder.encode(query.trim(), "UTF-8")}&page=${page.coerceAtLeast(1)}"

    fun detailUrl(id: String): String = "$BASE$BOOK_PATH$id.html"

    fun coverUrl(id: String): String = "$COVER_PATH$id.jpg"

    fun parseSearch(html: String): List<BookItem> {
        val anchors = Regex("<a\\b[^>]*href=[\"']/book/(\\d+)\\.html[\"'][^>]*>", RegexOption.IGNORE_CASE)
            .findAll(html).toList()
        val seen = LinkedHashSet<String>()
        val items = mutableListOf<BookItem>()
        for (anchor in anchors) {
            val id = anchor.groupValues[1]
            if (!seen.add(id)) continue
            val start = (anchor.range.first - 300).coerceAtLeast(0)
            val end = (anchor.range.last + 900).coerceAtMost(html.length)
            val window = html.substring(start, end)
            val title = extractTitle(window, id)
            val description = regexGroup(window, "tile-description[^>]*>([\\s\\S]*?)</")
            val updated = Regex("datetime=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                .find(window)?.groupValues?.get(1).orEmpty()
            val cover = regexGroup(window, "images/cover/(\\d+)\\.jpg")
                .ifBlank { id }
            items += BookItem(
                id = id,
                title = title,
                description = RssLike.clean(description),
                updated = updated,
                coverUrl = if (cover == id) coverUrl(id) else "$COVER_PATH$cover.jpg",
            )
        }
        return items
    }

    fun parseDetail(html: String, id: String): BookDetail? {
        if (html.isBlank()) return null
        val title = firstOf(
            regexGroup(html, "<h2[^>]*>([\\s\\S]*?)</h2>"),
            regexGroup(html, "<h1[^>]*>([\\s\\S]*?)</h1>"),
            regexGroup(html, "<title[^>]*>([\\s\\S]*?)</title>").substringBefore('_'),
        ).let(RssLike::clean)
        val author = labelled(html, "作者")
        val intro = regexGroup(html, "内容简介[\\s\\S]{0,160}?<p[^>]*>([\\s\\S]*?)</p>")
            .ifBlank { regexGroup(html, "内容简介[：:]?\\s*([\\s\\S]{0,600}?)</") }
        val download = Regex("href=[\"']([^\"']+(?:\\.txt|download\\.zxcs\\.zip[^\"']*))[\"']", RegexOption.IGNORE_CASE)
            .findAll(html).map { it.groupValues[1] }
            .firstOrNull { it.contains("download.zxcs.zip", true) || it.endsWith(".txt", true) }
            .orEmpty()
        if (title.isBlank() && author.isBlank() && download.isBlank()) return null
        return BookDetail(
            id = id,
            title = title.ifBlank { "未知书名" },
            author = author,
            proofreader = labelled(html, "校对"),
            introduction = RssLike.clean(intro),
            wordCount = labelled(html, "字数"),
            status = labelled(html, "状态"),
            txtSize = labelled(html, "TXT大小"),
            category = Regex("href=[\"']/tag/[^\"']*[\"'][^>]*>([\\s\\S]*?)</a>", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)?.let(RssLike::clean).orEmpty(),
            downloadUrl = absolutize(BASE, download),
        )
    }

    fun sanitizeFileName(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1f]"), "_").trim().ifEmpty { "book" }

    fun txtFileName(detail: BookDetail): String = sanitizeFileName(
        if (detail.author.isBlank()) detail.title else "${detail.title}_${detail.author}"
    ) + ".txt"

    private fun labelled(html: String, label: String): String =
        regexGroup(html, "${Regex.escape(label)}[：:]\\s*([^<\\n]{1,60})").trim()

    private fun extractTitle(window: String, id: String): String {
        val h3 = regexGroup(window, "<h3[^>]*>([\\s\\S]*?)</h3>")
        if (h3.isNotBlank()) return RssLike.clean(h3)
        val anchorText = Regex("href=[\"']/book/$id\\.html[\"'][^>]*>([\\s\\S]*?)</a>", RegexOption.IGNORE_CASE)
            .find(window)?.groupValues?.get(1).orEmpty()
        return RssLike.clean(anchorText)
    }

    private fun regexGroup(source: String, pattern: String): String =
        Regex(pattern, RegexOption.IGNORE_CASE).find(source)?.groupValues?.get(1)?.trim().orEmpty()

    private fun firstOf(vararg values: String): String = values.firstOrNull { it.isNotBlank() }.orEmpty()

    fun absolutize(base: String, href: String): String = when {
        href.isBlank() -> ""
        href.startsWith("http://") || href.startsWith("https://") -> href
        href.startsWith("//") -> "https:$href"
        href.startsWith("/") -> base + href
        else -> "$base/$href"
    }
}

/** 与 RSS 共用的 HTML 清洗，避免两个包互相依赖。 */
internal object RssLike {
    fun clean(html: String): String = html
        .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace(Regex("\\s+"), " ")
        .trim()
}
