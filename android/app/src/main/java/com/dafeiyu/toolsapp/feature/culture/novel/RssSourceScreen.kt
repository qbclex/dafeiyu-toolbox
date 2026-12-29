package com.dafeiyu.toolsapp.feature.culture.novel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.RssArticle
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.RssArticleDetail
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.RssSource
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.RssSourceEngine
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.SourceRepository
import com.dafeiyu.toolsapp.ui.shell.AppCard
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.SettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 订阅源浏览：订阅源列表 → 文章列表 → 文章详情。 */
@Composable
fun RssSourceScreen(onBack: () -> Unit, initialImportUrl: String? = null) {
    var nav by remember { mutableStateOf<RssNav>(RssNav.List) }
    when (val n = nav) {
        RssNav.List -> RssSourceList(
            onBack = onBack,
            initialImportUrl = initialImportUrl,
            onOpen = { nav = RssNav.Articles(it) },
        )
        is RssNav.Articles -> RssArticleList(
            source = n.source,
            onBack = { nav = RssNav.List },
            onOpen = { a -> nav = RssNav.ArticleDetail(n.source, a) },
        )
        is RssNav.ArticleDetail -> RssArticleDetailPage(
            source = n.source,
            article = n.article,
            onBack = { nav = RssNav.Articles(n.source) },
        )
    }
}

private sealed interface RssNav {
    data object List : RssNav
    data class Articles(val source: RssSource) : RssNav
    data class ArticleDetail(val source: RssSource, val article: RssArticle) : RssNav
}

@Composable
private fun RssSourceList(onBack: () -> Unit, onOpen: (RssSource) -> Unit, initialImportUrl: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sources by remember { mutableStateOf<List<RssSource>>(emptyList()) }
    var url by remember { mutableStateOf(initialImportUrl ?: "") }
    var status by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        sources = withContext(Dispatchers.IO) { SourceRepository.loadRss(context) }
        loaded = true
    }

    fun refresh() {
        scope.launch {
            sources = withContext(Dispatchers.IO) { SourceRepository.loadRss(context) }
        }
    }

    fun import() {
        val raw = url.trim()
        if (raw.isEmpty() || importing) return
        importing = true
        status = "正在导入订阅源…"
        scope.launch {
            val result = withContext(Dispatchers.IO) { SourceRepository.importRssFromText(context, raw) }
            sources = SourceRepository.loadRss(context)
            status = if (result.error == null) {
                "新增 ${result.added} 个，更新 ${result.updated} 个，共 ${result.count} 个订阅源"
            } else {
                "导入失败：${result.error}"
            }
            importing = false
        }
    }

    // 从网站一键导入订阅源时，自动开始导入
    LaunchedEffect(initialImportUrl) {
        if (!initialImportUrl.isNullOrBlank()) {
            url = initialImportUrl
            import()
        }
    }

    // 内部使用 LazyColumn，必须关闭外层的 verticalScroll，否则会因无限高度约束崩溃
    SettingsPage("订阅源", "RSS 订阅 · legado 订阅源一键导入", onBack, scrollable = false) {
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("订阅源地址 / legado://import/rssSource 链接", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(enabled = !importing, onClick = { import() }) {
                Text(if (importing) "导入中…" else "导入 / 更新")
            }
        }
        if (importing) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 4.dp))
        if (status.isNotBlank()) {
            Text(status, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        if (!loaded) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(24.dp))
            }
        } else if (sources.isEmpty()) {
            Text(
                "还没有订阅源。粘贴上方链接导入，或从网站点「一键导入订阅源」。",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            Text(
                "共 ${sources.size} 个订阅源",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp)) {
                items(sources, key = { it.key }) { s ->
                    AppCard(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                        Feedback.tap(context); onOpen(s)
                    }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.RssFeed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (s.group.isNotBlank()) {
                                    Text(s.group, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "说明：支持 legado 订阅源（RSS）。导入后点订阅源查看文章列表；标准 RSS 源（仅填名称+地址）也能直接解析。",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RssArticleList(source: RssSource, onBack: () -> Unit, onOpen: (RssArticle) -> Unit) {
    val context = LocalContext.current
    var articles by remember { mutableStateOf<List<RssArticle>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(source.key) {
        loading = true
        failed = false
        val list = withContext(Dispatchers.IO) { RssSourceEngine.articles(source) }
        articles = list
        failed = list.isEmpty()
        loading = false
    }

    SettingsPage(source.name, if (source.group.isBlank()) "订阅源文章" else source.group, onBack, scrollable = false) {
        if (loading) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(24.dp))
            }
        } else if (failed) {
            Text(
                "没有解析到文章。可能该订阅源规则已失效，或需要登录。",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                itemsIndexed(articles, key = { i, a -> "${i}_${a.link}" }) { _, a ->
                    AppCard(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                        Feedback.tap(context); onOpen(a)
                    }) {
                        Column(Modifier.padding(12.dp)) {
                            Text(a.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (a.pubDate.isNotBlank()) {
                                Text(
                                    a.pubDate,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RssArticleDetailPage(source: RssSource, article: RssArticle, onBack: () -> Unit) {
    val context = LocalContext.current
    var detail by remember { mutableStateOf<RssArticleDetail?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(article.link) {
        loading = true
        val d = withContext(Dispatchers.IO) { RssSourceEngine.detail(source, article.link, article.title) }
        detail = d
        loading = false
    }

    SettingsPage(article.title, "订阅源文章", onBack) {
        // 顶部工具栏：返回 + 打开原网页
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                Feedback.tap(context)
                openInWeb(context, article.link)
            }) {
                Icon(Icons.Rounded.Language, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("原网页", fontSize = 12.sp)
            }
        }
        if (loading) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(24.dp))
            }
        } else {
            val content = detail?.content.orEmpty()
            if (content.isBlank()) {
                Text(
                    "该订阅源没有描述/内容规则，无法在本页渲染正文，可点右上角「原网页」查看。",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                Column(Modifier.fillMaxWidth()) {
                    Text(article.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                    Text(content, fontSize = 15.sp, lineHeight = 24.sp)
                }
            }
        }
    }
}

private fun openInWeb(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
    }
}
