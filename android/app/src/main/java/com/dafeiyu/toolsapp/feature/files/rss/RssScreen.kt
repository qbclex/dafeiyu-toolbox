package com.dafeiyu.toolsapp.feature.files.rss

import androidx.activity.compose.BackHandler

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.text.Html
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val PREFS = "rss_store"
private const val KEY_FEEDS = "feeds_json"
private const val KEY_ARTICLES = "articles_json"

/** RSS阅读 —— 对齐 `ky0.R`：订阅源 / 未读 / 收藏 三栏、自动发现 feed、离线缓存与已读收藏状态。 */
@Composable
fun RssScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var feeds by remember { mutableStateOf(loadFeeds(context)) }
    var articles by remember { mutableStateOf(loadArticles(context)) }
    var tab by remember { mutableStateOf(RssTab.FEEDS) }
    var selectedFeed by remember { mutableStateOf<String?>(null) }
    var selectedArticle by remember { mutableStateOf<RssArticle?>(null) }
    BackHandler(enabled = selectedArticle != null || selectedFeed != null) {
        if (selectedArticle != null) selectedArticle = null else selectedFeed = null
    }
    var urlInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }

    fun persist(newFeeds: List<RssFeed>, newArticles: List<RssArticle>) {
        feeds = newFeeds
        articles = newArticles
        saveFeeds(context, newFeeds)
        saveArticles(context, newArticles)
    }

    fun refreshAll() {
        if (busy) return
        busy = true
        status = RssKit.REFRESHING
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    var currentFeeds = feeds
                    var currentArticles = articles
                    for (feed in feeds) {
                        val xml = httpGet(feed.url)
                        val parsed = RssKit.parseFeed(xml, feed.id, feed.url)
                        currentArticles = mergeArticles(currentArticles, parsed)
                        currentFeeds = currentFeeds.map {
                            if (it.id == feed.id) it.copy(lastFetchedAt = System.currentTimeMillis()) else it
                        }
                    }
                    currentFeeds to currentArticles
                }
            }
            result.onSuccess { (newFeeds, newArticles) ->
                persist(newFeeds, newArticles)
                status = RssKit.FETCHED
            }.onFailure { status = RssKit.FETCH_FAILED }
            busy = false
        }
    }

    fun addFeed() {
        val input = urlInput.trim()
        if (input.isEmpty()) {
            toast(context, RssKit.URL_EMPTY)
            return
        }
        if (adding) return
        adding = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    var target = input
                    var xml = httpGet(target)
                    if (!xml.contains("<rss", true) && !xml.contains("<feed", true)) {
                        val discovered = RssKit.discoverFeedUrl(xml, target)
                        if (discovered != null) {
                            target = discovered
                            xml = httpGet(discovered)
                        }
                    }
                    val meta = RssKit.parseFeedMeta(xml, target)
                        ?: RssKit.parseFeedMeta("", target)
                    requireNotNull(meta) { RssKit.FETCH_FAILED }
                    val feed = meta.copy(id = RssKit.stableId(target))
                    val parsed = RssKit.parseFeed(xml, feed.id, feed.url)
                    feed to parsed
                }
            }
            result.onSuccess { (feed, parsed) ->
                val newFeeds = feeds.filterNot { it.url == feed.url } + feed
                val newArticles = mergeArticles(articles.filterNot { it.feedId == feed.id }, parsed)
                persist(newFeeds, newArticles)
                urlInput = ""
                status = null
                selectedFeed = feed.id
                tab = RssTab.UNREAD
            }.onFailure { toast(context, RssKit.FETCH_FAILED) }
            adding = false
        }
    }

    val current = selectedArticle
    if (current != null) {
        val feedTitle = feeds.firstOrNull { it.id == current.feedId }?.title ?: RssKit.UNKNOWN_FEED
        ArticleDetail(
            article = current,
            feedTitle = feedTitle,
            onBack = { selectedArticle = null },
            onToggleStar = {
                persist(feeds, RssKit.toggleStar(articles, current.id))
                selectedArticle = current.copy(isStarred = !current.isStarred)
            },
            onToggleRead = {
                persist(feeds, RssKit.markRead(articles, current.id, !current.isRead))
                selectedArticle = current.copy(isRead = !current.isRead)
            },
            onOpenBrowser = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.link)))
                }.onFailure { toast(context, "无法打开链接") }
            },
        )
        return
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(RssKit.TITLE) }, actions = {
            TextButton(enabled = feeds.isNotEmpty() && !busy, onClick = { refreshAll() }) {
                Text(if (busy) RssKit.REFRESHING else RssKit.REFRESH)
            }
        })
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            TabRow(selectedTabIndex = tab.ordinal) {
                RssTab.entries.forEach { candidate ->
                    val count = when (candidate) {
                        RssTab.FEEDS -> feeds.size
                        RssTab.UNREAD -> RssKit.unreadCount(articles)
                        RssTab.STARRED -> articles.count { it.isStarred }
                    }
                    Tab(
                        selected = tab == candidate,
                        onClick = { tab = candidate },
                        text = { Text("${candidate.label} $count") },
                    )
                }
            }

            status?.let { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium) }

            if (tab == RssTab.FEEDS) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text(RssKit.URL_HINT) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        FilledTonalButton(enabled = !adding, onClick = { addFeed() }) {
                            Text(if (adding) "…" else RssKit.ADD_FEED)
                        }
                    }
                    Text(RssKit.ADD_HINT, style = MaterialTheme.typography.labelSmall)

                    if (feeds.isEmpty()) {
                        Text(RssKit.EMPTY_FEEDS, style = MaterialTheme.typography.titleMedium)
                        Text(RssKit.EMPTY_FEEDS_DESC, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(feeds, key = { it.id }) { feed ->
                                Card(
                                    Modifier.fillMaxWidth().clickable {
                                        selectedFeed = feed.id
                                        tab = RssTab.UNREAD
                                    }
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(feed.title, style = MaterialTheme.typography.titleSmall)
                                        if (feed.description.isNotBlank()) {
                                            Text(
                                                feed.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(
                                                "${RssKit.unreadCount(articles, feed.id)} 未读",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                            TextButton(onClick = {
                                                persist(feeds.filterNot { it.id == feed.id }, articles.filterNot { it.feedId == feed.id })
                                                if (selectedFeed == feed.id) selectedFeed = null
                                                toast(context, RssKit.REMOVE)
                                            }) { Text(RssKit.REMOVE) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    LazyRow(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedFeed == null,
                                onClick = { selectedFeed = null },
                                label = { Text("全部源") },
                            )
                        }
                        items(feeds, key = { it.id }) { feed ->
                            FilterChip(
                                selected = selectedFeed == feed.id,
                                onClick = { selectedFeed = feed.id },
                                label = { Text("${feed.title} ${RssKit.unreadCount(articles, feed.id)}") },
                            )
                        }
                    }

                    val visible = RssKit.filter(articles, tab, selectedFeed)
                    if (visible.isEmpty()) {
                        Column(Modifier.padding(32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (selectedFeed != null) RssKit.FEED_NO_UNREAD else RssKit.NO_UNREAD,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(RssKit.NO_UNREAD_DESC, style = MaterialTheme.typography.bodyMedium)
                            if (selectedFeed != null) {
                                TextButton(onClick = { selectedFeed = null }) { Text(RssKit.TRY_ALL) }
                            }
                        }
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(visible, key = { it.id }) { article ->
                                val feedTitle = feeds.firstOrNull { it.id == article.feedId }?.title.orEmpty()
                                Card(Modifier.fillMaxWidth().clickable {
                                    persist(feeds, RssKit.markRead(articles, article.id, true))
                                    selectedArticle = article.copy(isRead = true)
                                }) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                article.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (article.isStarred) Text("★", color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (article.summary.isNotBlank()) {
                                            Text(article.summary, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                                        }
                                        Text(
                                            listOfNotNull(
                                                feedTitle.ifBlank { null },
                                                RssKit.relativeTime(System.currentTimeMillis(), article.publishedAt).ifBlank { null },
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleDetail(
    article: RssArticle,
    feedTitle: String,
    onBack: () -> Unit,
    onToggleStar: () -> Unit,
    onToggleRead: () -> Unit,
    onOpenBrowser: () -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(title = { Text(feedTitle) }, navigationIcon = {
            TextButton(onClick = onBack) { Text("返回") }
        }, actions = {
            TextButton(onClick = onToggleStar) { Text(if (article.isStarred) RssKit.UNSTAR else RssKit.STAR) }
            TextButton(onClick = onToggleRead) { Text(if (article.isRead) RssKit.UNREAD else RssKit.READ) }
        })
    }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(article.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                listOfNotNull(
                    article.author.ifBlank { null },
                    RssKit.relativeTime(System.currentTimeMillis(), article.publishedAt).ifBlank { null },
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
            )
            TextButton(onClick = onOpenBrowser) { Text(RssKit.OPEN_BROWSER) }
            val html = article.contentHtml.ifBlank { article.summary }
            if (html.isBlank()) {
                Text(RssKit.SELECT_ARTICLE, style = MaterialTheme.typography.bodyMedium)
            } else {
                AndroidView(
                    factory = { ctx ->
                        TextView(ctx).apply {
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                            setLineSpacing(0f, 1.25f)
                        }
                    },
                    update = { view ->
                        view.text = Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
                        view.typeface = Typeface.DEFAULT
                        view.setTextColor(0xFF1F1F1F.toInt())
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun httpGet(url: String): String {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 20_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) DaFeiYuTools/4.1.1")
    }
    return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
}

private fun mergeArticles(existing: List<RssArticle>, incoming: List<RssArticle>): List<RssArticle> {
    val byId = LinkedHashMap<String, RssArticle>()
    for (article in existing) byId[article.id] = article
    for (article in incoming) {
        val old = byId[article.id]
        byId[article.id] = if (old != null) {
            article.copy(isRead = old.isRead, isStarred = old.isStarred, feedId = old.feedId)
        } else {
            article
        }
    }
    return byId.values.sortedByDescending { it.publishedAt }
}

private fun loadFeeds(context: Context): List<RssFeed> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FEEDS, null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    RssFeed(
                        id = obj.optString("id"),
                        url = obj.optString("url"),
                        title = obj.optString("title"),
                        description = obj.optString("description"),
                        siteUrl = obj.optString("siteUrl"),
                        iconUrl = obj.optString("iconUrl"),
                        lastFetchedAt = obj.optLong("lastFetchedAt"),
                        createdAt = obj.optLong("createdAt"),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveFeeds(context: Context, feeds: List<RssFeed>) {
    val array = JSONArray()
    for (feed in feeds) {
        array.put(JSONObject().apply {
            put("id", feed.id)
            put("url", feed.url)
            put("title", feed.title)
            put("description", feed.description)
            put("siteUrl", feed.siteUrl)
            put("iconUrl", feed.iconUrl)
            put("lastFetchedAt", feed.lastFetchedAt)
            put("createdAt", feed.createdAt)
        })
    }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_FEEDS, array.toString()).apply()
}

private fun loadArticles(context: Context): List<RssArticle> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ARTICLES, null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    RssArticle(
                        id = obj.optString("id"),
                        feedId = obj.optString("feedId"),
                        title = obj.optString("title"),
                        link = obj.optString("link"),
                        author = obj.optString("author"),
                        publishedAt = obj.optLong("publishedAt"),
                        summary = obj.optString("summary"),
                        contentHtml = obj.optString("contentHtml"),
                        imageUrl = obj.optString("imageUrl"),
                        isRead = obj.optBoolean("isRead"),
                        isStarred = obj.optBoolean("isStarred"),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveArticles(context: Context, articles: List<RssArticle>) {
    val array = JSONArray()
    for (article in articles) {
        array.put(JSONObject().apply {
            put("id", article.id)
            put("feedId", article.feedId)
            put("title", article.title)
            put("link", article.link)
            put("author", article.author)
            put("publishedAt", article.publishedAt)
            put("summary", article.summary)
            put("contentHtml", article.contentHtml)
            put("imageUrl", article.imageUrl)
            put("isRead", article.isRead)
            put("isStarred", article.isStarred)
        })
    }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ARTICLES, array.toString()).apply()
}
