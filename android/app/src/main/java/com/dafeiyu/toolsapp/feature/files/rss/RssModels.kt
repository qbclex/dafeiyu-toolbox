package com.dafeiyu.toolsapp.feature.files.rss

/**
 * RSS 阅读 —— `ky0.R` 与 `g9a`/`d9a` 实体。
 * 订阅源字段：id/url/title/description/siteUrl/iconUrl/lastFetchedAt/createdAt；
 * 文章字段：id/feedId/title/link/author/publishedAt/summary/contentHtml/imageUrl/isRead/isStarred。
 * 解析同时兼容 RSS 2.0 与 Atom，并在添加订阅时从网页 <link rel="alternate"> 自动发现。
 */

data class RssFeed(
    val id: String,
    val url: String,
    val title: String,
    val description: String = "",
    val siteUrl: String = "",
    val iconUrl: String = "",
    val lastFetchedAt: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

data class RssArticle(
    val id: String,
    val feedId: String,
    val title: String,
    val link: String,
    val author: String = "",
    val publishedAt: Long = 0,
    val summary: String = "",
    val contentHtml: String = "",
    val imageUrl: String = "",
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
)

enum class RssTab(val key: String, val label: String) {
    FEEDS("feeds", "订阅源"),
    UNREAD("unread", "未读"),
    STARRED("starred", "收藏"),
}

object RssKit {
    const val TITLE = "RSS阅读"
    const val EMPTY_FEEDS = "还没有订阅源"
    const val EMPTY_FEEDS_DESC = "粘贴 RSS / Atom 地址，或网站首页自动发现"
    const val ADD_FEED = "添加订阅"
    const val ADD_HINT = "支持 RSS / Atom 地址，也可粘贴博客首页自动发现。"
    const val URL_HINT = "https://example.com/feed.xml"
    const val URL_EMPTY = "请输入订阅地址"
    const val FETCH_FAILED = "订阅源加载失败，请检查地址或网络"
    const val NO_ARTICLES = "该订阅源还没有文章"
    const val NO_UNREAD = "没有未读文章"
    const val NO_UNREAD_DESC = "刷新订阅后会显示新文章"
    const val FEED_NO_UNREAD = "该源没有未读"
    const val TRY_ALL = "试试切换全部源"
    const val VIEW_ALL = "查看全部"
    const val SELECT_ARTICLE = "选择一篇文章开始阅读"
    const val UNKNOWN_FEED = "未知订阅源"
    const val REFRESH = "刷新"
    const val REFRESHING = "正在刷新…"
    const val MARK_ALL_READ = "全部标为已读"
    const val OPEN_BROWSER = "在浏览器打开"
    const val REMOVE = "取消订阅"
    const val STAR = "收藏"
    const val UNSTAR = "取消收藏"
    const val READ = "标为已读"
    const val UNREAD = "标为未读"
    const val FETCHED = "已更新订阅"
    const val FEED_COUNT = "篇"

    fun relativeTime(now: Long, publishedAt: Long): String {
        if (publishedAt <= 0) return ""
        val delta = (now - publishedAt).coerceAtLeast(0)
        val minute = 60_000L
        return when {
            delta < minute -> "刚刚"
            delta < 60 * minute -> "${delta / minute} 分钟前"
            delta < 24 * 60 * minute -> "${delta / (60 * minute)} 小时前"
            delta < 30L * 24 * 60 * minute -> "${delta / (24 * 60 * minute)} 天前"
            else -> java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).format(java.util.Date(publishedAt))
        }
    }

    fun unreadCount(articles: List<RssArticle>, feedId: String? = null): Int =
        articles.count { !it.isRead && (feedId == null || it.feedId == feedId) }

    fun filter(articles: List<RssArticle>, tab: RssTab, feedId: String? = null): List<RssArticle> {
        val base = when (tab) {
            RssTab.FEEDS -> articles
            RssTab.UNREAD -> articles.filter { !it.isRead }
            RssTab.STARRED -> articles.filter { it.isStarred }
        }
        return base.filter { feedId == null || it.feedId == feedId }.sortedByDescending { it.publishedAt }
    }

    fun markRead(articles: List<RssArticle>, id: String, read: Boolean = true): List<RssArticle> =
        articles.map { if (it.id == id) it.copy(isRead = read) else it }

    fun markAllRead(articles: List<RssArticle>, feedId: String? = null): List<RssArticle> =
        articles.map { if (feedId == null || it.feedId == feedId) it.copy(isRead = true) else it }

    fun toggleStar(articles: List<RssArticle>, id: String): List<RssArticle> =
        articles.map { if (it.id == id) it.copy(isStarred = !it.isStarred) else it }

    fun parseFeed(xml: String, feedId: String, fallbackUrl: String = ""): List<RssArticle> {
        val items = Regex("<item[\\s>][\\s\\S]*?</item>", RegexOption.IGNORE_CASE).findAll(xml).map { it.value }.toList()
        val entries = Regex("<entry[\\s>][\\s\\S]*?</entry>", RegexOption.IGNORE_CASE).findAll(xml).map { it.value }.toList()
        val atom = items.isEmpty()
        return (if (atom) entries else items).mapNotNull { block ->
            if (atom) parseAtomEntry(block, feedId) else parseRssItem(block, feedId)
        }
    }

    fun parseFeedMeta(xml: String, fallbackUrl: String): RssFeed? {
        val atom = xml.contains("<feed", ignoreCase = true)
        val title = textOf(xml, "title").ifBlank { fallbackUrl }
        val description = textOf(xml, if (atom) "subtitle" else "description")
        val siteUrl = if (atom) attrOf(xml, "link", "href") else textOf(xml, "link")
        val icon = textOf(xml, "icon").ifBlank { textOf(xml, "logo") }
        return RssFeed(
            id = stableId(fallbackUrl + title),
            url = fallbackUrl,
            title = stripHtml(title),
            description = stripHtml(description),
            siteUrl = siteUrl,
            iconUrl = icon,
            lastFetchedAt = System.currentTimeMillis(),
        )
    }

    fun discoverFeedUrl(html: String, baseUrl: String): String? {
        val tags = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(html)
        for (tag in tags) {
            val text = tag.value
            val type = attr(text, "type").lowercase()
            if (type.contains("rss+xml") || type.contains("atom+xml")) {
                val href = attr(text, "href")
                if (href.isNotBlank()) return absolutize(baseUrl, href)
            }
        }
        return null
    }

    fun absolutize(baseUrl: String, href: String): String = when {
        href.startsWith("http://") || href.startsWith("https://") -> href
        href.startsWith("//") -> "https:$href"
        href.startsWith("/") -> {
            val scheme = baseUrl.substringBefore("://", "https")
            val host = baseUrl.substringAfter("://").substringBefore('/')
            "$scheme://$host$href"
        }
        else -> baseUrl.substringBeforeLast('/') + "/" + href
    }

    private fun parseRssItem(block: String, feedId: String): RssArticle? {
        val title = stripHtml(textOf(block, "title"))
        val link = textOf(block, "link").ifBlank { textOf(block, "guid") }
        if (title.isBlank() && link.isBlank()) return null
        val description = textOf(block, "description").ifBlank { textOf(block, "content:encoded") }
        val image = attrOf(block, "enclosure", "url").ifBlank { attrOf(block, "media:content", "url") }
        return RssArticle(
            id = stableId(textOf(block, "guid").ifBlank { link }.ifBlank { title }),
            feedId = feedId,
            title = title.ifBlank { "(无标题)" },
            link = link.trim(),
            author = stripHtml(textOf(block, "author")).ifBlank { stripHtml(textOf(block, "dc:creator")) },
            publishedAt = parseDate(textOf(block, "pubDate").ifBlank { textOf(block, "dc:date") }),
            summary = stripHtml(description),
            contentHtml = description.trim(),
            imageUrl = image,
        )
    }

    private fun parseAtomEntry(block: String, feedId: String): RssArticle? {
        val title = stripHtml(textOf(block, "title"))
        val link = preferredAtomLink(block)
        if (title.isBlank() && link.isBlank()) return null
        val content = textOf(block, "content").ifBlank { textOf(block, "summary") }
        return RssArticle(
            id = stableId(textOf(block, "id").ifBlank { link }.ifBlank { title }),
            feedId = feedId,
            title = title.ifBlank { "(无标题)" },
            link = link,
            author = stripHtml(Regex("<author[\\s>][\\s\\S]*?</author>", RegexOption.IGNORE_CASE)
                .find(block)?.value?.let { textOf(it, "name") }.orEmpty()),
            publishedAt = parseDate(textOf(block, "published").ifBlank { textOf(block, "updated") }),
            summary = stripHtml(content),
            contentHtml = content.trim(),
            imageUrl = attrOf(block, "media:content", "url"),
        )
    }

    private fun preferredAtomLink(block: String): String {
        val links = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(block).map { it.value }.toList()
        val alternate = links.firstOrNull { attr(it, "rel").ifBlank { "alternate" } == "alternate" && attr(it, "href").isNotBlank() }
        return attr(alternate ?: links.firstOrNull().orEmpty(), "href")
    }

    private fun textOf(xml: String, tag: String): String {
        val escaped = Regex.escape(tag)
        val match = Regex("<$escaped(?:\\s[^>]*)?>([\\s\\S]*?)</$escaped>", RegexOption.IGNORE_CASE).find(xml)
        val raw = match?.groupValues?.get(1) ?: return ""
        return unwrapCdata(raw).trim()
    }

    private fun attrOf(xml: String, tag: String, name: String): String {
        val match = Regex("<${Regex.escape(tag)}\\b[^>]*>", RegexOption.IGNORE_CASE).find(xml) ?: return ""
        return attr(match.value, name)
    }

    private fun attr(tag: String, name: String): String =
        Regex("$name\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
            .find(tag)?.groupValues?.get(1)?.let(::decodeEntities).orEmpty()

    private fun unwrapCdata(text: String): String =
        Regex("<!\\[CDATA\\[([\\s\\S]*?)]]>").replace(text) { it.groupValues[1] }.trim()

    fun stripHtml(html: String): String = decodeEntities(
        html.replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<[^>]+>"), " ")
    ).replace(Regex("\\s+"), " ").trim()

    fun decodeEntities(text: String): String {
        var out = text
            .replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&apos;", "'")
            .replace("&nbsp;", " ").replace("&amp;", "&")
        out = Regex("&#x([0-9a-fA-F]+);").replace(out) { it.groupValues[1].toInt(16).toChar().toString() }
        out = Regex("&#(\\d+);").replace(out) { it.groupValues[1].toInt().toChar().toString() }
        return out
    }

    fun parseDate(text: String): Long {
        val value = text.trim()
        if (value.isEmpty()) return 0
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                val format = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                format.isLenient = true
                format.parse(value)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return runCatching { java.time.Instant.parse(value).toEpochMilli() }.getOrDefault(0)
    }

    fun stableId(seed: String): String = "a" + Integer.toHexString(seed.hashCode()) + seed.length
}
