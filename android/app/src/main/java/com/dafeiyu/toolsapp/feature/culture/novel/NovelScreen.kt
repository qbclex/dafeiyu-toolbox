package com.dafeiyu.toolsapp.feature.culture.novel

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.SourceRepository
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.FishColors
import com.dafeiyu.toolsapp.ui.shell.SettingsGroup
import com.dafeiyu.toolsapp.ui.shell.SettingsGroupTitle
import com.dafeiyu.toolsapp.ui.shell.SettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 小说阅读 —— 对齐鱼儿工具箱 v101：
 * 首页「推荐 / 书架 / 阅读历史 / 下载」四个页签 + 多源搜索，书籍详情页，阅读器单独一屏。
 */
@Composable
fun NovelScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf<NovelStage>(NovelStage.Home) }
    // 搜索/详情/阅读页的返回键先回到小说首页，而不是直接退出小说工具
    BackHandler(enabled = stage !is NovelStage.Home) {
        stage = when (val current = stage) {
            is NovelStage.Search -> NovelStage.Home
            is NovelStage.Detail -> NovelStage.Home
            is NovelStage.Read -> NovelStage.Detail(current.hit, current.search)
            NovelStage.Home -> NovelStage.Home
        }
    }
    when (val s = stage) {
        NovelStage.Home -> NovelHome(
            onBack = onBack,
            onOpen = { hit -> stage = NovelStage.Detail(hit) },
            onSearch = { keyword -> stage = NovelStage.Search(keyword) },
        )

        is NovelStage.Search -> NovelSearchScreen(
            initialQuery = s.keyword,
            onBack = { stage = NovelStage.Home },
            onOpen = { hit, search -> stage = NovelStage.Detail(hit, search) },
        )

        is NovelStage.Detail -> NovelDetail(
            hit = s.hit,
            search = s.search,
            onBack = { stage = NovelStage.Home },
            onRead = { chapters, index -> stage = NovelStage.Read(s.hit, chapters, index, s.search) },
            onSourceChanged = { next ->
                NovelStore.updateMeta(context, next.url, next.kind, next.extra)
                stage = NovelStage.Detail(next, s.search)
            },
            onHitResolved = { next ->
                NovelStore.updateMeta(context, next.url, next.kind, next.extra)
                stage = NovelStage.Detail(next, s.search)
            },
        )

        is NovelStage.Read -> {
            // 阅读页交给 legado 原版引擎（工具箱内 ReadBookActivity）承载。
            // 用 key 保证每次进入阅读页只启动一次 Activity。
            androidx.compose.runtime.key(s.hit.url + "|" + s.index) {
                LaunchedEffect(Unit) {
                    LegadoReaderLauncher.open(
                        context = context,
                        hit = s.hit,
                        chapters = s.chapters,
                        startIndex = s.index,
                        search = s.search,
                        onProgress = { idx ->
                            NovelStore.markRead(
                                context,
                                NovelStore.Saved(
                                    title = s.hit.title,
                                    author = s.hit.author,
                                    source = s.hit.source,
                                    url = s.hit.url,
                                    cover = s.hit.cover,
                                    chapterIndex = idx,
                                    chapterTitle = s.chapters.getOrNull(idx)?.title.orEmpty(),
                                    updatedAt = System.currentTimeMillis(),
                                    sourceKey = s.hit.sourceKey,
                                    kind = s.hit.kind,
                                    extra = s.hit.extra,
                                ),
                            )
                        },
                    )
                }
            }
            // 阅读 Activity 返回后必须离开 Read 分支，否则这里不渲染任何内容（退出一片空白）：
            // 监听 ON_STOP（被阅读页盖住）之后的 ON_RESUME（返回工具箱）切回详情页。
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                var wentBackground = false
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> wentBackground = true
                        Lifecycle.Event.ON_RESUME -> if (wentBackground) {
                            stage = NovelStage.Detail(s.hit, s.search)
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
        }
    }
}

private sealed interface NovelStage {
    data object Home : NovelStage
    /** 独立搜索页：对齐 legado 的搜索框 + 历史/书架 + 流式结果列表。 */
    data class Search(val keyword: String = "") : NovelStage
    data class Detail(val hit: NovelKit.Hit, val search: NovelKit.SearchResult? = null) : NovelStage
    data class Read(
        val hit: NovelKit.Hit,
        val chapters: List<NovelKit.Chapter>,
        val index: Int,
        val search: NovelKit.SearchResult? = null,
    ) : NovelStage
}

// ---------------------------------------------------------------------------
// 首页
// ---------------------------------------------------------------------------

private val TABS = listOf("推荐", "书架", "阅读历史", "下载")

@Composable
private fun NovelHome(
    onBack: () -> Unit,
    onOpen: (NovelKit.Hit) -> Unit,
    onSearch: (String) -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var shelf by remember { mutableStateOf(NovelStore.shelf(context)) }
    var history by remember { mutableStateOf(NovelStore.history(context)) }
    var downloads by remember { mutableStateOf(NovelStore.downloads(context)) }
    var rank by remember { mutableStateOf(NovelStore.rank(context)) }
    var showSourceManager by remember { mutableStateOf(false) }

    // 首页排行榜：先用本地缓存立刻显示，30 分钟过期后后台刷新
    LaunchedEffect(Unit) {
        if (rank.isEmpty() || System.currentTimeMillis() - NovelStore.rankSavedAt(context) > 30 * 60_000L) {
            val fresh = withContext(Dispatchers.IO) {
                runCatching {
                    NewsNet.get(
                        NovelHotListKit.url(
                            NovelHotListKit.GENDER_MALE,
                            NovelHotListKit.ALL,
                            NovelHotListKit.RANKS.first().second,
                        ),
                        readTimeoutMs = 15_000,
                    ).getOrNull()?.let(NovelHotListKit::parse).orEmpty()
                }.getOrDefault(emptyList())
            }
            if (fresh.isNotEmpty()) {
                NovelStore.saveRank(context, fresh)
                rank = fresh
            }
        }
    }

    SettingsPage("小说", "多源搜索 · 热门推荐 · 在线阅读", onBack) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().clickable { onSearch("") },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    NovelKit.SEARCH_HINT,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            color = FishColors.Blue.copy(alpha = 0.10f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.clickable {
                showSourceManager = true
                Feedback.tap(context)
            },
        ) {
            Text(
                "书源管理 · 已内嵌 ${SourceRepository.sourceCount(context)} 个（点此更新/开关）",
                fontSize = 11.sp,
                color = FishColors.Blue,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))

        if (showSourceManager) SourceManagerSheet(onDismiss = { showSourceManager = false })

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TABS.forEachIndexed { index, label ->
                    val on = tab == index
                    Surface(
                        color = if (on) FishColors.Blue else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable {
                            tab = index
                            shelf = NovelStore.shelf(context)
                            history = NovelStore.history(context)
                            downloads = NovelStore.downloads(context)
                            Feedback.tap(context)
                        },
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (tab) {
                0 -> {
                    if (rank.isNotEmpty()) {
                        SettingsGroupTitle("首页排行榜 · 小说热榜热搜榜")
                        rank.take(10).forEachIndexed { idx, b ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clickable { onSearch(b.title) },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FishColors.Blue,
                                        modifier = Modifier.width(24.dp),
                                    )
                                    Box(
                                        Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(FishColors.Blue.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (b.icon.isNotBlank()) {
                                            RemoteThumb(b.icon, Modifier.size(42.dp))
                                        } else {
                                            Icon(
                                                Icons.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = FishColors.Blue,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            b.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            listOfNotNull(
                                                b.author.ifBlank { null },
                                                b.hotLabel.ifBlank { b.score.ifBlank { null } },
                                            ).joinToString(" · "),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "热门推荐 ${NovelKit.HOT.size} 本 · 点击书名即可搜索并阅读",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 6.dp),
                    )
                    NovelKit.HOT.forEach { book ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clickable { onSearch(book.title) },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(FishColors.Blue.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = FishColors.Blue,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(book.title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${book.author} · ${book.genre} · 点击搜索",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (shelf.isEmpty()) {
                        EmptyLine("书架还是空的，点搜索找书")
                    } else {
                        Text(
                            "共 ${shelf.size} 本 · 长按可移出书架",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        )
                        shelf.forEach { saved ->
                            ShelfRow(
                                saved = saved,
                                badge = "读到 " + saved.chapterTitle.ifBlank { "第 ${saved.chapterIndex + 1} 章" },
                                onClick = { onOpen(saved.toHit()) },
                                onLongClick = {
                                    NovelStore.removeShelf(context, saved.url)
                                    shelf = NovelStore.shelf(context)
                                    Feedback.done(context)
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                2 -> {
                    if (history.isEmpty()) {
                        EmptyLine("还没有阅读记录")
                    } else {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "共 ${history.size} 条记录 · 长按可删除",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "清空",
                                fontSize = 11.sp,
                                color = FishColors.Blue,
                                modifier = Modifier.clickable {
                                    NovelStore.clearHistory(context)
                                    history = NovelStore.history(context)
                                },
                            )
                        }
                        history.forEach { saved ->
                            ShelfRow(
                                saved = saved,
                                badge = saved.chapterTitle.ifBlank { "第 ${saved.chapterIndex + 1} 章" },
                                onClick = { onOpen(saved.toHit()) },
                                onLongClick = {
                                    NovelStore.removeHistory(context, saved.url)
                                    history = NovelStore.history(context)
                                    Feedback.done(context)
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                else -> {
                    if (downloads.isEmpty()) {
                        EmptyLine("还没有下载过的小说")
                    } else {
                        Text(
                            "共 ${downloads.size} 本下载 · 文件在应用目录 novel/ 下",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        )
                        downloads.forEach { d ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .combinedClickable(
                                        onClick = {
                                            val f = File(d.path)
                                            Toast.makeText(
                                                context,
                                                if (f.isFile) "已下载：${f.name}" else "文件已不在了",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        onLongClick = {
                                            NovelStore.removeDownload(context, d.url)
                                            downloads = NovelStore.downloads(context)
                                            Feedback.done(context)
                                        },
                                    ),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = FishColors.Green,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(d.title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${d.done}/${d.total} 章 · ${d.path.substringAfterLast('/')}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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

/**
 * 独立搜索页，结构与 legado-E 的 SearchActivity 对齐：
 * 顶部搜索框 → 输入时的书架/历史联想 → 2dp 顶部进度条 + 右下角停止按钮 → 紧凑结果列表。
 */
@Composable
private fun NovelSearchScreen(
    initialQuery: String,
    onBack: () -> Unit,
    onOpen: (NovelKit.Hit, NovelKit.SearchResult?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    var query by remember { mutableStateOf(initialQuery) }
    var resultFor by remember { mutableStateOf(initialQuery) }
    var submitted by remember { mutableStateOf(initialQuery.isNotBlank()) }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<NovelKit.SearchResult?>(null) }
    var sourceFilter by remember { mutableStateOf("") }
    var showSourceFilter by remember { mutableStateOf(false) }
    var showSourceManager by remember { mutableStateOf(false) }
    var precise by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(NovelStore.recentSearches(context)) }
    var activeSearch by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun resetToInput() {
        activeSearch?.cancel()
        activeSearch = null
        searching = false
        submitted = false
        results = null
        sourceFilter = ""
    }

    fun runSearch(keyword: String) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return
        activeSearch?.cancel()
        focus.clearFocus()
        query = kw
        resultFor = kw
        submitted = true
        sourceFilter = ""
        NovelStore.addRecentSearch(context, kw)
        recent = NovelStore.recentSearches(context)

        val cached = NovelKit.cachedSearch(context, kw)
        if (cached != null) {
            results = NovelKit.SearchResult(
                cached,
                listOf(NovelKit.SearchOutcome("缓存", cached)),
            )
            searching = false
            return
        }
        results = null
        searching = true
        activeSearch = scope.launch {
            NovelKit.searchStreaming(
                keyword = kw,
                context = context,
                onBatch = { hits, batchOutcomes ->
                    if (hits.isNotEmpty()) {
                        results = NovelKit.SearchResult(hits, batchOutcomes)
                    }
                },
                onDone = { hits, outcomes ->
                    if (hits.isNotEmpty()) NovelKit.saveSearch(context, kw, hits)
                    results = NovelKit.SearchResult(hits, outcomes)
                    searching = false
                },
            )
        }
    }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) runSearch(initialQuery)
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 顶部：返回 + 搜索框 + 搜索按钮（对应 legado 的 TitleBar + SearchView）
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { text ->
                    query = text
                    if (submitted && text.trim() != resultFor) resetToInput()
                },
                modifier = Modifier.weight(1f),
                placeholder = { Text("搜索书名 / 作者", fontSize = 13.sp) },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            resetToInput()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清空", modifier = Modifier.size(18.dp))
                        }
                    }
                },
            )
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = { runSearch(query) }) { Text("搜索") }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { precise = !precise }) {
                Text(if (precise) "精确 ✓" else "精确", fontSize = 11.sp)
            }
            TextButton(onClick = { showSourceManager = true }) {
                Text("书源", fontSize = 11.sp)
            }
        }
        if (searching) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = FishColors.Blue,
                trackColor = Color.Transparent,
            )
        }

        Box(Modifier.fillMaxSize().weight(1f)) {
            if (!submitted) {
                // legado 的输入帮助页：书架匹配 + 搜索历史
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    val shelfMatches = remember(query, context) {
                        if (query.isBlank()) emptyList()
                        else NovelStore.shelf(context).filter {
                            it.title.contains(query.trim(), true) || it.author.contains(query.trim(), true)
                        }.take(8)
                    }
                    if (shelfMatches.isNotEmpty()) {
                        SettingsGroupTitle("书架")
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            shelfMatches.forEach { saved ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.clickable { onOpen(saved.toHit(), null) },
                                ) {
                                    Text(
                                        saved.title,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "搜索历史",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (recent.isNotEmpty()) {
                            Text(
                                "清空",
                                fontSize = 11.sp,
                                color = FishColors.Red,
                                modifier = Modifier.clickable {
                                    NovelStore.clearRecentSearches(context)
                                    recent = emptyList()
                                },
                            )
                        }
                    }
                    val shownRecent = remember(query, recent) {
                        if (query.isBlank()) recent.take(12)
                        else recent.filter { it.contains(query.trim(), true) }.take(12)
                    }
                    shownRecent.chunked(4).forEach { row ->
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { kw ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.clickable { runSearch(kw) },
                                ) {
                                    Text(
                                        kw,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (shownRecent.isEmpty()) {
                        Spacer(Modifier.height(40.dp))
                        Text(
                            "输入书名或作者开始搜索",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                val all = results?.hits.orEmpty()
                val outcomes = results?.outcomes.orEmpty()
                val hitSources = outcomes.filter { it.hits.isNotEmpty() }.sortedByDescending { it.hits.size }
                val bySource = if (sourceFilter.isBlank()) all else all.filter { sourceFilter in it.sources }
                val key = query.trim()
                val list = if (precise && key.isNotBlank()) {
                    bySource.filter { it.title.contains(key, true) || it.author.contains(key, true) }
                } else bySource
                val shelfKeys = remember(results, context) {
                    runCatching { NovelStore.shelf(context) }.getOrDefault(emptyList())
                        .map { it.title + "|" + it.author }.toSet()
                }

                if (list.isEmpty() && !searching) {
                    EmptyLine(if (precise) "没有精确匹配的结果，可关掉「精确」再试" else NovelKit.EMPTY)
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 80.dp),
                    ) {
                        item {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (searching) "已找到 ${list.size} 本 · 仍在搜索…"
                                    else "找到 ${list.size} 本 · ${hitSources.size} 个来源",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                if (hitSources.isNotEmpty()) {
                                    TextButton(onClick = { showSourceFilter = true }) {
                                        Text(if (sourceFilter.isBlank()) "来源" else "来源: $sourceFilter", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        items(list, key = { NovelKit.hitKey(it) + "|" + it.sourceKey }) { hit ->
                            HitRow(hit, shelfKeys.contains(hit.title + "|" + hit.author)) {
                                onOpen(hit, results)
                            }
                        }
                    }
                }
            }

            if (searching) {
                FloatingActionButton(
                    onClick = {
                        activeSearch?.cancel()
                        activeSearch = null
                        searching = false
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    containerColor = FishColors.Blue,
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "停止搜索")
                }
            }
        }
    }

    if (showSourceFilter) {
        val outcomes = results?.outcomes.orEmpty()
        val sources = outcomes.filter { it.hits.isNotEmpty() }.sortedByDescending { it.hits.size }
        AlertDialog(
            onDismissRequest = { showSourceFilter = false },
            title = { Text("按来源筛选") },
            text = {
                LazyColumn(Modifier.fillMaxWidth().height(280.dp)) {
                    item {
                        TextButton(
                            onClick = { sourceFilter = ""; showSourceFilter = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("全部来源") }
                    }
                    items(sources) { o ->
                        TextButton(
                            onClick = { sourceFilter = o.source; showSourceFilter = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("${o.source}（${o.hits.size}）") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSourceFilter = false }) { Text("关闭") } },
        )
    }
    if (showSourceManager) SourceManagerSheet(onDismiss = { showSourceManager = false })
}

@Composable
private fun EmptyLine(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Rounded.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * legado-E item_search.xml 的扁平结果行：80×110 封面、右上角来源数、书名/作者/分类/最新/简介。
 * 不再套大圆角卡片，避免和首页推荐页混在一起显得奇怪。
 */
@Composable
private fun HitRow(hit: NovelKit.Hit, inShelf: Boolean, onClick: () -> Unit) {
    val originCount = remember(hit.sources) {
        hit.sources.split(" / ").filter { it.isNotBlank() }.distinct().size.coerceAtLeast(1)
    }
    val kinds = remember(hit.kind) { displayKinds(hit.kind) }
    val chapter = remember(hit.lastChapter) { cleanChapter(hit.lastChapter) }
    val intro = remember(hit.desc, hit.title, chapter) { cleanIntro(hit.desc, hit.title, chapter) }

    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        CoverBox(hit.cover, 80.dp, 110.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (inShelf) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF43A047)))
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    hit.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = FishColors.Blue.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        "$originCount",
                        fontSize = 11.sp,
                        color = FishColors.Blue,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                "作者：${hit.author.ifBlank { "佚名" }}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (kinds.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    kinds.forEach { k ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                k,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            if (chapter.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    "最新：$chapter",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (intro.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    intro,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
    )
}

/** 书源常把章节 ID、URL 或整段垃圾塞进 latestChapter，这里过滤掉。 */
private fun cleanChapter(raw: String): String {
    val s = raw.replace(Regex("\\s+"), " ").trim()
    if (s.isBlank() || s.length < 3 || s.all { it.isDigit() } ||
        s.startsWith("http", true) || s.contains("目录")
    ) return ""
    return s.take(60)
}

/** 简介里常重复「书名 最新：第X章 (日期)」，去掉这段再显示。 */
private fun cleanIntro(raw: String, title: String, chapter: String): String {
    var s = raw.replace(Regex("\\s+"), " ").trim()
    if (s.isBlank() || s.all { it.isDigit() } || s.equals(chapter, true)) return ""
    if (title.isNotBlank()) {
        s = s.replace(Regex("^" + Regex.escape(title) + "\\s*最新[^\\s]*\\s*"), "")
    }
    s = s.replace(Regex("^最新[:：][^\\s]*\\s*"), "")
    s = s.replace(Regex("\\(\\d{2}-\\d{2}-\\d{2}\\)"), "")
    return s.trim().take(160)
}

private fun displayKinds(raw: String): List<String> = raw
    .split(Regex("[,，/·、\\s]+"))
    .map { it.trim() }
    .filter { it.length in 2..10 && !it.all { c -> c.isDigit() } }
    .distinct()
    .take(3)


@Composable
private fun ShelfRow(
    saved: NovelStore.Saved,
    badge: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverBox(saved.cover, 48.dp, 64.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    saved.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${saved.author.ifBlank { "佚名" }} · ${saved.source}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(badge, fontSize = 11.sp, color = FishColors.Blue, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun CoverBox(url: String, w: Dp, h: Dp) {
    Box(
        Modifier
            .size(w, h)
            .clip(RoundedCornerShape(10.dp))
            .background(FishColors.Blue.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNotBlank()) {
            RemoteThumb(url, Modifier.size(w, h))
        } else {
            Icon(
                Icons.Rounded.MenuBook,
                contentDescription = null,
                tint = FishColors.Blue.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun NovelStore.Saved.toHit() = NovelKit.Hit(
    title = title,
    author = author,
    cover = cover,
    desc = "",
    source = source,
    url = url,
    sourceKey = sourceKey,
    kind = kind,
    extra = extra,
)

// ---------------------------------------------------------------------------
// 详情页
// ---------------------------------------------------------------------------
@Composable
private fun NovelDetail(
    hit: NovelKit.Hit,
    search: NovelKit.SearchResult?,
    onBack: () -> Unit,
    onRead: (List<NovelKit.Chapter>, Int) -> Unit,
    onSourceChanged: (NovelKit.Hit) -> Unit,
    onHitResolved: (NovelKit.Hit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var chapters by remember(hit.url) { mutableStateOf<List<NovelKit.Chapter>>(emptyList()) }
    var loading by remember(hit.url) { mutableStateOf(true) }
    var expandIntro by remember(hit.url) { mutableStateOf(false) }
    var showSources by remember(hit.url) { mutableStateOf(false) }
    var showToc by remember(hit.url) { mutableStateOf(false) }
    var downloading by remember(hit.url) { mutableStateOf(false) }
    var onShelf by remember(hit.url) { mutableStateOf(NovelStore.isOnShelf(context, hit.url)) }
    val saved = remember(hit.url) {
        (NovelStore.shelf(context) + NovelStore.history(context)).firstOrNull { it.url == hit.url }
    }
    // 搜索时每个来源的独立命中，用于 legado 式「换源」
    val variants = remember(search, hit) {
        ((search?.outcomes.orEmpty().flatMap { it.hits }) + search?.hits.orEmpty())
            .filter { NovelKit.sameBook(it, hit) && (it.url != hit.url || it.sourceKey != hit.sourceKey) }
            .distinctBy { it.sourceKey + it.url }
            .take(40)
    }

    LaunchedEffect(hit.url) {
        loading = true
        var targetHit = hit
        var list = withContext(Dispatchers.IO) { NovelKit.chapters(targetHit, context) }
        // 从历史/书架等缺少搜索扩展字段的入口进来时，部分书源取不到目录：
        // 按书名+作者重新搜一次补齐同一书源的 extra/kind 再取目录。
        if (list.isEmpty() && targetHit.extra.isEmpty()) {
            // 只在该书源内部重搜（不扫全量书源），取回同一本书的 extra/kind 后再取目录。
            val alt = withContext(Dispatchers.IO) {
                runCatching { NovelKit.refineHit(targetHit, context) }.getOrNull()
            }
            if (alt != null) {
                targetHit = alt
                list = withContext(Dispatchers.IO) { NovelKit.chapters(targetHit, context) }
                if (list.isNotEmpty()) onHitResolved(targetHit)
            }
        }
        chapters = list
        loading = false
    }

    fun downloadAll() {
        if (chapters.isEmpty() || downloading) return
        downloading = true
        scope.launch {
            val path = withContext(Dispatchers.IO) {
                val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "novel")
                dir.mkdirs()
                val target = File(dir, safeName(hit.title) + ".txt")
                val sb = StringBuilder()
                sb.append("《").append(hit.title).append("》\n").append(hit.author).append("\n")
                chapters.forEach { ch ->
                    sb.append("\n\n").append(ch.title).append("\n\n")
                    sb.append(NovelKit.content(context, hit, ch))
                }
                target.writeText(sb.toString())
                NovelStore.putDownload(
                    context,
                    NovelStore.Download(
                        hit.title, hit.source, hit.url, target.absolutePath,
                        chapters.size, chapters.size, System.currentTimeMillis(),
                    ),
                )
                target.absolutePath
            }
            downloading = false
            Toast.makeText(context, "已保存：$path", Toast.LENGTH_LONG).show()
            Feedback.done(context)
        }
    }

    // legado BookInfoActivity：封面铺底 + 半透明暗色遮罩，信息居中排布，底部固定双按钮
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxSize().alpha(0.18f)) {
            if (hit.cover.isNotBlank()) RemoteThumb(hit.cover, Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Color(0xD9000000)))

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = Color.White,
                    )
                }
                Text(
                    "书籍详情",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (downloading) "缓存中…" else "缓存",
                    fontSize = 12.sp,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { downloadAll() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CoverBox(hit.cover, 110.dp, 160.dp)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    hit.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                val kinds = remember(hit.kind) { displayKinds(hit.kind) }
                if (kinds.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        kinds.take(3).forEach { k ->
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.padding(end = 5.dp),
                            ) {
                                Text(
                                    k,
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                DetailInfoRow("作", "作者", hit.author.ifBlank { "佚名" })
                DetailInfoRow(
                    glyph = "源",
                    label = "来源",
                    value = hit.source,
                    action = if (variants.isNotEmpty()) "换源" else null,
                ) { showSources = true }
                DetailInfoRow("章", "最新", cleanChapter(hit.lastChapter).ifBlank { "暂无最新章节" })
                DetailInfoRow(
                    glyph = "录",
                    label = "目录",
                    value = if (loading) "正在拉取…" else "共 ${chapters.size} 章",
                    action = if (chapters.isNotEmpty()) "查看" else null,
                ) { showToc = true }

                Spacer(Modifier.height(10.dp))
                Text(
                    "简介",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                )
                val intro = hit.desc.ifBlank {
                    "本书来自内置多源搜索，点击「开始阅读」即可进入阅读页；阅读页支持目录、听书、自动阅读、字体、护眼、翻页与背景设置。"
                }
                Text(
                    intro,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = if (expandIntro) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandIntro = !expandIntro }
                        .padding(vertical = 6.dp),
                )
                Text(
                    if (expandIntro) "收起简介" else "展开简介",
                    fontSize = 12.sp,
                    color = Color(0xFF8AB4FF),
                    modifier = Modifier
                        .align(Alignment.End)
                        .clickable { expandIntro = !expandIntro }
                        .padding(vertical = 6.dp),
                )
                Spacer(Modifier.height(16.dp))
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrimaryButton(
                    text = if (onShelf) "移出书架" else "加入书架",
                    enabled = true,
                    filled = false,
                    onClick = {
                        if (onShelf) {
                            NovelStore.removeShelf(context, hit.url)
                            onShelf = false
                        } else {
                            NovelStore.addShelf(
                                context,
                                NovelStore.Saved(
                                    hit.title, hit.author, hit.source, hit.url, hit.cover,
                                    saved?.chapterIndex ?: 0,                                     saved?.chapterTitle.orEmpty(),
                                    sourceKey = hit.sourceKey,
                                    kind = hit.kind,
                                    extra = hit.extra,
                                ),
                            )
                            onShelf = true
                            Feedback.done(context)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = when {
                        loading -> "拉取目录中"
                        (saved?.chapterIndex ?: 0) > 0 -> "继续阅读"
                        else -> "开始阅读"
                    },
                    enabled = chapters.isNotEmpty(),
                    onClick = {
                        if (chapters.isNotEmpty()) {
                            onRead(chapters, (saved?.chapterIndex ?: 0).coerceIn(0, chapters.lastIndex))
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showSources) {
        AlertDialog(
            onDismissRequest = { showSources = false },
            title = { Text("切换书源（${variants.size}）") },
            text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(variants) { v ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { showSources = false; onSourceChanged(v) }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(v.source, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${v.author.ifBlank { "佚名" }} · ${cleanChapter(v.lastChapter).ifBlank { "暂无最新章节" }}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSources = false }) { Text("关闭") } },
        )
    }

    if (showToc) {
        AlertDialog(
            onDismissRequest = { showToc = false },
            title = { Text("目录（${chapters.size} 章）") },
            text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    itemsIndexed(chapters) { i, ch ->
                        Text(
                            ch.title,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showToc = false; onRead(chapters, i) }
                                .padding(vertical = 10.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showToc = false }) { Text("关闭") } },
        )
    }
}

@Composable
private fun DetailInfoRow(
    glyph: String,
    label: String,
    value: String,
    action: String? = null,
    fg: Color = Color.White,
    onAction: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(glyph, fontSize = 10.sp, color = fg)
        }
        Spacer(Modifier.width(9.dp))
        Text(
            "$label：",
            fontSize = 13.sp,
            color = fg.copy(alpha = 0.7f),
        )
        Text(
            value,
            fontSize = 13.sp,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (action != null && onAction != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                action,
                fontSize = 12.sp,
                color = Color(0xFF8AB4FF),
                modifier = Modifier.clickable(onClick = onAction),
            )
        }
    }
}

private fun safeName(raw: String): String =
    raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(60).ifBlank { "novel" }

@Composable
private fun ActionPill(text: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        contentColor = tint,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean,
    filled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = when {
            !filled -> MaterialTheme.colorScheme.surfaceVariant
            enabled -> FishColors.Blue
            else -> FishColors.Blue.copy(alpha = 0.4f)
        },
        contentColor = if (filled && enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
            Text(
                text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
