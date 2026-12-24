package com.dafeiyu.toolsapp.feature.recommend.movie

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.VideoSize
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.douban.DoubanKit
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext



private data class SearchState(
    val searching: Boolean = false,
    val finished: Boolean = false,
    val movies: List<FreeMovieKit.Movie> = emptyList(),
    val scanned: Int = 0,
    val totalSources: Int = FreeMovieKit.searchSources.size,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreeMovieScreen() {
    val scope = rememberCoroutineScope()
    var keyword by remember { mutableStateOf("") }
    var state by remember { mutableStateOf(SearchState()) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var playerMovie by remember { mutableStateOf<FreeMovieKit.Movie?>(null) }

    val showingSearch = state.searching || state.finished

    fun startSearch(raw: String) {
        val kw = raw.trim()
        if (kw.isEmpty()) return
        keyword = kw
        searchJob?.cancel()
        state = SearchState(searching = true)
        searchJob = scope.launch {
            FreeMovieKit.searchStreaming(kw) { _, movies ->
                state = state.copy(
                    movies = FreeMovieKit.merge(state.movies, movies).take(60),
                    scanned = state.scanned + 1,
                )
            }
            state = state.copy(searching = false, finished = true)
        }
    }

    fun resetToRecommended() {
        searchJob?.cancel()
        searchJob = null
        keyword = ""
        state = SearchState()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("影视") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            SearchHeader(
                keyword = keyword,
                onKeywordChange = { keyword = it },
                onSearch = { startSearch(keyword) },
                onHot = { startSearch(it) },
                onClear = { resetToRecommended() },
                showClear = showingSearch,
            )
            if (!showingSearch) {
                DoubanFeed(onPickTitle = { startSearch(it) })
            } else {
                SearchResults(state = state, onPick = { playerMovie = it })
            }
        }
    }

    playerMovie?.let { movie ->
        FreeMoviePlayerDialog(movie) { playerMovie = null }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchHeader(
    keyword: String,
    onKeywordChange: (String) -> Unit,
    onSearch: () -> Unit,
    onHot: (String) -> Unit,
    onClear: () -> Unit,
    showClear: Boolean,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = keyword,
            onValueChange = onKeywordChange,
            placeholder = { Text("搜索电影、剧集、动漫…") },
            singleLine = true,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            trailingIcon = {
                if (showClear) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Rounded.Close, contentDescription = "清空搜索")
                    }
                }
            },
        )
        Button(onClick = onSearch) { Text("搜索") }
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FreeMovieKit.HOT.forEach { hot ->
            SuggestionChip(onClick = { onHot(hot) }, label = { Text(hot) })
        }
    }
}

@Composable
private fun SearchResults(state: SearchState, onPick: (FreeMovieKit.Movie) -> Unit) {
    if (state.searching) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                "正在搜索…已扫描 ${state.scanned}/${state.totalSources} 个源，找到 ${state.movies.size} 部",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else if (state.finished) {
        Text(
            if (state.movies.isEmpty()) FreeMovieKit.EMPTY
            else "共 ${state.movies.size} 部 · 点击即播，支持多线路切换",
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(state.movies, key = { it.name }) { movie ->
            MovieRow(movie, onClick = { onPick(movie) })
        }
    }
}

@Composable
private fun MovieRow(movie: FreeMovieKit.Movie, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (movie.pic.isNotBlank()) {
                RemoteThumb(movie.pic, Modifier.size(70.dp, 98.dp))
            } else {
                Box(
                    Modifier.size(70.dp, 98.dp).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("影", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(movie.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val meta = listOf(movie.year, movie.area, movie.typeName).filter { it.isNotBlank() }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (movie.remarks.isNotBlank()) {
                    Text(movie.remarks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                }
                Text(
                    "线路 " + movie.variants.joinToString(" / ") { it.sourceName } + " · 共 ${movie.episodeCount} 集",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 首页式推荐流：豆瓣榜单（原「豆瓣发现」页签），点片名直接找免费资源。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DoubanFeed(onPickTitle: (String) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var sort by remember { mutableIntStateOf(0) }
    var type by remember { mutableStateOf(DoubanKit.TYPES[0]) }
    var region by remember { mutableStateOf(DoubanKit.REGIONS[0]) }
    var items by remember { mutableStateOf<List<DoubanKit.Item>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(tab, reload) {
        loading = true
        error = ""
        val result = withContext(Dispatchers.IO) { NewsNet.get(DoubanKit.listUrl(tab)) }
        loading = false
        result.onSuccess { items = DoubanKit.parse(it) }
            .onFailure { error = DoubanKit.CONNECT_FAIL }
    }

    val shown = DoubanKit.sort(DoubanKit.filter(items, type, region), sort)
    Column(Modifier.fillMaxSize()) {
        Text(
            "豆瓣推荐 · 点片名直接搜片源",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DoubanKit.TABS.forEachIndexed { i, label -> FilterChip(selected = i == tab, onClick = { tab = i }, label = { Text(label) }) }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DoubanKit.SORTS.forEachIndexed { i, label -> FilterChip(selected = i == sort, onClick = { sort = i }, label = { Text(label) }) }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DoubanKit.TYPES.forEach { label -> FilterChip(selected = label == type, onClick = { type = label }, label = { Text(label) }) }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DoubanKit.REGIONS.forEach { label -> FilterChip(selected = label == region, onClick = { region = label }, label = { Text(label) }) }
        }
        when {
            loading -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            error.isNotBlank() -> Column(Modifier.padding(16.dp)) {
                Text(error, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = { reload++ }) { Text("重试") }
            }
            shown.isEmpty() -> Column(Modifier.padding(16.dp)) {
                Text(DoubanKit.EMPTY, style = MaterialTheme.typography.titleSmall)
                Text(DoubanKit.EMPTY_HINT, style = MaterialTheme.typography.bodySmall)
            }
            else -> LazyColumn(Modifier.fillMaxWidth()) {
                items(shown) { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPickTitle(item.title) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RemoteThumb(item.cover, Modifier.size(72.dp, 100.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (item.rating.isNotBlank()) {
                                    Text("评分 " + item.rating, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text("搜片源 →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================================================================== 播放器

private val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f, 3f)

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun fmtTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val s = ms / 1000
    return "%02d:%02d".format(s / 60, s % 60)
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun FreeMoviePlayerDialog(movie: FreeMovieKit.Movie, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val activity = remember { context.findActivity() }

    var variantIndex by remember { mutableIntStateOf(0) }
    var episodeIndex by remember { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var autoSwitches by remember { mutableIntStateOf(0) }

    val variant = movie.variants.getOrNull(variantIndex)
    val episodes = variant?.episodes.orEmpty()
    val episode = episodes.getOrNull(episodeIndex)

    var playing by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var episodesPanel by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var fullscreen by remember { mutableStateOf(false) }
    // 视频本身是否为竖屏（短剧/竖屏短片），全屏时按视频方向决定是否转横屏
    var portraitVideo by remember { mutableStateOf(false) }
    var gestureHint by remember { mutableStateOf("") }
    var seekHintLeft by remember { mutableStateOf("") }
    var seekHintRight by remember { mutableStateOf("") }
    // 真实播放事件驱动的提示（例如线路异常自动切换），无事件时不占位
    var notice by remember { mutableStateOf("") }
    // 网络片源广告风险提醒：每次进入播放器默认展示，可手动关闭
    var showAdWarning by remember { mutableStateOf(true) }

    val currentOnError by rememberUpdatedState {
        if (autoSwitches < movie.variants.size - 1) {
            val from = movie.variants.getOrNull(variantIndex)?.sourceName.orEmpty().ifBlank { "当前线路" }
            autoSwitches++
            variantIndex = (variantIndex + 1) % movie.variants.size
            val to = movie.variants.getOrNull(variantIndex)?.sourceName.orEmpty().ifBlank { "下一条线路" }
            episodeIndex = 0
            failed = false
            notice = "「$from」播放异常，已自动切换到「$to」"
            retry++
        } else {
            failed = true
        }
    }
    val currentOnEnded by rememberUpdatedState {
        if (episodeIndex + 1 < episodes.size) {
            episodeIndex += 1
            retry++
        }
    }
    val currentOnPlaying by rememberUpdatedState {
        autoSwitches = 0
        failed = false
    }

    val url = episode?.url
    val player = remember(url, retry) {
        if (url == null) null else {
            val dataSource = DefaultHttpDataSource.Factory()
                .setUserAgent(FreeMovieKit.USER_AGENT)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(15_000)
                .setAllowCrossProtocolRedirects(true)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
                // 播放前多垫一段缓冲（起步 20s、上限 60s，拖动后留 4s），减少频繁卡顿
                .setLoadControl(
                    DefaultLoadControl.Builder()
                        .setBufferDurationsMs(20_000, 60_000, 2_500, 4_000)
                        .build(),
                )
                .build()
                .apply {
                    setMediaItem(MediaItem.fromUri(url))
                    prepare()
                    playWhenReady = true
                }
        }
    }

    DisposableEffect(player) {
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    currentOnError()
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                    if (isPlaying) currentOnPlaying()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    buffering = playbackState == Player.STATE_BUFFERING
                    durationMs = player.duration.coerceAtLeast(0L)
                    if (playbackState == Player.STATE_ENDED) currentOnEnded()
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    val w = videoSize.width
                    val h = videoSize.height
                    if (w > 0 && h > 0) portraitVideo = h > w
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                player.release()
            }
        }
    }

    LaunchedEffect(player) {
        while (player != null) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0) durationMs = player.duration
            delay(500)
        }
    }

    LaunchedEffect(controlsVisible, playing, episodesPanel) {
        if (controlsVisible && playing && !episodesPanel) {
            delay(4000)
            controlsVisible = false
        }
    }
    LaunchedEffect(gestureHint) {
        if (gestureHint.isNotBlank()) { delay(800); gestureHint = "" }
    }
    LaunchedEffect(seekHintLeft, seekHintRight) {
        if (seekHintLeft.isNotBlank() || seekHintRight.isNotBlank()) {
            delay(700)
            seekHintLeft = ""
            seekHintRight = ""
        }
    }
    LaunchedEffect(notice) {
        if (notice.isNotBlank()) {
            delay(6_000)
            notice = ""
        }
    }

    // 对话框窗口：全屏时隐藏状态栏/导航栏，退出全屏恢复
    val dialogView = LocalView.current
    var dialogWindow by remember { mutableStateOf<android.view.Window?>(null) }
    LaunchedEffect(Unit) {
        dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
    }
    LaunchedEffect(dialogWindow, fullscreen) {
        val w = dialogWindow ?: return@LaunchedEffect
        WindowCompat.setDecorFitsSystemWindows(w, false)
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        val controller = WindowCompat.getInsetsController(w, w.decorView)
        if (fullscreen) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            dialogWindow?.let { w ->
                WindowCompat.getInsetsController(w, w.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    fun seekBy(deltaMs: Long) {
        player?.let {
            val target = (it.currentPosition + deltaMs).coerceIn(0L, it.duration.coerceAtLeast(0L))
            it.seekTo(target)
            positionMs = target
        }
    }

    fun switchEpisode(i: Int) {
        if (i in episodes.indices) {
            episodeIndex = i
            failed = false
            autoSwitches = 0
            retry++
        }
    }

    fun cycleSpeed() {
        val next = SPEEDS[(SPEEDS.indexOf(speed) + 1) % SPEEDS.size]
        speed = next
        player?.playbackParameters = PlaybackParameters(next)
    }

    fun toggleFullscreen() {
        fullscreen = !fullscreen
        // 横屏视频全屏时转横屏；竖屏视频则保持竖屏铺满，不强行旋转
        activity?.requestedOrientation = when {
            !fullscreen -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            portraitVideo -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }
    // 视频尺寸解析出来后若方向与当前全屏方向不一致（如点全屏时还没解析到画面），自动修正
    LaunchedEffect(fullscreen, portraitVideo) {
        if (fullscreen) {
            activity?.requestedOrientation = if (portraitVideo)
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    // 返回键由 Dialog 统一回调到这里：关闭选集 → 退出全屏 → 关闭播放器
    fun handleBack() {
        when {
            episodesPanel -> episodesPanel = false
            // 全屏观影时先退出全屏，再按一次才关闭播放器（和主流影视 App 一致）
            fullscreen -> toggleFullscreen()
            else -> {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = { handleBack() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            Modifier.fillMaxSize(),
            color = if (fullscreen) Color.Black else MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.fillMaxSize()) {
                if (!fullscreen) {
                    PlayerTopBar(
                        title = movie.name,
                        dark = false,
                        onBack = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            onDismiss()
                        },
                    )
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (fullscreen) Modifier.weight(1f)
                            else Modifier.aspectRatio(if (portraitVideo) 3f / 4f else 16f / 9f),
                        )
                        .background(Color.Black),
                ) {
                    if (player != null) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                                    keepScreenOn = true
                                    setBackgroundColor(android.graphics.Color.BLACK)
                                    // 全屏按屏幕铺满，比例不对的地方留黑边（影视平台的常规做法）
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    this.player = player
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            update = { it.player = player },
                        )
                    }

                    // 手势层：单击显隐控制；双击左右快退/快进；左右拖进度、上下调亮度/音量
                    Box(
                        Modifier.fillMaxSize().pointerInput(player) {
                            detectTapGestures(
                                onTap = { controlsVisible = !controlsVisible },
                                onDoubleTap = { offset ->
                                    if (offset.x < size.width / 2f) {
                                        seekBy(-10_000)
                                        seekHintLeft = "−10s"
                                    } else {
                                        seekBy(10_000)
                                        seekHintRight = "+10s"
                                    }
                                },
                            )
                        }.pointerInput(player) {
                            var axis = 0
                            var accX = 0f
                            var accY = 0f
                            var startPos = 0L
                            var startBrightness = 0f
                            var startVolume = 0
                            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            val maxVolume = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 1
                            detectDragGestures(
                                onDragStart = {
                                    axis = 0
                                    accX = 0f
                                    accY = 0f
                                    startPos = player?.currentPosition ?: 0L
                                    startBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
                                    startVolume = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                },
                                onDrag = { change, drag ->
                                    change.consume()
                                    if (axis == 0) {
                                        axis = if (kotlin.math.abs(drag.x) >= kotlin.math.abs(drag.y)) 1 else 2
                                    }
                                    accX += drag.x
                                    accY += drag.y
                                    if (axis == 1) {
                                        player?.let { p ->
                                            val dur = p.duration
                                            if (dur > 0) {
                                                val delta = (accX / size.width * dur).toLong()
                                                val target = (startPos + delta).coerceIn(0L, dur)
                                                p.seekTo(target)
                                                positionMs = target
                                                gestureHint = "${fmtTime(target)} / ${fmtTime(dur)}"
                                            }
                                        }
                                    } else {
                                        val fraction = -accY / size.height
                                        if (change.position.x < size.width / 2f) {
                                            val cur = if (startBrightness >= 0f) startBrightness else 0.5f
                                            val v = (cur + fraction).coerceIn(0.05f, 1f)
                                            activity?.window?.let { w ->
                                                val lp = w.attributes
                                                lp.screenBrightness = v
                                                w.attributes = lp
                                            }
                                            gestureHint = "亮度 ${(v * 100).toInt()}%"
                                        } else {
                                            val v = (startVolume + fraction * maxVolume).toInt()
                                                .coerceIn(0, maxVolume)
                                            audio?.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
                                            gestureHint = "音量 ${(v * 100 / maxVolume)}%"
                                        }
                                    }
                                },
                            )
                        },
                    )

                    if (gestureHint.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            Text(
                                gestureHint, color = Color.White, fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                    if (seekHintLeft.isNotBlank()) {
                        Text(
                            seekHintLeft, color = Color.White, fontSize = 15.sp,
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 60.dp),
                        )
                    }
                    if (seekHintRight.isNotBlank()) {
                        Text(
                            seekHintRight, color = Color.White, fontSize = 15.sp,
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 60.dp),
                        )
                    }

                    if (buffering && !failed && player != null) {
                        Column(
                            Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(46.dp).clip(CircleShape)
                                    .background(Color(0x33FFFFFF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    Modifier.size(26.dp),
                                    color = Color(0xFF7C9BD6), strokeWidth = 2.5.dp,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "正在缓冲…",
                                color = Color.White,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }

                    if (url == null) {
                        Text(
                            "该线路暂无可用剧集", color = Color.White,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    if (fullscreen) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = controlsVisible,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.TopCenter),
                        ) {
                            PlayerTopBar(
                                title = movie.name + (episode?.name?.let { " · $it" } ?: ""),
                                dark = true,
                                onBack = {
                                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                    onDismiss()
                                },
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = controlsVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        VideoControlBar(
                            playing = playing,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            speed = speed,
                            fullscreen = fullscreen,
                            onTogglePlay = { player?.let { if (it.isPlaying) it.pause() else it.play() } },
                            onSpeed = { cycleSpeed() },
                            onSeekFraction = { fraction ->
                                player?.let { p ->
                                    val dur = p.duration
                                    if (dur > 0) {
                                        val target = (dur * fraction).toLong()
                                        p.seekTo(target)
                                        positionMs = target
                                    }
                                }
                            },
                            onFullscreen = { toggleFullscreen() },
                        )
                    }

                    if (fullscreen && episodesPanel) {
                        Surface(
                            color = Color(0xE614181C),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("选集", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "线路${variantIndex + 1} · ${variant?.sourceName.orEmpty()}",
                                        color = Color(0xFF9AA5AD), fontSize = 12.sp,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { episodesPanel = false }) {
                                        Icon(
                                            Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "收起",
                                            tint = Color.White,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(6),
                                    modifier = Modifier.fillMaxWidth().height(150.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    itemsIndexed(episodes) { i, ep ->
                                        EpisodeChip(
                                            label = ep.name,
                                            selected = i == episodeIndex,
                                            onClick = {
                                                switchEpisode(i)
                                                episodesPanel = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (failed) {
                        Column(
                            Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("播放失败，试试切换线路", color = Color.White, fontSize = 14.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(onClick = { failed = false; retry++ }) { Text("重试") }
                                Button(onClick = {
                                    failed = false
                                    autoSwitches = 0
                                    if (movie.variants.size > 1) {
                                        variantIndex = (variantIndex + 1) % movie.variants.size
                                    }
                                    episodeIndex = 0
                                    retry++
                                }) { Text("换线路") }
                            }
                        }
                    }

                    if (fullscreen && notice.isNotBlank()) {
                        PlayerNoticeBar(
                            text = notice,
                            onClose = { notice = "" },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 56.dp, start = 16.dp, end = 16.dp),
                        )
                    }
                }

                if (!fullscreen) {
                    // 网络片源广告风险提醒（完整文案 + 标题 + 关闭按钮，不再截断）
                    if (showAdWarning) {
                        AdWarningCard(
                            onClose = { showAdWarning = false },
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
                        )
                    }
                    // 仅真实播放事件（如线路异常自动切换）出现
                    if (notice.isNotBlank()) {
                        PlayerNoticeBar(
                            text = notice,
                            onClose = { notice = "" },
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp),
                        )
                    }

                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                    ) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "线路选择",
                            color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        )
                        Text(
                            "部分线路可能无法使用，超过10秒无法播放就更换线路或源",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(movie.variants.size) { i ->
                                val v = movie.variants[i]
                                SourceChip(
                                    label = v.sourceName,
                                    count = v.episodes.size,
                                    selected = i == variantIndex,
                                    onClick = {
                                        variantIndex = i
                                        episodeIndex = 0
                                        failed = false
                                        autoSwitches = 0
                                        retry++
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "剧集列表",
                                color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "共 ${episodes.size} 集",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Rounded.List, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 18.dp),
                        ) {
                            itemsIndexed(episodes) { i, ep ->
                                EpisodeChip(
                                    label = ep.name,
                                    selected = i == episodeIndex,
                                    onClick = { switchEpisode(i) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 网络片源广告风险提醒卡。
 * 影视片源来自第三方采集站，视频本身可能被上传者或剪辑方插入广告，
 * 因此在播放器内明确提醒用户；文案完整展示，支持点击「知道了」收起。
 */
@Composable
private fun AdWarningCard(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Icon(
                Icons.Rounded.Warning, contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(top = 1.dp).size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "广告提醒",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "当前视频来自网络片源，可能包含上传者或剪辑方自行插入的广告，请注意甄别，谨防误导。",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 12.sp, lineHeight = 17.sp,
                )
            }
            TextButton(
                onClick = onClose,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp),
            ) {
                Text(
                    "知道了",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** 播放事件提示条：中性底色 + 小图标，可手动关闭，6 秒后自动消失。 */
@Composable
private fun PlayerNoticeBar(text: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Warning, contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.Close, contentDescription = "关闭提示",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * 顶部栏：只有返回和标题。
 * 全屏与倍速都收在画面内的控制条里（右下角是全屏，左边一点是倍速），
 * 页面顶上不再重复放一枚全屏键。
 */
@Composable
private fun PlayerTopBar(
    title: String,
    dark: Boolean,
    onBack: () -> Unit,
) {
    val fg = if (dark) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                if (dark) Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent))
                else Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = fg)
        }
        Text(
            title,
            color = fg,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 2.dp),
        )
    }
}

@Composable
private fun VideoControlBar(
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    speed: Float,
    fullscreen: Boolean,
    onTogglePlay: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSpeed: () -> Unit,
    onFullscreen: () -> Unit,
) {
    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xB3000000), Color(0xE6000000)),
                ),
            )
            .padding(start = 8.dp, end = 6.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "暂停" else "播放",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(fmtTime(positionMs), color = Color.White, fontSize = 11.sp)
        Box(
            Modifier
                .weight(1f)
                .height(28.dp)
                .padding(horizontal = 8.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0) onSeekFraction((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(durationMs) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        if (durationMs > 0) {
                            onSeekFraction((change.position.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // 细轨道 + 已播部分 + 一个白色小竖块当把手
            Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0x66FFFFFF))) {
                Box(
                    Modifier.fillMaxWidth(fraction).height(3.dp)
                        .background(Color.White),
                )
            }
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(14.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(14.dp)
                        .background(Color.White, RoundedCornerShape(2.dp)),
                )
            }
        }
        Text(fmtTime(durationMs), color = Color.White, fontSize = 11.sp)
        // 倍速紧挨着全屏左边，和主流影视平台一致
        Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.clickable(onClick = onSpeed),
        ) {
            Text(
                if (speed % 1f == 0f) "${speed.toInt()}.0x" else "${speed}x",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onFullscreen, modifier = Modifier.size(38.dp)) {
            Icon(
                if (fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                contentDescription = "全屏",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** 线路胶囊：浅蓝底 + 虚线小圈里的集数。 */
@Composable
private fun SourceChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 96.dp),
        )
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(count.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}

/** 集数按钮：选中是蓝色实底白字，未选中浅灰底。 */
@Composable
private fun EpisodeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
