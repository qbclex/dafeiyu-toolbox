package com.dafeiyu.toolsapp.feature.culture.novel

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Brush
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
import com.dafeiyu.toolsapp.ui.shell.AppCard
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.FishColors
import com.dafeiyu.toolsapp.ui.shell.SettingsGroup
import com.dafeiyu.toolsapp.ui.shell.SettingsGroupTitle
import com.dafeiyu.toolsapp.ui.shell.SettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 小说阅读 —— 对齐鱼儿工具箱 v101：
 * 首页「推荐 / 书架 / 阅读历史 / 下载」四个页签 + 多源搜索，书籍详情页，阅读器单独一屏。
 */
@Composable
fun NovelScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf<NovelStage>(NovelStage.Home) }
    val pendingImport by NovelImportBridge.pending
    val pendingRss by NovelImportBridge.pendingRss
    // 收到网站一键导入时回到首页，由首页自动弹出书源管理并开始导入
    LaunchedEffect(pendingImport) {
        if (!pendingImport.isNullOrBlank()) stage = NovelStage.Home
    }
    // 收到订阅源一键导入时，直接进订阅源页并自动导入
    LaunchedEffect(pendingRss) {
        if (!pendingRss.isNullOrBlank()) {
            stage = NovelStage.RssSources(pendingRss)
            NovelImportBridge.consumeRss()
        }
    }
    // 逐级返回：阅读 → 详情 → 搜索结果 → 首页；从书架/历史进来的详情返回首页
    fun backFromDetail(d: NovelStage.Detail): NovelStage =
        d.from?.let { NovelStage.Search(it.keyword, it.result, it.mediaType) } ?: NovelStage.Home

    BackHandler(enabled = stage !is NovelStage.Home) {
        stage = when (val current = stage) {
            is NovelStage.Search -> NovelStage.Home
            is NovelStage.Detail -> backFromDetail(current)
            is NovelStage.Read -> NovelStage.Detail(current.hit, current.from)
            is NovelStage.Media -> NovelStage.Detail(current.hit, current.from)
            is NovelStage.RssSources -> NovelStage.Home
            NovelStage.Home -> NovelStage.Home
        }
    }
    when (val s = stage) {
        NovelStage.Home -> NovelHome(
            onBack = onBack,
            onOpen = { hit -> stage = NovelStage.Detail(hit) },
            onSearch = { keyword -> stage = NovelStage.Search(keyword) },
            onOpenRss = { stage = NovelStage.RssSources() },
            pendingImport = pendingImport,
        )

        is NovelStage.Search -> androidx.compose.runtime.key(s.keyword) {
            NovelSearchScreen(
                initialQuery = s.keyword,
                initialResult = s.result,
                initialMediaType = s.mediaType,
                onBack = { stage = NovelStage.Home },
                onOpen = { hit, search, keyword, mediaType ->
                    stage = NovelStage.Detail(
                        hit = hit,
                        from = NovelStage.Search(keyword, search, mediaType),
                    )
                },
            )
        }

        is NovelStage.Detail -> NovelDetail(
            hit = s.hit,
            search = s.from?.result,
            onBack = { stage = backFromDetail(s) },
            onRead = { chapters, index ->
                val isMedia = s.hit.mediaType == 1 || s.hit.mediaType == 4
                stage = if (isMedia) NovelStage.Media(s.hit, chapters, index, s.from)
                else NovelStage.Read(s.hit, chapters, index, s.from)
            },
            onSourceChanged = { next ->
                NovelStore.updateMeta(context, next.url, next.kind, next.extra)
                stage = NovelStage.Detail(next, s.from)
            },
            onHitResolved = { next ->
                NovelStore.updateMeta(context, next.url, next.kind, next.extra)
                stage = NovelStage.Detail(next, s.from)
            },
        )

        is NovelStage.Read -> {
            // 阅读界面不显示音乐迷你悬浮窗（避免遮挡文字），音乐控制交给系统媒体胶囊
            DisposableEffect(Unit) {
                com.dafeiyu.toolsapp.feature.recommend.music.MusicFloatVisibility.suppressed.value = true
                onDispose { com.dafeiyu.toolsapp.feature.recommend.music.MusicFloatVisibility.suppressed.value = false }
            }
            // 阅读页交给 legado 原版引擎（工具箱内 ReadBookActivity）承载。
            // 用 key 保证每次进入阅读页只启动一次 Activity。
            androidx.compose.runtime.key(s.hit.url + "|" + s.index) {
                LaunchedEffect(Unit) {
                    LegadoReaderLauncher.open(
                        context = context,
                        hit = s.hit,
                        chapters = s.chapters,
                        startIndex = s.index,
                        search = s.from?.result,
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
            // 观察宿主 Activity 的生命周期（LocalLifecycleOwner 在 NavHost 内是返回栈条目，
            // 启动外部阅读 Activity 时不一定派发 ON_STOP/ON_RESUME）。
            val hostLifecycle = (context as? androidx.activity.ComponentActivity)?.lifecycle
                ?: LocalLifecycleOwner.current.lifecycle
            DisposableEffect(hostLifecycle) {
                var wentBackground = false
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> wentBackground = true
                        Lifecycle.Event.ON_RESUME -> if (wentBackground) {
                            stage = NovelStage.Detail(s.hit, s.from)
                            wentBackground = false
                        }
                        else -> Unit
                    }
                }
                hostLifecycle.addObserver(observer)
                onDispose { hostLifecycle.removeObserver(observer) }
            }
        }

        is NovelStage.Media -> {
            NovelMediaScreen(
                hit = s.hit,
                chapters = s.chapters,
                initialIndex = s.index,
                onBack = { stage = NovelStage.Detail(s.hit, s.from) },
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

        is NovelStage.RssSources -> RssSourceScreen(
            initialImportUrl = s.initialImportUrl,
            onBack = { stage = NovelStage.Home },
        )
    }
}

private sealed interface NovelStage {
    data object Home : NovelStage
    /** 独立搜索页：对齐 legado 的搜索框 + 历史/书架 + 流式结果列表。 */
    data class Search(
        val keyword: String = "",
        val result: NovelKit.SearchResult? = null,
        val mediaType: Int = 0,
    ) : NovelStage
    data class Detail(
        val hit: NovelKit.Hit,
        /** 从搜索结果进来时记录来源，返回时回到原搜索结果；从书架/历史进来为 null，返回首页。 */
        val from: Search? = null,
    ) : NovelStage
    data class Read(
        val hit: NovelKit.Hit,
        val chapters: List<NovelKit.Chapter>,
        val index: Int,
        val from: Search? = null,
    ) : NovelStage
    data class Media(
        val hit: NovelKit.Hit,
        val chapters: List<NovelKit.Chapter>,
        val index: Int,
        val from: Search? = null,
    ) : NovelStage
    /** 订阅源（RSS）浏览。 */
    data class RssSources(val initialImportUrl: String? = null) : NovelStage
}

// ---------------------------------------------------------------------------
// 首页
// ---------------------------------------------------------------------------

// ---------------------------------------------------------------------------
// 首页
// ---------------------------------------------------------------------------

private data class HomeTabSpec(val label: String, val icon: ImageVector)

private val HOME_TABS = listOf(
    HomeTabSpec("推荐", Icons.Rounded.Explore),
    HomeTabSpec("书架", Icons.Rounded.Bookmark),
    HomeTabSpec("历史", Icons.Rounded.History),
    HomeTabSpec("下载", Icons.Rounded.Download),
)

/** 无封面书/精选卡的渐变底，按书名哈希稳定取一组，深浅主题下都能衬白字。 */
private val COVER_GRADIENTS = listOf(
    listOf(Color(0xFF4D6BFE), Color(0xFF7C4DFF)),
    listOf(Color(0xFF00897B), Color(0xFF1F6F8B)),
    listOf(Color(0xFFE65100), Color(0xFFD84315)),
    listOf(Color(0xFF6A1B9A), Color(0xFF3F51B5)),
    listOf(Color(0xFF2E7D32), Color(0xFF00695C)),
    listOf(Color(0xFF283593), Color(0xFF1565C0)),
    listOf(Color(0xFFAD1457), Color(0xFF6A1B9A)),
    listOf(Color(0xFF455A64), Color(0xFF546E7A)),
)

private fun gradientFor(key: String): List<Color> =
    COVER_GRADIENTS[(key.hashCode() and 0x7fffffff) % COVER_GRADIENTS.size]

private fun relativeTime(at: Long): String {
    if (at <= 0L) return ""
    val diff = System.currentTimeMillis() - at
    return when {
        diff < 60_000L -> "刚刚"
        diff < 3_600_000L -> "${diff / 60_000L} 分钟前"
        diff < 86_400_000L -> "${diff / 3_600_000L} 小时前"
        diff < 7 * 86_400_000L -> "${diff / 86_400_000L} 天前"
        else -> SimpleDateFormat("MM-dd", Locale.CHINA).format(Date(at))
    }
}

private suspend fun fetchRankList(gender: String, category: String): List<NovelHotListKit.Book> =
    withContext(Dispatchers.IO) {
        runCatching {
            NewsNet.get(
                NovelHotListKit.url(gender, category, NovelHotListKit.RANKS.first().second),
                readTimeoutMs = 15_000,
            ).getOrNull()?.let(NovelHotListKit::parse).orEmpty()
        }.getOrDefault(emptyList())
    }

/** 女频的「全部」接口会退回默认男频榜，这里直接用女频分类，保证切换后书目真的变化。 */
private val HOME_MALE_CATES = NovelHotListKit.MALE_CATEGORIES
private val HOME_FEMALE_CATES = NovelHotListKit.FEMALE_CATEGORIES.filter { it != NovelHotListKit.ALL }

private fun formatHeat(raw: String): String {
    val n = raw.toLongOrNull() ?: return ""
    return when {
        n >= 10_000L -> "热度 ${String.format(Locale.CHINA, "%.1f", n / 10_000f)}万"
        n > 0L -> "热度 $n"
        else -> ""
    }
}

@Composable
private fun NovelHome(
    onBack: () -> Unit,
    onOpen: (NovelKit.Hit) -> Unit,
    onSearch: (String) -> Unit,
    onOpenRss: () -> Unit = {},
    pendingImport: String? = null,
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var shelf by remember { mutableStateOf(NovelStore.shelf(context)) }
    var history by remember { mutableStateOf(NovelStore.history(context)) }
    var downloads by remember { mutableStateOf(NovelStore.downloads(context)) }
    var rank by remember { mutableStateOf(NovelStore.rank(context)) }
    var showSourceManager by remember { mutableStateOf(false) }
    var importSheetUrl by remember { mutableStateOf<String?>(null) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    LaunchedEffect(pendingImport) {
        if (!pendingImport.isNullOrBlank()) {
            importSheetUrl = pendingImport
            showSourceManager = true
            NovelImportBridge.consume()
        }
    }
    var rankGender by remember { mutableStateOf(NovelHotListKit.GENDER_MALE) }
    var rankCate by remember { mutableStateOf(NovelHotListKit.ALL) }
    var rankTick by remember { mutableIntStateOf(0) }
    var rankLoading by remember { mutableStateOf(false) }
    var rankFailed by remember { mutableStateOf(false) }
    var rankKey by remember {
        mutableStateOf(NovelHotListKit.GENDER_MALE + "|" + NovelHotListKit.ALL)
    }
    val sourceCount = remember { SourceRepository.sourceCount(context) }
    val freshAfter = remember { 30 * 60_000L }

    // 热榜：默认缓存秒开，30 分钟过期后台刷新；切换男/女频或分类时重新拉取。
    LaunchedEffect(rankGender, rankCate, rankTick) {
        val key = "$rankGender|$rankCate"
        val isDefault =
            rankGender == NovelHotListKit.GENDER_MALE && rankCate == NovelHotListKit.ALL
        rankFailed = false
        if (key == rankKey && rank.isNotEmpty()) {
            val fresh = System.currentTimeMillis() - NovelStore.rankSavedAt(context) <= freshAfter
            if (fresh || !isDefault) return@LaunchedEffect
        }
        if (key != rankKey) {
            rank = emptyList()
            rankKey = key
        }
        rankLoading = true
        val fresh = fetchRankList(rankGender, rankCate)
        if (fresh.isNotEmpty()) {
            rank = fresh
            if (isDefault) NovelStore.saveRank(context, fresh)
        } else if (rank.isEmpty()) {
            rankFailed = true
        }
        rankLoading = false
    }

    fun refreshLists() {
        shelf = NovelStore.shelf(context)
        history = NovelStore.history(context)
        downloads = NovelStore.downloads(context)
    }

    SettingsPage("小说", "多源搜索 · 热门推荐 · 在线阅读", onBack) {
        // 搜索 + 书源入口
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).clickable { onSearch("") },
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.clickable {
                    showSourceManager = true
                    Feedback.tap(context)
                },
            ) {
                Row(
                    Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = FishColors.Blue,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("书源", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "$sourceCount",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.clickable {
                    onOpenRss()
                    Feedback.tap(context)
                },
            ) {
                Row(
                    Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.RssFeed,
                        contentDescription = null,
                        tint = FishColors.Blue,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("订阅", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (showSourceManager) SourceManagerSheet(
            initialImportUrl = importSheetUrl,
            onDismiss = { showSourceManager = false; importSheetUrl = null },
        )

        Spacer(Modifier.height(12.dp))

        // 分段式页签
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            corner = 16.dp,
        ) {
            Row(Modifier.padding(4.dp)) {
                HOME_TABS.forEachIndexed { index, spec ->
                    val on = tab == index
                    val count = when (index) {
                        1 -> shelf.size
                        2 -> history.size
                        3 -> downloads.size
                        else -> 0
                    }
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) FishColors.Blue else Color.Transparent)
                            .clickable {
                                tab = index
                                refreshLists()
                                if (index == 0 && rank.isEmpty() && !rankLoading) rankTick++
                                Feedback.tap(context)
                            }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            spec.icon,
                            contentDescription = null,
                            tint = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            spec.label,
                            fontSize = 12.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        if (count > 0) {
                            Spacer(Modifier.width(3.dp))
                            Text(
                                "$count",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (on) Color.White.copy(alpha = 0.8f) else FishColors.Blue,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (tab) {
            0 -> {
                val cont = history.firstOrNull()
                if (cont != null) {
                    ContinueReadingCard(cont) { onOpen(cont.toHit()) }
                    Spacer(Modifier.height(18.dp))
                }

                SectionHeader("热门推荐", "编辑精选 · ${NovelKit.HOT.size} 本")
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NovelKit.HOT.forEach { book -> HotBookCard(book) { onSearch(book.title) } }
                }

                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader("实时热榜", "按分类 · 小说热榜", modifier = Modifier.weight(1f))
                    GenderSwitch(rankGender) { g ->
                        if (g != rankGender) {
                            rankGender = g
                            val cates = if (g == NovelHotListKit.GENDER_FEMALE) HOME_FEMALE_CATES else HOME_MALE_CATES
                            if (rankCate !in cates) rankCate = cates.first()
                            Feedback.tap(context)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val cates = if (rankGender == NovelHotListKit.GENDER_FEMALE) HOME_FEMALE_CATES else HOME_MALE_CATES
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    cates.forEach { cate ->
                        val on = rankCate == cate
                        Surface(
                            color = if (on) FishColors.Blue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                if (rankCate != cate) {
                                    rankCate = cate
                                    Feedback.tap(context)
                                }
                            },
                        ) {
                            Text(
                                cate,
                                fontSize = 12.sp,
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (on) FishColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                when {
                    rankLoading && rank.isEmpty() -> RankLoadingCard()
                    rankFailed && rank.isEmpty() -> EmptyState(
                        icon = Icons.Rounded.LocalFireDepartment,
                        title = "热榜加载失败",
                        hint = "网络连接失败或榜单暂时不可用，稍后重试",
                        action = "重试",
                        onAction = { rankTick++ },
                    )
                    rank.isEmpty() -> EmptyState(
                        icon = Icons.Rounded.LocalFireDepartment,
                        title = "榜单暂时没有数据",
                        hint = "换个性别或榜单试试",
                        action = "重试",
                        onAction = { rankTick++ },
                    )
                    else -> {
                        val top = rank.first()
                        RankHeroCard(top) { onSearch(top.title) }
                        val rest = rank.drop(1).take(9)
                        if (rest.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            AppCard(
                                modifier = Modifier.fillMaxWidth(),
                                corner = 20.dp,
                            ) {
                                Column(Modifier.padding(vertical = 4.dp)) {
                                    rest.forEachIndexed { i, book ->
                                        RankRow(index = i + 2, book = book) { onSearch(book.title) }
                                        if (i != rest.lastIndex) RankDivider()
                                    }
                                }
                            }
                        }
                        if (rankLoading) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "正在刷新榜单…",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }
            }

            1 -> {
                if (shelf.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Bookmark,
                        title = "书架还是空的",
                        hint = "搜索想看的书，在详情页点「加入书架」",
                        action = "去搜索",
                        onAction = { onSearch("") },
                    )
                } else {
                    val rows = shelf.chunked(3)
                    Text(
                        "共 ${shelf.size} 本 · 长按封面可移出书架",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                    )
                    rows.forEachIndexed { rowIdx, rowItems ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { saved ->
                                ShelfCoverItem(
                                    saved = saved,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpen(saved.toHit()) },
                                    onLongClick = {
                                        NovelStore.removeShelf(context, saved.url)
                                        refreshLists()
                                        Feedback.done(context)
                                    },
                                )
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                        if (rowIdx != rows.lastIndex) Spacer(Modifier.height(16.dp))
                    }
                }
            }

            2 -> {
                if (history.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.History,
                        title = "还没有阅读记录",
                        hint = "开始阅读后，这里会自动记录读到哪一章",
                        action = "去搜索",
                        onAction = { onSearch("") },
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "共 ${history.size} 条 · 长按可删除单条",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { confirmClearHistory = true },
                        ) {
                            Text(
                                "清空",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                    history.forEach { saved ->
                        HistoryCard(
                            saved = saved,
                            onClick = { onOpen(saved.toHit()) },
                            onLongClick = {
                                NovelStore.removeHistory(context, saved.url)
                                refreshLists()
                                Feedback.done(context)
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            else -> {
                if (downloads.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Download,
                        title = "还没有离线下载",
                        hint = "在书籍详情页点「下载全本」即可离线缓存",
                        action = "去搜索",
                        onAction = { onSearch("") },
                    )
                } else {
                    Text(
                        "共 ${downloads.size} 本 · 文件保存在应用目录 novel/ 下",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                    )
                    downloads.forEach { d ->
                        AppCard(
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
                                        refreshLists()
                                        Feedback.done(context)
                                    },
                                ),
                            corner = 20.dp,
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FishColors.Green.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = FishColors.Green,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        d.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    val frac = if (d.total > 0) {
                                        (d.done.toFloat() / d.total).coerceIn(0f, 1f)
                                    } else 0f
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    ) {
                                        if (frac > 0f) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth(frac.coerceAtLeast(0.03f))
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(FishColors.Green),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "已下载 ${d.done}/${d.total} 章 · ${d.path.substringAfterLast('/')}",
                                        fontSize = 10.sp,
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

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text("清空阅读历史？") },
            text = { Text("将删除全部 ${history.size} 条阅读记录，书架里的书不会受影响。") },
            confirmButton = {
                TextButton(onClick = {
                    NovelStore.clearHistory(context)
                    history = NovelStore.history(context)
                    confirmClearHistory = false
                    Feedback.done(context)
                }) { Text("清空", color = FishColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String = "", modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(FishColors.Blue),
        )
        Spacer(Modifier.width(7.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.width(7.dp))
            Text(
                subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 书封面：可信图床直接加载；sm.cn 可疑封面先校验，取不到可靠封面时用渐变 + 首字占位。 */
@Composable
private fun BookCover(
    cover: String,
    title: String,
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp,
    author: String = "",
) {
    NovelCoverImage(cover, title, author, modifier, corner)
}

@Composable
private fun ContinueReadingCard(saved: NovelStore.Saved, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(FishColors.Blue, FishColors.DeepBlue)))
            .clickable(onClick = onClick),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp, 70.dp).clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (saved.cover.isNotBlank()) {
                    RemoteThumb(saved.cover, Modifier.fillMaxSize())
                } else {
                    Box(
                        Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "继续阅读",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    saved.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${saved.author.ifBlank { "佚名" }} · " +
                        saved.chapterTitle.ifBlank { "第 ${saved.chapterIndex + 1} 章" },
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "继续阅读",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun HotBookCard(book: NovelKit.HotBook, onClick: () -> Unit) {
    Box(
        Modifier
            .width(112.dp)
            .height(154.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradientFor(book.title + book.author)))
            .clickable(onClick = onClick),
    ) {
        if (book.coverAsset.isNotBlank()) {
            AssetNovelCover(book.coverAsset, Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.04f),
                        0.45f to Color.Black.copy(alpha = 0.12f),
                        1f to Color.Black.copy(alpha = 0.82f),
                    )
                )
            )
        } else {
            Text(
                book.title.take(1),
                fontSize = 76.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 12.dp),
            )
        }
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Surface(
                color = Color.Black.copy(alpha = if (book.coverAsset.isNotBlank()) 0.42f else 0.22f),
                contentColor = Color.White,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    book.genre,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                book.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                book.author,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GenderSwitch(value: String, onChange: (String) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(Modifier.padding(3.dp)) {
            listOf(NovelHotListKit.GENDER_MALE, NovelHotListKit.GENDER_FEMALE).forEach { g ->
                val on = value == g
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (on) FishColors.Blue else Color.Transparent)
                        .clickable { if (!on) onChange(g) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        g,
                        fontSize = 11.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun rankDescription(book: NovelHotListKit.Book): String =
    book.description.replace(Regex("\\s+"), " ").trim().take(80)

@Composable
private fun RankHeroCard(book: NovelHotListKit.Book, onClick: () -> Unit) {
    AppCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        corner = 22.dp,
    ) {
        Row(Modifier.padding(14.dp)) {
            Box(Modifier.size(88.dp, 120.dp)) {
                BookCover(book.icon, book.title, Modifier.fillMaxSize(), corner = 14.dp, author = book.author)
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(FishColors.Blue)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text("TOP 1", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    book.title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        listOf(book.author, book.status).filter { it.isNotBlank() }.joinToString(" · "),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (book.score.toFloatOrNull()?.let { it > 0f } == true) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "★ ${book.score}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FishColors.Orange,
                        )
                    }
                }
                val desc = rankDescription(book)
                if (desc.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        desc,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = FishColors.Blue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("搜索阅读", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RankRow(index: Int, book: NovelHotListKit.Book, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$index",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (index <= 3) FishColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.width(24.dp),
        )
        BookCover(book.icon, book.title, Modifier.size(42.dp, 56.dp), corner = 9.dp, author = book.author)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                book.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                listOf(book.author, book.status).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val right = when {
            book.score.toFloatOrNull()?.let { it > 0f } == true -> "★ ${book.score}"
            book.hotLabel.isNotBlank() -> book.hotLabel
            else -> formatHeat(book.hhHot)
        }
        if (right.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                right,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 92.dp),
            )
        }
    }
}

@Composable
private fun RankDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 76.dp, end = 12.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
    )
}

@Composable
private fun RankLoadingCard() {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 22.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 34.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                "正在获取热榜…",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    hint: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 22.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(FishColors.Blue.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = FishColors.Blue, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                hint,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
            )
            if (action != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = FishColors.Blue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.clickable(onClick = onAction),
                ) {
                    Text(
                        action,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfCoverItem(
    saved: NovelStore.Saved,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            BookCover(saved.cover, saved.title, Modifier.fillMaxSize(), corner = 12.dp)
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                        ),
                    )
                    .padding(start = 7.dp, end = 7.dp, top = 14.dp, bottom = 6.dp),
            ) {
                Text(
                    saved.chapterTitle.ifBlank { "第 ${saved.chapterIndex + 1} 章" },
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            saved.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            saved.author.ifBlank { "佚名" },
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HistoryCard(saved: NovelStore.Saved, onClick: () -> Unit, onLongClick: () -> Unit) {
    AppCard(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        corner = 20.dp,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCover(saved.cover, saved.title, Modifier.size(50.dp, 68.dp), corner = 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        saved.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val time = relativeTime(saved.updatedAt)
                    if (time.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(time, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "${saved.author.ifBlank { "佚名" }} · ${saved.source}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FishColors.Blue.copy(alpha = 0.13f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            "第 ${saved.chapterIndex + 1} 章",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = FishColors.Blue,
                        )
                    }
                    if (saved.chapterTitle.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            saved.chapterTitle,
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

/**
 * 独立搜索页，结构与 legado-E 的 SearchActivity 对齐：
 * 顶部搜索框 → 输入时的书架/历史联想 → 2dp 顶部进度条 + 右下角停止按钮 → 紧凑结果列表。
 */
@Composable
private fun NovelSearchScreen(
    initialQuery: String,
    initialResult: NovelKit.SearchResult? = null,
    initialMediaType: Int = 0,
    onBack: () -> Unit,
    // 参数依次为：命中书籍、当前结果快照、本次搜索关键词、当前媒体页签类型（返回搜索页时据此恢复现场）
    onOpen: (NovelKit.Hit, NovelKit.SearchResult?, String, Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    var query by remember { mutableStateOf(initialQuery) }
    var resultFor by remember { mutableStateOf(initialQuery) }
    var submitted by remember { mutableStateOf(initialQuery.isNotBlank()) }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(initialResult) }
    var sourceFilter by remember { mutableStateOf("") }
    var showSourceFilter by remember { mutableStateOf(false) }
    var showSourceManager by remember { mutableStateOf(false) }
    var precise by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(NovelStore.recentSearches(context)) }
    var activeSearch by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var mediaTab by remember {
        mutableStateOf(NovelKit.MediaTab.entries.firstOrNull { it.type == initialMediaType } ?: NovelKit.MediaTab.NOVEL)
    }

    fun resetToInput() {
        activeSearch?.cancel()
        activeSearch = null
        searching = false
        submitted = false
        results = null
        sourceFilter = ""
    }

    fun runSearch(keyword: String, type: Int = mediaTab.type) {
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

        val cached = NovelKit.cachedSearch(context, kw, type)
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
                mediaType = type,
                onBatch = { hits, batchOutcomes ->
                    if (hits.isNotEmpty()) {
                        results = NovelKit.SearchResult(hits, batchOutcomes)
                    }
                },
                onDone = { hits, outcomes ->
                    if (hits.isNotEmpty()) NovelKit.saveSearch(context, kw, hits, type)
                    results = NovelKit.SearchResult(hits, outcomes)
                    searching = false
                },
            )
        }
    }

    LaunchedEffect(initialQuery) {
        // 从详情返回搜索结果时直接复用已有结果，不重新发起搜索
        if (initialQuery.isNotBlank() && initialResult == null) runSearch(initialQuery)
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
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
                placeholder = { Text(mediaTab.hint, fontSize = 13.sp) },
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
        // 资源类型：小说 / 听书 / 短剧
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NovelKit.MediaTab.entries.forEach { tab ->
                FilterChip(
                    selected = mediaTab == tab,
                    onClick = {
                        if (mediaTab != tab) {
                            mediaTab = tab
                            sourceFilter = ""
                            if (submitted && query.isNotBlank()) runSearch(query, tab.type)
                            else {
                                activeSearch?.cancel()
                                searching = false
                                results = null
                            }
                        }
                    },
                    label = { Text(tab.label, fontSize = 12.sp) },
                )
            }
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
                                    modifier = Modifier.clickable { onOpen(saved.toHit(), null, resultFor, mediaTab.type) },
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
                    EmptyLine(
                        if (precise) "没有精确匹配的结果，可关掉「精确」再试"
                        else when (mediaTab) {
                            NovelKit.MediaTab.AUDIO -> "没有找到有声书，可在书源里导入更多听书源"
                            NovelKit.MediaTab.VIDEO -> "没有找到短剧，可在书源里导入更多短剧源"
                            else -> NovelKit.EMPTY
                        },
                    )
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
                                onOpen(hit, results, resultFor, mediaTab.type)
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
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        corner = 16.dp,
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
                if (hit.mediaType != 0) {
                    Surface(
                        color = FishColors.Blue.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            if (hit.mediaType == 1) "听书" else "短剧",
                            fontSize = 10.sp,
                            color = FishColors.Blue,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                }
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
    AppCard(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        corner = 18.dp,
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
                val detailTitle = when (hit.mediaType) {
                    1 -> "有声书详情"
                    4 -> "短剧详情"
                    else -> "书籍详情"
                }
                Text(
                    detailTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                if (hit.mediaType == 0) {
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
                    label = if (hit.mediaType == 4) "剧集" else "目录",
                    value = if (loading) "正在拉取…"
                    else if (hit.mediaType == 4) "共 ${chapters.size} 集"
                    else "共 ${chapters.size} 章",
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
                    when (hit.mediaType) {
                        1 -> "来自听书书源，点击「开始聆听」即可在线播放；支持上一章/下一章与后台切集。"
                        4 -> "来自短剧书源，点击「开始观看」即可在线播放；支持上一集/下一集与自动连播。"
                        else -> "本书来自内置多源搜索，点击「开始阅读」即可进入阅读页；阅读页支持目录、听书、自动阅读、字体、护眼、翻页与背景设置。"
                    }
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
                        (saved?.chapterIndex ?: 0) > 0 -> when (hit.mediaType) {
                            1 -> "继续聆听"
                            4 -> "继续观看"
                            else -> "继续阅读"
                        }
                        else -> when (hit.mediaType) {
                            1 -> "开始聆听"
                            4 -> "开始观看"
                            else -> "开始阅读"
                        }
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
