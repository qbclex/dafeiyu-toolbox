package com.dafeiyu.toolsapp.feature.lab.comic

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAB_COMIC = 0
private const val TAB_NEWS = 1
private const val TAB_NOVEL = 2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicHomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(TAB_COMIC) }
    var reload by remember { mutableStateOf(0) }

    var groups by remember { mutableStateOf<List<ComicHomeKit.Group>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    var categories by remember { mutableStateOf<List<ComicHomeKit.Category>>(emptyList()) }
    var category by remember { mutableStateOf<ComicHomeKit.Category?>(null) }
    BackHandler(enabled = category != null) { category = null }
    var news by remember { mutableStateOf<List<ComicHomeKit.News>>(emptyList()) }
    var newsPage by remember { mutableStateOf(1) }
    var newsHasMore by remember { mutableStateOf(false) }
    var newsLoading by remember { mutableStateOf(false) }
    var newsError by remember { mutableStateOf("") }

    LaunchedEffect(tab, reload) {
        error = ""
        when (tab) {
            TAB_COMIC, TAB_NOVEL -> {
                loading = true
                groups = emptyList()
                val url = if (tab == TAB_COMIC) ComicHomeKit.comicUrl() else ComicHomeKit.novelUrl()
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                            NewsNet.get(url, readTimeoutMs = 4_000).getOrNull()
                                ?.let(ComicHomeKit::parseGroups).orEmpty()
                    }.getOrNull() ?: emptyList()
                }
                // 接口不可用时立即降级到内置示例，不展示「暂无数据」空态
                groups = parsed.ifEmpty { ComicHomeKit.offlineGroups(tab) }
                loading = false
            }
            TAB_NEWS -> {
                newsLoading = true
                news = emptyList()
                newsPage = 1
                val body = withContext(Dispatchers.IO) {
                    runCatching {
                            if (categories.isEmpty()) NewsNet.get(ComicHomeKit.newsCategoryUrl(), readTimeoutMs = 4_000).getOrNull().orEmpty()
                            else ""
                    }.getOrNull() ?: ""
                }
                if (categories.isEmpty()) {
                    val cats = ComicHomeKit.parseNewsCategories(body).ifEmpty { ComicHomeKit.offlineCategories() }
                    categories = cats
                    category = cats.first()
                }
                val cat = category
                if (cat != null) {
                    val pageBody = withContext(Dispatchers.IO) {
                        runCatching {
                                NewsNet.get(ComicHomeKit.newsUrl(cat.id, 1), readTimeoutMs = 4_000).getOrNull().orEmpty()
                        }.getOrNull() ?: ""
                    }
                    val page = ComicHomeKit.parseNewsPage(pageBody)
                    val items = page?.items.orEmpty().ifEmpty { ComicHomeKit.offlineNews() }
                    news = items
                    newsHasMore = page?.hasMore ?: false
                }
                newsLoading = false
            }
        }
    }

    suspend fun loadMoreNews() {
        val cat = category ?: return
        if (newsLoading || !newsHasMore) return
        newsLoading = true
        val next = newsPage + 1
        val result = withContext(Dispatchers.IO) { NewsNet.get(ComicHomeKit.newsUrl(cat.id, next)) }
        newsLoading = false
        result.onSuccess { body ->
            val page = ComicHomeKit.parseNewsPage(body) ?: return@onSuccess
            news = news + page.items
            newsPage = next
            newsHasMore = page.hasMore
        }.onFailure { newsError = ComicHomeKit.FAIL }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(ComicHomeKit.TITLE) },
            actions = { TextButton(onClick = { reload++ }) { Text(ComicHomeKit.REFRESH) } },
        )
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                listOf(ComicHomeKit.TAB_COMIC, ComicHomeKit.TAB_NEWS, ComicHomeKit.TAB_NOVEL).forEachIndexed { index, name ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(name) })
                }
            }
            when (tab) {
                TAB_COMIC, TAB_NOVEL -> when {
                    loading -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(Modifier.size(28.dp))
                    }
                    error.isNotBlank() -> Column(Modifier.padding(16.dp)) {
                        Text(error, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { reload++ }) { Text(ComicHomeKit.RETRY) }
                    }
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(groups) { group ->
                            Column(Modifier.padding(vertical = 6.dp)) {
                                if (group.title.isNotBlank()) {
                                    Text(
                                        group.title,
                                        Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                LazyRow(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) {
                                    items(group.books) { book ->
                                        BookCard(book) { if (book.url.isNotBlank()) openLink(context, book.url) }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Column(Modifier.fillMaxSize()) {
                    if (categories.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = category?.id == cat.id,
                                    onClick = {
                                        category = cat
                                        news = emptyList()
                                        newsPage = 1
                                        newsHasMore = false
                                        reload++
                                    },
                                    label = { Text(cat.name) },
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                            }
                        }
                    }
                    when {
                        newsLoading && news.isEmpty() -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(Modifier.size(28.dp))
                        }
                        newsError.isNotBlank() && news.isEmpty() -> Column(Modifier.padding(16.dp)) {
                            Text(newsError, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { reload++ }) { Text(ComicHomeKit.RETRY) }
                        }
                        else -> LazyColumn(Modifier.fillMaxSize()) {
                            items(news) { item ->
                                Card(
                                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                                        .clickable { if (item.url.isNotBlank()) openLink(context, item.url) },
                                ) {
                                    Row(Modifier.padding(10.dp)) {
                                        if (item.pic.isNotBlank()) {
                                            RemoteThumb(item.pic, Modifier.width(96.dp).height(72.dp))
                                        }
                                        Column(Modifier.padding(start = 10.dp)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            if (item.intro.isNotBlank()) {
                                                Text(item.intro, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            if (item.nick.isNotBlank()) {
                                                Text(item.nick, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                            if (newsHasMore) {
                                item {
                                    TextButton(
                                        onClick = { scope.launch { loadMoreNews() } },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text(ComicHomeKit.LOAD_MORE) }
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
private fun BookCard(book: ComicHomeKit.Book, onClick: () -> Unit) {
    Column(Modifier.width(112.dp).padding(4.dp).clickable(onClick = onClick)) {
        RemoteThumb(book.cover, Modifier.fillMaxWidth().height(148.dp))
        Text(
            book.title,
            Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val line = listOf(book.author, book.status).filter { it.isNotBlank() }.joinToString(" · ")
        if (line.isNotBlank()) {
            Text(line, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
    }
}
