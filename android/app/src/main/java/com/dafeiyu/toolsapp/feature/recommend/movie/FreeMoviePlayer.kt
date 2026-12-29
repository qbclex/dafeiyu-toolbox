package com.dafeiyu.toolsapp.feature.recommend.movie

import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.WindowManager
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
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
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlin.math.abs

private val PLAYER_SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f, 3f)

private data class SaveSnapshot(
    val variantIndex: Int,
    val episodeIndex: Int,
    val positionMs: Long,
    val durationMs: Long,
)

/**
 * 全屏播放页（仿暮光工具箱 4.1.2 深色布局）：
 * 顶栏返回 + 片名；上方画面 + 下方可滚动的线路选择与剧集列表；
 * 画面内手势：单击显隐控制、双击左右快退/快进、左右拖进度、上下调亮度/音量；
 * 全屏时隐藏系统栏，横屏视频转横屏、竖屏视频保持竖屏铺满。
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun FreeMoviePlayer(
    movie: FreeMovieKit.Movie,
    initialVariant: Int,
    initialEpisode: Int,
    initialPositionMs: Long,
    onDismiss: () -> Unit,
    onSave: (WatchEntry) -> Unit,
    /** 直播模式：复用影视播放器的整套界面与手势；每个「线路」= 一条直播流，进入即横屏全屏，无进度/倍速/剧集列表。 */
    live: Boolean = false,
) {
    val context = LocalContext.current
    val activity = remember { context.findMovieActivity() }

    var variantIndex by remember {
        mutableIntStateOf(initialVariant.coerceIn(0, (movie.variants.size - 1).coerceAtLeast(0)))
    }
    var episodeIndex by remember {
        val count = movie.variants.getOrNull(variantIndex)?.episodes?.size ?: 1
        mutableIntStateOf(initialEpisode.coerceIn(0, (count - 1).coerceAtLeast(0)))
    }
    var pendingSeek by remember { mutableLongStateOf(initialPositionMs.coerceAtLeast(0L)) }
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var autoSwitches by remember { mutableIntStateOf(0) }
    // 直播线路常见「无扩展名/走接口的 m3u8」：首次按默认解析失败后，强制按 HLS 再试一次同一条线路
    var forceHls by remember { mutableStateOf(false) }

    val variant = movie.variants.getOrNull(variantIndex)
    val episodes = variant?.episodes.orEmpty()
    val episode = episodes.getOrNull(episodeIndex)

    var playing by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1f) }
    // 直播默认直接横屏全屏
    var fullscreen by remember { mutableStateOf(live) }
    // 视频本身是否为竖屏（短剧/竖屏短片），全屏时按视频方向决定是否转横屏
    var portraitVideo by remember { mutableStateOf(false) }
    var gestureHint by remember { mutableStateOf("") }
    var seekHintLeft by remember { mutableStateOf("") }
    var seekHintRight by remember { mutableStateOf("") }
    // 真实播放事件驱动的提示（例如线路异常自动切换），无事件时不占位
    var notice by remember { mutableStateOf("") }
    // 网络片源广告风险提醒：每次进入播放器默认展示，可手动关闭（直播不展示）
    var showAdWarning by remember { mutableStateOf(!live) }

    val currentOnError by rememberUpdatedState {
        if (autoSwitches < movie.variants.size - 1) {
            val from = movie.variants.getOrNull(variantIndex)?.sourceName.orEmpty().ifBlank { "当前线路" }
            autoSwitches++
            forceHls = false
            variantIndex = (variantIndex + 1) % movie.variants.size
            val to = movie.variants.getOrNull(variantIndex)?.sourceName.orEmpty().ifBlank { "下一条线路" }
            episodeIndex = 0
            pendingSeek = 0L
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
            pendingSeek = 0L
            retry++
        }
    }
    val currentOnPlaying by rememberUpdatedState {
        autoSwitches = 0
        failed = false
    }

    val url = episode?.url
    // 直播：跟踪当前线路实际收到的字节数，用于判断「慢但在走」还是「静默卡死」
    val tracker = remember(url, retry, forceHls) { LiveLoadTracker() }
    var rendered by remember(url, retry, forceHls) { mutableStateOf(false) }
    val player = remember(url, retry, forceHls) {
        if (url == null) null else {
            val dataSource: DataSource.Factory = if (live) {
                // 直播：自动轮询多个客户端 UA（部分源只认播放器 UA，浏览器 UA 会 403）
                LiveDataSourceFactory(tracker)
            } else {
                DefaultHttpDataSource.Factory()
                    .setUserAgent(FreeMovieKit.USER_AGENT)
                    .setConnectTimeoutMs(15_000)
                    .setReadTimeoutMs(15_000)
                    .setAllowCrossProtocolRedirects(true)
            }
            val httpFactory = dataSource
            val mediaSourceFactory = if (live) {
                // 直播线路失效直接切下一条，不做多次重试，换线更快
                DefaultMediaSourceFactory(dataSource)
                    .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(0))
            } else {
                DefaultMediaSourceFactory(dataSource)
            }
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                // 点播播放前多垫一段缓冲（起步 20s、上限 60s，拖动后留 4s），减少频繁卡顿；直播低延迟优先
                .setLoadControl(
                    DefaultLoadControl.Builder()
                        .setBufferDurationsMs(
                            if (live) 2_000 else 20_000,
                            if (live) 15_000 else 60_000,
                            if (live) 1_000 else 2_500,
                            if (live) 2_000 else 4_000,
                        )
                        .build(),
                )
                .build()
                .apply {
                    setMediaItem(
                        MediaItem.Builder()
                            .setUri(url)
                            .apply { if (live && forceHls) setMimeType(MimeTypes.APPLICATION_M3U8) }
                            .build(),
                    )
                    val start = pendingSeek
                    if (start > 0L) seekTo(start)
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
                    // 直播源常把 m3u8 藏在无扩展名/接口地址里，默认按点播解析会报格式不可识别；
                    // 此时先强制按 HLS 重试同一条线路，仍失败再自动换线
                    if (live && !forceHls && error.isParsingFailure()) {
                        forceHls = true
                        failed = false
                        buffering = true
                        retry++
                    } else {
                        if (live) forceHls = false
                        currentOnError()
                    }
                }

                override fun onRenderedFirstFrame() {
                    rendered = true
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                    if (isPlaying) currentOnPlaying()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    buffering = playbackState == Player.STATE_BUFFERING
                    if (player.duration > 0) durationMs = player.duration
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

    // 直播首帧超时保护：失效线路要么 4~8 秒内直接抛错换线，要么建连后长期不出画面。
    // 9 秒仍无首帧：若最近 3 秒内仍在持续收到数据（线路很慢但可用）最多宽限到 30 秒，否则自动换下一条。
    LaunchedEffect(player) {
        if (!live || player == null) return@LaunchedEffect
        tracker.reset()
        var waited = 0L
        var limit = 9_000L
        while (!rendered && !failed) {
            delay(500)
            waited += 500
            if (waited >= limit) {
                val active = tracker.bytes > 16_000 &&
                    android.os.SystemClock.elapsedRealtime() - tracker.lastAt < 3_000
                if (active && waited < 30_000) {
                    limit = waited + 6_000
                } else {
                    break
                }
            }
        }
        if (!rendered && !failed) {
            currentOnError()
        }
    }

    LaunchedEffect(player) {
        pendingSeek = 0L
        while (player != null) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0) durationMs = player.duration
            delay(500)
        }
    }

    // 播放进度定时写入观看历史（3 秒一次，退出/销毁时再补一次）
    val saveSnapshot by rememberUpdatedState(SaveSnapshot(variantIndex, episodeIndex, positionMs, durationMs))
    val latestOnSave by rememberUpdatedState(onSave)
    fun snapshotEntry(): WatchEntry? {
        if (live) return null
        val s = saveSnapshot
        val v = movie.variants.getOrNull(s.variantIndex) ?: return null
        val ep = v.episodes.getOrNull(s.episodeIndex) ?: return null
        if (s.positionMs <= 0L) return null
        return WatchEntry(movie.name, movie.pic, v.sourceName, ep.name, s.positionMs, s.durationMs)
    }
    LaunchedEffect(player) {
        while (player != null) {
            delay(3_000)
            snapshotEntry()?.let { latestOnSave(it) }
        }
    }
    DisposableEffect(Unit) {
        onDispose { snapshotEntry()?.let { latestOnSave(it) } }
    }

    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(4000)
            controlsVisible = false
        }
    }
    LaunchedEffect(gestureHint) {
        if (gestureHint.isNotBlank()) {
            delay(800)
            gestureHint = ""
        }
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

    fun seekTo(target: Long) {
        val p = player ?: return
        val dur = p.duration.coerceAtLeast(0L)
        val t = if (dur > 0) target.coerceIn(0L, dur) else target.coerceAtLeast(0L)
        p.seekTo(t)
        positionMs = t
    }

    fun seekBy(deltaMs: Long) {
        val p = player ?: return
        seekTo(p.currentPosition + deltaMs)
    }

    fun switchEpisode(i: Int) {
        if (i in episodes.indices && i != episodeIndex) {
            episodeIndex = i
            pendingSeek = 0L
            failed = false
            autoSwitches = 0
            retry++
        }
    }

    fun cycleSpeed() {
        val next = PLAYER_SPEEDS[(PLAYER_SPEEDS.indexOf(speed) + 1) % PLAYER_SPEEDS.size]
        speed = next
        player?.playbackParameters = PlaybackParameters(next)
    }

    /** 直播换线：切到下一条线路重新加载 */
    fun switchLineTo(index: Int) {
        if (index == variantIndex) return
        variantIndex = index.coerceIn(0, (movie.variants.size - 1).coerceAtLeast(0))
        episodeIndex = 0
        pendingSeek = 0L
        failed = false
        autoSwitches = 0
        retry++
    }

    fun toggleFullscreen() {
        fullscreen = !fullscreen
        // 横屏视频全屏时转横屏；竖屏视频则保持竖屏铺满，不强行旋转；直播固定横屏
        activity?.requestedOrientation = when {
            !fullscreen -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            live || !portraitVideo -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }
    // 视频尺寸解析出来后若方向与当前全屏方向不一致（如点全屏时还没解析到画面），自动修正
    LaunchedEffect(fullscreen, portraitVideo) {
        if (fullscreen) {
            activity?.requestedOrientation = if (!live && portraitVideo) {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
    }

    // 返回键由 Dialog 统一回调到这里：退出全屏 → 关闭播放器
    fun handleBack() {
        if (fullscreen) {
            toggleFullscreen()
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { handleBack() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize().background(if (fullscreen) Color.Black else PlayerColors.Bg)) {
            Column(Modifier.fillMaxSize()) {
                if (!fullscreen) {
                    MovieTopBar(
                        title = movie.name,
                        onBack = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            onDismiss()
                        },
                        actions = {
                            if (episode != null) {
                                Text(
                                    episode.name,
                                    color = PlayerColors.InkSoft,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(end = 14.dp),
                                )
                            }
                        },
                    )
                }

                Box(
                    Modifier.fillMaxWidth()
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
                                    if (!live) {
                                        if (offset.x < size.width / 2f) {
                                            seekBy(-10_000)
                                            seekHintLeft = "−10s"
                                        } else {
                                            seekBy(10_000)
                                            seekHintRight = "+10s"
                                        }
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
                                        axis = if (abs(drag.x) >= abs(drag.y)) 1 else 2
                                    }
                                    accX += drag.x
                                    accY += drag.y
                                    if (axis == 1) {
                                        // 直播无固定时长，左右拖动不做进度跳转
                                        if (!live) player?.let { p ->
                                            val dur = p.duration
                                            if (dur > 0) {
                                                val delta = (accX / size.width * dur).toLong()
                                                val target = (startPos + delta).coerceIn(0L, dur)
                                                p.seekTo(target)
                                                positionMs = target
                                                gestureHint = "${fmtPlayTime(target)} / ${fmtPlayTime(dur)}"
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
                        Box(
                            Modifier.align(Alignment.Center).clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.62f)),
                        ) {
                            Text(
                                gestureHint,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                    if (seekHintLeft.isNotBlank()) {
                        Text(
                            seekHintLeft,
                            color = Color.White,
                            fontSize = 15.sp,
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 60.dp),
                        )
                    }
                    if (seekHintRight.isNotBlank()) {
                        Text(
                            seekHintRight,
                            color = Color.White,
                            fontSize = 15.sp,
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 60.dp),
                        )
                    }

                    if (buffering && !failed && player != null) {
                        Column(
                            Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(46.dp).clip(CircleShape).background(Color(0x33FFFFFF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    Modifier.size(26.dp),
                                    color = PlayerColors.Mint,
                                    strokeWidth = 2.5.dp,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("正在缓冲…", color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }

                    if (url == null) {
                        Text(
                            "该线路暂无可用剧集",
                            color = Color.White,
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
                            FullscreenTopBar(
                                title = if (live) movie.name
                                else movie.name + (episode?.name?.let { " · $it" } ?: ""),
                                onBack = {
                                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                    onDismiss()
                                },
                                action = if (live && movie.variants.size > 1) {
                                    {
                                        Text(
                                            "线路 ${variantIndex + 1}/${movie.variants.size}",
                                            color = Color(0xCCFFFFFF),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x33FFFFFF))
                                                .clickable { switchLineTo((variantIndex + 1) % movie.variants.size) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text("换线", color = Color.White, fontSize = 12.sp)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                    }
                                } else {
                                    null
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
                        PlayerControlBar(
                            playing = playing,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            speed = speed,
                            fullscreen = fullscreen,
                            live = live,
                            onTogglePlay = { player?.let { if (it.isPlaying) it.pause() else it.play() } },
                            onSeekFraction = { fraction ->
                                player?.let { p ->
                                    val dur = p.duration
                                    if (dur > 0) seekTo((dur * fraction).toLong())
                                }
                            },
                            onSpeed = { cycleSpeed() },
                            onFullscreen = { toggleFullscreen() },
                        )
                    }

                    if (failed) {
                        Column(
                            Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("播放失败，试试切换线路", color = Color.White, fontSize = 14.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x33FFFFFF))
                                        .clickable { failed = false; retry++ }.padding(horizontal = 18.dp, vertical = 8.dp),
                                ) {
                                    Text("重试", color = Color.White, fontSize = 14.sp)
                                }
                                Box(
                                    Modifier.clip(RoundedCornerShape(18.dp)).background(PlayerColors.Mint)
                                        .clickable {
                                            failed = false
                                            autoSwitches = 0
                                            if (movie.variants.size > 1) {
                                                variantIndex = (variantIndex + 1) % movie.variants.size
                                            }
                                            episodeIndex = 0
                                            pendingSeek = 0L
                                            retry++
                                        }.padding(horizontal = 18.dp, vertical = 8.dp),
                                ) {
                                    Text("换线路", color = Color(0xFF102116), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (fullscreen && notice.isNotBlank()) {
                        MovieNoticeBar(
                            text = notice,
                            onClose = { notice = "" },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 56.dp, start = 16.dp, end = 16.dp),
                        )
                    }
                }

                if (!fullscreen) {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(bottom = 28.dp),
                    ) {
                        if (showAdWarning) {
                            item(key = "ad_warning") {
                                MovieAdWarningCard(
                                    onClose = { showAdWarning = false },
                                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp),
                                )
                            }
                        }
                        if (notice.isNotBlank()) {
                            item(key = "notice") {
                                MovieNoticeBar(
                                    text = notice,
                                    onClose = { notice = "" },
                                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp),
                                )
                            }
                        }
                        item(key = "source_head") {
                            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
                                Text("线路选择", color = PlayerColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "部分线路可能无法使用，超过10秒无法播放就更换线路或源",
                                    color = PlayerColors.InkSoft,
                                    fontSize = 12.sp,
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                        item(key = "source_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(movie.variants) { i, v ->
                                    MovieSourceChip(
                                        label = v.sourceName.ifBlank { "线路${i + 1}" },
                                        count = if (live) 0 else v.episodes.size,
                                        selected = i == variantIndex,
                                    ) {
                                        switchLineTo(i)
                                    }
                                }
                            }
                        }
                        if (!live) {
                            item(key = "episode_head") {
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("剧集列表", color = PlayerColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text("共 ${episodes.size} 集", color = PlayerColors.InkSoft, fontSize = 12.sp)
                                }
                            }
                            if (episodes.isEmpty()) {
                                item(key = "episode_empty") {
                                    Text(
                                        "该线路暂无可用剧集",
                                        color = PlayerColors.InkFaint,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            itemsIndexed(episodes.chunked(4), key = { i, _ -> "episode_row_$i" }) { rowIdx, row ->
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    row.forEachIndexed { j, ep ->
                                        val idx = rowIdx * 4 + j
                                        MovieEpisodeChip(
                                            label = ep.name,
                                            selected = idx == episodeIndex,
                                            modifier = Modifier.weight(1f),
                                        ) { switchEpisode(idx) }
                                    }
                                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 全屏顶部栏：返回 + 片名（半透明黑渐变底）。 */
@Composable
private fun FullscreenTopBar(
    title: String,
    onBack: () -> Unit,
    action: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
            .statusBarsPadding()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = Color.White)
        }
        Text(
            title,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 2.dp),
        )
        if (action != null) action()
    }
}

/** 画面内底部控制条：播放/暂停 + 当前时间 + 薄荷色进度条 + 总时长 + 倍速 + 全屏。 */
@Composable
private fun PlayerControlBar(
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    speed: Float,
    fullscreen: Boolean,
    live: Boolean = false,
    onTogglePlay: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSpeed: () -> Unit,
    onFullscreen: () -> Unit,
) {
    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Row(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000), Color(0xD9000000))))
            .padding(start = 6.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onTogglePlay, modifier = Modifier.size(38.dp)) {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "暂停" else "播放",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        if (live) {
            // 直播没有总时长/进度/倍速，只显示「直播中」标识
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(PlayerColors.Mint))
                Spacer(Modifier.width(5.dp))
                Text("直播中", color = Color.White, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
        } else {
            Text(fmtPlayTime(positionMs), color = Color.White, fontSize = 12.sp)
            Box(
                Modifier.weight(1f).height(30.dp).padding(horizontal = 8.dp)
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            if (durationMs > 0) onSeekFraction((offset.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                    .pointerInput(durationMs) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (durationMs > 0) onSeekFraction((change.position.x / size.width).coerceIn(0f, 1f))
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x4DFFFFFF)))
                Box(
                    Modifier.fillMaxWidth(fraction).height(3.dp).clip(RoundedCornerShape(2.dp)).background(PlayerColors.Mint),
                )
                Box(Modifier.fillMaxWidth(fraction).height(16.dp), contentAlignment = Alignment.CenterEnd) {
                    Box(Modifier.width(4.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(PlayerColors.MintBright))
                }
            }
            Text(fmtPlayTime(durationMs), color = Color.White, fontSize = 12.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                if (speed % 1f == 0f) "${speed.toInt()}.0x" else "${speed}x",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0x33FFFFFF))
                    .clickable(onClick = onSpeed).padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
        IconButton(onClick = onFullscreen, modifier = Modifier.size(36.dp)) {
            Icon(
                if (fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                contentDescription = if (fullscreen) "退出全屏" else "全屏",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** 线路胶囊：选中为深绿底 + 薄荷绿文字并在下方显示短线，未选中为深灰底。 */
@Composable
private fun MovieSourceChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            Modifier.clip(RoundedCornerShape(18.dp))
                .background(if (selected) PlayerColors.Selected else PlayerColors.Card)
                .padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = if (selected) PlayerColors.MintBright else PlayerColors.InkSoft,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 110.dp),
            )
            if (count > 0) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(20.dp).clip(CircleShape)
                        .background(if (selected) PlayerColors.MintDeep else PlayerColors.CardHi),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(count.toString(), color = PlayerColors.Mint, fontSize = 10.sp)
                }
            }
        }
        Box(
            Modifier.padding(top = 5.dp).width(if (selected) 34.dp else 0.dp).height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (selected) PlayerColors.Mint else Color.Transparent),
        )
    }
}

/** 集数按钮：选中为薄荷绿实底深字，未选中为深灰底。 */
@Composable
private fun MovieEpisodeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.height(40.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) PlayerColors.Mint else PlayerColors.Card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF102116) else PlayerColors.InkSoft,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/**
 * 网络片源广告风险提醒卡（深红底）。
 * 影视片源来自第三方采集站，视频本身可能被上传者或剪辑方插入广告，
 * 因此在播放器内明确提醒用户；文案完整展示，支持点击「知道了」收起。
 */
@Composable
private fun MovieAdWarningCard(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PlayerColors.DangerBg)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Icon(
            Icons.Rounded.Warning,
            contentDescription = null,
            tint = PlayerColors.DangerAccent,
            modifier = Modifier.padding(top = 1.dp).size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("广告提醒", color = PlayerColors.DangerInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(2.dp))
            Text(
                "当前视频来自网络片源，可能包含上传者或剪辑方自行插入的广告，请注意甄别，谨防误导。",
                color = PlayerColors.DangerInk,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Text(
            "知道了",
            color = PlayerColors.DangerAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterVertically)
                .clip(RoundedCornerShape(8.dp)).clickable(onClick = onClose)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

/** 播放事件提示条：深色底 + 小图标，可手动关闭，6 秒后自动消失。 */
@Composable
private fun MovieNoticeBar(text: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(PlayerColors.CardHi)
            .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Warning, contentDescription = null, tint = PlayerColors.Mint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = PlayerColors.InkSoft, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.weight(1f))
        IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭提示", tint = PlayerColors.InkSoft, modifier = Modifier.size(16.dp))
        }
    }
}

/** 是否为「解析不了这路流」类错误（格式不支持 / m3u8 未被识别等），用于直播尝试强制 HLS。 */
private fun PlaybackException.isParsingFailure(): Boolean {
    var t: Throwable? = this
    while (t != null) {
        if (t is androidx.media3.common.ParserException) return true
        if (t is androidx.media3.exoplayer.source.UnrecognizedInputFormatException) return true
        t = t.cause
    }
    return errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
        errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
}
