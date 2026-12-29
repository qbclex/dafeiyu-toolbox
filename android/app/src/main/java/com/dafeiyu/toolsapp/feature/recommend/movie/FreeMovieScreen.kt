package com.dafeiyu.toolsapp.feature.recommend.movie

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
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
import com.dafeiyu.toolsapp.ui.shell.LocalAppDark
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.douban.DoubanKit
import com.dafeiyu.toolsapp.feature.settings.moviesources.MovieSourceIo
import com.dafeiyu.toolsapp.feature.settings.moviesources.SharedMovieSourceBackend
import com.dafeiyu.toolsapp.feature.settings.moviesources.TvBoxImporter
import com.dafeiyu.toolsapp.feature.settings.moviesources.UserMovieSourceStore
import com.dafeiyu.toolsapp.feature.settings.moviesources.UserLiveStore
import com.dafeiyu.toolsapp.feature.settings.moviesources.LiveChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 一次播放请求：片源 + 起始线路 / 集数 / 进度。 */
private data class PlayRequest(
    val movie: FreeMovieKit.Movie,
    val variantIndex: Int = 0,
    val episodeIndex: Int = 0,
    val positionMs: Long = 0L,
)

/** 搜索页状态。 */
private data class SearchUi(
    val keyword: String = "",
    val searching: Boolean = false,
    val finished: Boolean = false,
    val movies: List<FreeMovieKit.Movie> = emptyList(),
    val bySource: Map<String, List<FreeMovieKit.Movie>> = emptyMap(),
    val scanned: Int = 0,
    val total: Int = 0,
)

internal tailrec fun Context.findMovieActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findMovieActivity()
    else -> null
}

private fun loadHistory(prefs: SharedPreferences): List<WatchEntry> {
    val raw = prefs.getString("history", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isBlank()) continue
                add(
                    WatchEntry(
                        name = name,
                        pic = o.optString("pic"),
                        sourceName = o.optString("sourceName"),
                        episode = o.optString("episode"),
                        positionMs = o.optLong("positionMs"),
                        durationMs = o.optLong("durationMs"),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveHistory(prefs: SharedPreferences, list: List<WatchEntry>) {
    val arr = JSONArray()
    list.forEach { e ->
        arr.put(
            JSONObject().apply {
                put("name", e.name)
                put("pic", e.pic)
                put("sourceName", e.sourceName)
                put("episode", e.episode)
                put("positionMs", e.positionMs)
                put("durationMs", e.durationMs)
            },
        )
    }
    prefs.edit().putString("history", arr.toString()).apply()
}

private fun loadRecentSearches(prefs: SharedPreferences): List<String> {
    val raw = prefs.getString("searches", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val kw = arr.optString(i)
                if (kw.isNotBlank()) add(kw)
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveRecentSearches(prefs: SharedPreferences, list: List<String>) {
    val arr = JSONArray()
    list.forEach { arr.put(it) }
    prefs.edit().putString("searches", arr.toString()).apply()
}

/**
 * 影视中心（仿暮光工具箱 4.1.2 深色界面）：
 * 推荐 / 筛选 / 番剧 / 排行 四个 Tab，顶部搜索、观看历史、更多（源管理 / 侵权处理），
 * 点海报按片名聚合搜索可用线路，点击结果进入全屏播放页。
 */
@Composable
fun FreeMovieScreen() {
    val context = LocalContext.current
    val appDark = LocalAppDark.current
    androidx.compose.runtime.SideEffect { MovieColors.applyLight(!appDark) }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("movie_hub", Context.MODE_PRIVATE) }
    val io = remember(context) { MovieSourceIo(SharedMovieSourceBackend(context)) }
    val userStore = remember(context) { UserMovieSourceStore(context) }
    val initialUser = remember { userStore.load() }
    val liveStore = remember(context) { UserLiveStore(context) }
    val initialLive = remember { liveStore.load() }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val toast: (String) -> Unit = remember(context) {
        { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
    }

    // ---------- 页面与弹层 ----------
    var tab by remember { mutableIntStateOf(0) }
    var tabForward by remember { mutableStateOf(true) }
    var menuOpen by remember { mutableStateOf(false) }
    var sourcesOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var enabledIds by remember { mutableStateOf(io.loadEnabled() + initialUser.map { it.id }) }
    var userSources by remember { mutableStateOf(initialUser) }
    var importingTvBox by remember { mutableStateOf(false) }
    var liveChannels by remember { mutableStateOf(initialLive) }
    var importingLive by remember { mutableStateOf(false) }
    var livePlaying by remember { mutableStateOf<LiveChannel?>(null) }
    var playing by remember { mutableStateOf<PlayRequest?>(null) }
    var resolving by remember { mutableStateOf("") }

    // ---------- 搜索 ----------
    var input by remember { mutableStateOf("") }
    var search by remember { mutableStateOf(SearchUi()) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var selectedSource by remember { mutableStateOf("") }
    var recentSearches by remember { mutableStateOf(loadRecentSearches(prefs)) }

    // ---------- 观看历史 ----------
    var history by remember { mutableStateOf(loadHistory(prefs)) }
    fun upsertHistory(entry: WatchEntry) {
        if (history.firstOrNull() == entry) return
        val next = (listOf(entry) + history.filterNot { it.name == entry.name }).take(30)
        history = next
        saveHistory(prefs, next)
    }
    fun removeHistory(name: String) {
        val next = history.filterNot { it.name == name }
        history = next
        saveHistory(prefs, next)
    }

    // ---------- 豆瓣片单 ----------
    var homeItems by remember { mutableStateOf<List<DoubanKit.Item>>(emptyList()) }
    var homeLoading by remember { mutableStateOf(true) }
    var homeError by remember { mutableStateOf("") }
    var homeReload by remember { mutableIntStateOf(0) }

    var filterItems by remember { mutableStateOf<List<DoubanKit.Item>>(emptyList()) }
    var filterLoading by remember { mutableStateOf(true) }
    var filterError by remember { mutableStateOf("") }
    var filterReload by remember { mutableIntStateOf(0) }
    var cat by remember { mutableStateOf(DoubanKit.CATS[0]) }
    var type by remember { mutableStateOf(DoubanKit.TYPES[0]) }
    var region by remember { mutableStateOf(DoubanKit.REGIONS[0]) }
    var sort by remember { mutableIntStateOf(0) }
    var showFilter by remember { mutableStateOf(false) }

    var animeItems by remember { mutableStateOf<List<DoubanKit.Item>>(emptyList()) }
    var animeLoading by remember { mutableStateOf(true) }
    var animeError by remember { mutableStateOf("") }
    var animeReload by remember { mutableIntStateOf(0) }

    var rankItems by remember { mutableStateOf<List<DoubanKit.Item>>(emptyList()) }
    var rankLoading by remember { mutableStateOf(true) }
    var rankError by remember { mutableStateOf("") }
    var rankReload by remember { mutableIntStateOf(0) }

    LaunchedEffect(homeReload) {
        homeLoading = true
        homeError = ""
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(DoubanKit.listUrl(0, 24), readTimeoutMs = 8_000).mapCatching { DoubanKit.parse(it) }
        }
        val list = result.getOrNull()
        if (list == null) homeError = DoubanKit.CONNECT_FAIL else homeItems = list
        homeLoading = false
    }

    LaunchedEffect(cat, filterReload) {
        filterLoading = true
        filterError = ""
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(DoubanKit.listUrl(DoubanKit.baseFeed(cat), 100), readTimeoutMs = 8_000)
                .mapCatching { DoubanKit.parse(it) }
        }
        val list = result.getOrNull()
        if (list == null) filterError = DoubanKit.CONNECT_FAIL else filterItems = list
        filterLoading = false
    }

    LaunchedEffect(animeReload) {
        animeLoading = true
        animeError = ""
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(DoubanKit.listUrl(4, 100), readTimeoutMs = 8_000).mapCatching { DoubanKit.parse(it) }
        }
        val list = result.getOrNull()
        if (list == null) animeError = DoubanKit.CONNECT_FAIL else animeItems = list
        animeLoading = false
    }

    LaunchedEffect(rankReload) {
        rankLoading = true
        rankError = ""
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(DoubanKit.topUrl(60), readTimeoutMs = 8_000).mapCatching { DoubanKit.parse(it) }
        }
        val list = result.getOrNull()
        if (list == null) rankError = DoubanKit.CONNECT_FAIL else rankItems = list
        rankLoading = false
    }

    val filterShown = remember(filterItems, cat, type, region, sort) {
        val base = DoubanKit.filterCat(filterItems, cat)
        DoubanKit.sort(DoubanKit.filter(base, type, region), sort)
    }

    // ---------- 动作 ----------
    // 把用户导入的 TVBox 源注入聚合搜索
    LaunchedEffect(Unit) { FreeMovieKit.userSources = initialUser }

    fun importTvBox(url: String) {
        val u = url.trim()
        if (u.isEmpty() || importingTvBox) return
        scope.launch {
            importingTvBox = true
            val imported = runCatching { TvBoxImporter.importFromUrl(u) }.getOrDefault(emptyList())
            importingTvBox = false
            if (imported.isEmpty()) {
                toast("未在该接口找到可用的 MacCMS 影视源")
            } else {
                val merged = userStore.add(imported)
                val added = imported.filter { it.id !in userSources.map { s -> s.id } }
                userSources = merged
                FreeMovieKit.userSources = merged
                enabledIds = enabledIds + added.map { it.id }
                toast("已导入 ${imported.size} 个影视源（去重后新增 ${added.size}）")
            }
        }
    }

    fun removeUserSource(id: String) {
        userSources = userStore.remove(id)
        FreeMovieKit.userSources = userSources
        enabledIds = enabledIds - id
    }

    fun importLives(url: String) {
        val u = url.trim()
        if (u.isEmpty() || importingLive) return
        scope.launch {
            importingLive = true
            val channels = runCatching { TvBoxImporter.importLives(u) }.getOrDefault(emptyList())
            importingLive = false
            if (channels.isEmpty()) {
                toast("未在该接口解析到可用的直播频道")
            } else {
                val before = liveChannels.size
                val merged = liveStore.add(channels)
                liveChannels = merged
                toast("已导入 ${channels.size} 个频道（去重后新增 ${merged.size - before}）")
            }
        }
    }

    /** 直接加载一个 m3u / txt 直播列表（内置直播源一键导入）。 */
    fun importLiveList(url: String, name: String) {
        val u = url.trim()
        if (u.isEmpty() || importingLive) return
        scope.launch {
            importingLive = true
            val channels = runCatching { TvBoxImporter.importLiveList(u) }.getOrDefault(emptyList())
            importingLive = false
            if (channels.isEmpty()) {
                toast("「$name」未解析到可播放频道")
            } else {
                val before = liveChannels.size
                val merged = liveStore.add(channels)
                liveChannels = merged
                toast("「$name」已导入 ${channels.size} 个频道（新增 ${merged.size - before}）")
            }
        }
    }

    fun removeLive(url: String) {
        liveChannels = liveStore.remove(url)
    }

    fun startSearch(raw: String) {
        val kw = raw.trim()
        if (kw.isEmpty()) return
        searchJob?.cancel()
        input = kw
        searchOpen = true
        val sources = FreeMovieKit.enabledSources(io.loadEnabled())
        search = SearchUi(keyword = kw, searching = true, total = sources.size)
        selectedSource = ""
        val nextRecent = (listOf(kw) + recentSearches.filterNot { it.equals(kw, ignoreCase = true) }).take(12)
        recentSearches = nextRecent
        saveRecentSearches(prefs, nextRecent)
        searchJob = scope.launch {
            FreeMovieKit.searchBySource(kw, sources, 12_000) { source, movies ->
                val sourceName = source.name
                val grouped = if (movies.isEmpty()) search.bySource
                else search.bySource + (sourceName to (search.bySource[sourceName].orEmpty() + movies).distinctBy { it.name }.take(40))
                search = search.copy(
                    movies = if (movies.isEmpty()) search.movies else FreeMovieKit.merge(search.movies, movies).take(60),
                    bySource = grouped,
                    scanned = search.scanned + 1,
                )
                if (selectedSource.isEmpty() && movies.isNotEmpty()) selectedSource = sourceName
            }
            search = search.copy(searching = false, finished = true)
        }
    }

    fun openMovie(item: DoubanKit.Item) {
        startSearch(item.title)
    }

    fun playFromSearch(movie: FreeMovieKit.Movie) {
        searchOpen = false
        playing = PlayRequest(movie)
    }

    fun resumeHistory(entry: WatchEntry) {
        if (resolving.isNotBlank()) return
        resolving = entry.name
        historyOpen = false
        scope.launch {
            val sources = FreeMovieKit.enabledSources(io.loadEnabled())
            val found = withContext(Dispatchers.IO) { FreeMovieKit.searchMerged(entry.name, sources, 9_000) }
            resolving = ""
            val movie = found.firstOrNull { it.name == entry.name } ?: found.firstOrNull()
            if (movie == null) {
                toast("没有找到《${entry.name}》的可用片源")
                return@launch
            }
            val vIdx = movie.variants.indexOfFirst { it.sourceName == entry.sourceName }.coerceAtLeast(0)
            val eps = movie.variants.getOrNull(vIdx)?.episodes.orEmpty()
            val eIdx = eps.indexOfFirst { it.name == entry.episode }.coerceAtLeast(0)
            playing = PlayRequest(movie, vIdx, eIdx, entry.positionMs)
        }
    }

    // ---------- 整体深色界面：状态栏 / 导航栏一律白色图标 ----------
    DisposableEffect(Unit) {
        val window = view.context.findMovieActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null && prevStatus != null) controller.isAppearanceLightStatusBars = prevStatus
            if (controller != null && prevNav != null) controller.isAppearanceLightNavigationBars = prevNav
        }
    }
    LaunchedEffect(Unit) {
        delay(150)
        val window = view.context.findMovieActivity()?.window ?: return@LaunchedEffect
        val c = WindowCompat.getInsetsController(window, view)
        c.isAppearanceLightStatusBars = false
        c.isAppearanceLightNavigationBars = false
    }

    BackHandler(
        enabled = playing == null && (sourcesOpen || historyOpen || searchOpen || tab != 0),
    ) {
        when {
            sourcesOpen -> sourcesOpen = false
            historyOpen -> historyOpen = false
            searchOpen -> {
                searchJob?.cancel()
                searchOpen = false
                input = ""
                search = SearchUi()
            }
            tab != 0 -> tab = 0
        }
    }

    Box(Modifier.fillMaxSize().background(MovieColors.Bg)) {
        when {
            sourcesOpen -> MovieSourcesPage(
                enabledIds = enabledIds,
                userSources = userSources,
                importing = importingTvBox,
                liveChannels = liveChannels,
                importingLive = importingLive,
                onToggle = { id, on -> enabledIds = io.setEnabled(id, on) },
                onSetAll = { on -> enabledIds = io.setAll(on) },
                onImportTvBox = { importTvBox(it) },
                onRemoveUserSource = { removeUserSource(it) },
                onImportLive = { importLives(it) },
                onImportLiveList = { url, name -> importLiveList(url, name) },
                onRemoveLive = { removeLive(it) },
                onPlayLive = { livePlaying = it },
                onBack = { sourcesOpen = false },
            )

            historyOpen -> MovieHistoryPage(
                entries = history,
                onBack = { historyOpen = false },
                onOpen = { resumeHistory(it) },
                onDelete = { removeHistory(it) },
            )

            searchOpen -> MovieSearchPage(
                input = input,
                onInput = { v ->
                    input = v
                    if (search.keyword != v.trim() || search.searching || search.finished) {
                        searchJob?.cancel()
                        search = SearchUi()
                    }
                },
                onSubmit = { startSearch(input) },
                onClear = {
                    input = ""
                    searchJob?.cancel()
                    search = SearchUi()
                },
                onBack = {
                    searchJob?.cancel()
                    searchOpen = false
                    input = ""
                    search = SearchUi()
                },
                searching = search.searching,
                finished = search.finished,
                movies = search.movies,
                bySource = search.bySource,
                selectedSource = selectedSource,
                onSelectSource = { selectedSource = it },
                scanned = search.scanned,
                totalSources = search.total,
                recent = recentSearches,
                hot = FreeMovieKit.HOT,
                onPickKeyword = { startSearch(it) },
                onClearRecent = {
                    recentSearches = emptyList()
                    saveRecentSearches(prefs, emptyList())
                },
                onPickMovie = { playFromSearch(it) },
            )

            else -> {
                Column(Modifier.fillMaxSize()) {
                    MovieTopBar(
                        title = "影视中心",
                        onBack = { backDispatcher?.onBackPressed() },
                        actions = {
                            MovieTopAction(Icons.Rounded.Search, "搜索") {
                                input = ""
                                search = SearchUi()
                                searchOpen = true
                            }
                            MovieTopAction(Icons.Rounded.History, "观看历史") { historyOpen = true }
                            Box {
                                MovieTopAction(Icons.Rounded.MoreVert, "更多") { menuOpen = true }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    modifier = Modifier.background(MovieColors.CardHi),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("源管理", color = MovieColors.Ink, fontSize = 15.sp) },
                                        onClick = {
                                            menuOpen = false
                                            enabledIds = io.loadEnabled()
                                            sourcesOpen = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("侵权和违规内容处理", color = MovieColors.Ink, fontSize = 15.sp) },
                                        onClick = {
                                            menuOpen = false
                                            toast("影视内容均来自第三方公开接口，本工具不存储任何视频；如遇侵权或违规内容，请在仓库提交反馈。")
                                        },
                                    )
                                }
                            }
                        },
                    )
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                val slide = tween<androidx.compose.ui.unit.IntOffset>(230, easing = FastOutSlowInEasing)
                                val appear = tween<Float>(190, easing = FastOutSlowInEasing)
                                val disappear = tween<Float>(150)
                                if (tabForward) {
                                    (slideInHorizontally(initialOffsetX = { it / 18 }, animationSpec = slide) + fadeIn(appear)) togetherWith
                                        (slideOutHorizontally(targetOffsetX = { -it / 22 }, animationSpec = slide) + fadeOut(disappear))
                                } else {
                                    (slideInHorizontally(initialOffsetX = { -it / 22 }, animationSpec = slide) + fadeIn(appear)) togetherWith
                                        (slideOutHorizontally(targetOffsetX = { it / 18 }, animationSpec = slide) + fadeOut(disappear))
                                }
                            },
                            label = "movieTab",
                            modifier = Modifier.fillMaxSize(),
                        ) { targetTab ->
                        when (targetTab) {
                            0 -> HomeTab(
                                items = homeItems,
                                loading = homeLoading,
                                error = homeError,
                                history = history,
                                onRetry = { homeReload++ },
                                onPickItem = { openMovie(it) },
                                onOpenHistory = { historyOpen = true },
                                onPickHistory = { resumeHistory(it) },
                            )

                            1 -> FilterTab(
                                shown = filterShown,
                                loading = filterLoading,
                                error = filterError,
                                onRetry = { filterReload++ },
                                onPick = { openMovie(it) },
                            )

                            2 -> AnimeTab(
                                items = animeItems,
                                loading = animeLoading,
                                error = animeError,
                                onRetry = { animeReload++ },
                                onPick = { openMovie(it) },
                            )

                            else -> RankTab(
                                items = rankItems,
                                loading = rankLoading,
                                error = rankError,
                                onRetry = { rankReload++ },
                                onPick = { openMovie(it) },
                            )
                        }
                        }
                        if (tab == 1) {
                            MovieFilterFab(
                                onClick = { showFilter = true },
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                            )
                        }
                    }
                    MovieBottomBar(activeTab = tab, onTab = { next ->
                        tabForward = next > tab
                        tab = next
                    })
                }

                if (showFilter) {
                    MovieFilterSheet(
                        cat = cat,
                        type = type,
                        region = region,
                        sort = sort,
                        onCat = { cat = it },
                        onType = { type = it },
                        onRegion = { region = it },
                        onSort = { sort = it },
                        onDismiss = { showFilter = false },
                    )
                }
            }
        }

        if (resolving.isNotBlank()) {
            Box(
                Modifier.fillMaxSize().background(Color(0x99000000)),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(MovieColors.CardHi)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("正在查找《$resolving》的片源…", color = MovieColors.Ink, fontSize = 13.sp)
                }
            }
        }
    }

    playing?.let { req ->
        FreeMoviePlayer(
            movie = req.movie,
            initialVariant = req.variantIndex,
            initialEpisode = req.episodeIndex,
            initialPositionMs = req.positionMs,
            onDismiss = { playing = null },
            onSave = { entry -> upsertHistory(entry) },
        )
    }

    livePlaying?.let { channel ->
        LivePlayerDialog(channel = channel, onDismiss = { livePlaying = null })
    }
}

// ==================================================================== 四个 Tab

@Composable
private fun HomeTab(
    items: List<DoubanKit.Item>,
    loading: Boolean,
    error: String,
    history: List<WatchEntry>,
    onRetry: () -> Unit,
    onPickItem: (DoubanKit.Item) -> Unit,
    onOpenHistory: () -> Unit,
    onPickHistory: (WatchEntry) -> Unit,
) {
    when {
        loading && items.isEmpty() -> MovieCenterLoading()
        error.isNotBlank() && items.isEmpty() -> MovieErrorBlock(error, onRetry)
        items.isEmpty() -> MovieEmptyBlock(Icons.Rounded.Search, "暂无推荐内容", "稍后再来看看，或点右上角搜索片名")
        else -> {
            val hero = items.take(6)
            val gridItems = items.drop(hero.size).ifEmpty { items }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 26.dp)) {
                item(key = "hero") {
                    Spacer(Modifier.height(6.dp))
                    MovieHeroCarousel(hero, onPick = onPickItem)
                }
                if (history.isNotEmpty()) {
                    item(key = "history_title") {
                        Spacer(Modifier.height(20.dp))
                        MovieSectionTitle(
                            text = "观看历史",
                            trailing = {
                                Text(
                                    "全部 ›",
                                    color = MovieColors.InkSoft,
                                    fontSize = 13.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenHistory).padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            },
                        )
                    }
                    item(key = "history_row") {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(history, key = { "hist_${it.name}" }) { entry ->
                                MovieHistoryCard(
                                    entry = entry,
                                    modifier = Modifier.width(118.dp).height(166.dp),
                                    onClick = { onPickHistory(entry) },
                                )
                            }
                        }
                    }
                }
                item(key = "rec_title") {
                    Spacer(Modifier.height(20.dp))
                    MovieSectionTitle(text = "推荐")
                    Spacer(Modifier.height(10.dp))
                }
                itemsIndexed(gridItems.chunked(3), key = { i, _ -> "rec_row_$i" }) { _, row ->
                    Box(Modifier.padding(bottom = 8.dp)) {
                        MoviePosterRow(
                            row = row,
                            meta = { it.shortMeta.ifBlank { it.subtitle } },
                            onClick = onPickItem,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTab(
    shown: List<DoubanKit.Item>,
    loading: Boolean,
    error: String,
    onRetry: () -> Unit,
    onPick: (DoubanKit.Item) -> Unit,
) {
    when {
        loading && shown.isEmpty() -> MovieCenterLoading()
        error.isNotBlank() && shown.isEmpty() -> MovieErrorBlock(error, onRetry)
        shown.isEmpty() -> MovieEmptyBlock(Icons.Rounded.FilterList, DoubanKit.EMPTY, DoubanKit.EMPTY_HINT)
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
        ) {
            itemsIndexed(shown.chunked(3), key = { i, _ -> "filter_row_$i" }) { _, row ->
                Box(Modifier.padding(bottom = 10.dp)) {
                    MoviePosterRow(
                        row = row,
                        meta = { it.shortMeta.ifBlank { it.subtitle } },
                        onClick = onPick,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimeTab(
    items: List<DoubanKit.Item>,
    loading: Boolean,
    error: String,
    onRetry: () -> Unit,
    onPick: (DoubanKit.Item) -> Unit,
) {
    when {
        loading && items.isEmpty() -> MovieCenterLoading()
        error.isNotBlank() && items.isEmpty() -> MovieErrorBlock(error, onRetry)
        items.isEmpty() -> MovieEmptyBlock(Icons.Rounded.LiveTv, "暂无番剧", "稍后再来看看")
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 26.dp),
        ) {
            item(key = "anime_head") {
                Text(
                    "共 ${items.size} 部番剧",
                    color = MovieColors.Ink,
                    fontSize = 15.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 10.dp),
                )
            }
            itemsIndexed(items.chunked(3), key = { i, _ -> "anime_row_$i" }) { _, row ->
                Box(Modifier.padding(bottom = 10.dp)) {
                    MoviePosterRow(
                        row = row,
                        meta = { it.episodes.takeIf { e -> e.isNotBlank() } },
                        showRating = false,
                        onClick = onPick,
                    )
                }
            }
        }
    }
}

@Composable
private fun RankTab(
    items: List<DoubanKit.Item>,
    loading: Boolean,
    error: String,
    onRetry: () -> Unit,
    onPick: (DoubanKit.Item) -> Unit,
) {
    when {
        loading && items.isEmpty() -> MovieCenterLoading()
        error.isNotBlank() && items.isEmpty() -> MovieErrorBlock(error, onRetry)
        items.isEmpty() -> MovieEmptyBlock(Icons.Rounded.BarChart, "暂无榜单", "稍后再来看看")
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 26.dp),
        ) {
            itemsIndexed(items.chunked(3), key = { i, _ -> "rank_row_$i" }) { _, row ->
                Box(Modifier.padding(bottom = 10.dp)) {
                    MoviePosterRow(
                        row = row,
                        meta = { it.crewMeta.ifBlank { it.shortMeta } },
                        onClick = onPick,
                    )
                }
            }
        }
    }
}
