package com.dafeiyu.toolsapp.feature.culture.novel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 有声书 / 短剧播放页：遵循 Material 3，浅色跟随主题，视频区域保持深色沉浸。 */
@Composable
fun NovelMediaScreen(
    hit: NovelKit.Hit,
    chapters: List<NovelKit.Chapter>,
    initialIndex: Int,
    onBack: () -> Unit,
    onProgress: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isVideo = hit.mediaType == 4
    var index by remember(hit.url) { mutableIntStateOf(initialIndex.coerceIn(0, chapters.lastIndex.coerceAtLeast(0))) }
    var mediaUrl by remember(hit.url) { mutableStateOf("") }
    var headers by remember(hit.url) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember(hit.url) { mutableStateOf(true) }
    var error by remember(hit.url) { mutableStateOf("") }
    var retry by remember(hit.url) { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    val chapter = chapters.getOrNull(index)

    LaunchedEffect(index, retry) {
        val ch = chapters.getOrNull(index)
        if (ch == null) {
            error = "没有可播放的章节"
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = ""
        mediaUrl = ""
        val play = withContext(Dispatchers.IO) { NovelKit.resolveMedia(hit, ch, context) }
        if (play.url.isBlank()) {
            error = play.message.ifBlank {
                if (isVideo) "没有解析到短剧播放地址，可换个源试试" else "没有解析到音频地址，可换个源试试"
            }
        } else {
            mediaUrl = play.url
            headers = play.headers
        }
        loading = false
        onProgress(index)
    }

    val player = remember(mediaUrl, headers) {
        if (mediaUrl.isBlank()) null else {
            val playUrl = encodeMediaUrl(mediaUrl)
            val ds = DefaultHttpDataSource.Factory()
                .setDefaultRequestProperties(headers)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(20_000)
                .setAllowCrossProtocolRedirects(true)
            val mime = when {
                playUrl.substringBefore('?').lowercase().endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
                playUrl.substringBefore('?').lowercase().endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
                else -> null
            }
            val item = MediaItem.Builder().setUri(playUrl).apply {
                if (mime != null) setMimeType(mime)
            }.build()
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(ds))
                .build()
                .apply { setMediaItem(item) }
        }
    }

    DisposableEffect(player) {
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                    buffering = player.playbackState == Player.STATE_BUFFERING && !isPlaying
                }
                override fun onPlaybackStateChanged(state: Int) {
                    buffering = state == Player.STATE_BUFFERING && !player.isPlaying
                    if (player.duration > 0) durationMs = player.duration
                    if (state == Player.STATE_READY) {
                        if (player.duration > 0) durationMs = player.duration
                    }
                    if (state == Player.STATE_ENDED) {
                        if (index + 1 < chapters.size) index += 1 else playing = false
                    }
                }
                override fun onPlayerError(e: androidx.media3.common.PlaybackException) {
                    error = "播放失败：${e.errorCodeName}"
                }
            }
            player.addListener(listener)
            player.playWhenReady = true
            player.prepare()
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

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    hit.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${if (isVideo) "短剧" else "听书"} · ${hit.source}" + (chapter?.let { " · ${it.title}" } ?: ""),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Text(
                    if (isVideo) "短剧" else "听书",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Box(
            Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (isVideo) {
                if (player != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black),
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = true
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                setShutterBackgroundColor(android.graphics.Color.BLACK)
                                this.player = player
                            }
                        },
                        update = { it.player = player },
                    )
                } else {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) { MediaPlaceholder(hit, isVideo, loading, error, onRetry = { retry++ }) }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (error.isNotBlank() && player != null) {
                        Text(error, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                    if (loading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("正在解析播放地址…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(210.dp).clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF2E3A59), Color(0xFF141826)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (hit.cover.isNotBlank()) {
                            RemoteThumb(hit.cover, Modifier.fillMaxSize())
                        } else {
                            Text("大肥鱼听书", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        hit.title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        chapter?.title ?: "未选择章节",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        hit.author.ifBlank { "佚名" } + " · " + hit.source,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (loading || error.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        MediaPlaceholder(hit, false, loading, error, onRetry = { retry++ }, compact = true)
                    }
                }
            }
        }

        // 底部播放控制条
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (!isVideo) {
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                    onValueChange = { player?.seekTo(it.toLong()) },
                    valueRange = 0f..(durationMs.coerceAtLeast(1L).toFloat()),
                    enabled = player != null && durationMs > 0,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(positionMs), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatTime(durationMs), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = index > 0,
                    onClick = { index = (index - 1).coerceAtLeast(0) },
                ) { Text(if (isVideo) "上一集" else "上一章") }
                Box(
                    Modifier.size(56.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(enabled = player != null) {
                            player?.let {
                                if (it.isPlaying) it.pause() else {
                                    if (it.playbackState == Player.STATE_ENDED) it.seekTo(0)
                                    it.play()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (buffering) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "暂停" else "播放",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                TextButton(
                    enabled = index + 1 < chapters.size,
                    onClick = { index = (index + 1).coerceAtMost(chapters.lastIndex) },
                ) { Text(if (isVideo) "下一集" else "下一章") }
            }
            if (isVideo && chapters.isNotEmpty()) {
                Text(
                    "第 ${index + 1} / ${chapters.size} 集 · ${chapter?.title.orEmpty()}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MediaPlaceholder(
    hit: NovelKit.Hit,
    isVideo: Boolean,
    loading: Boolean,
    error: String,
    onRetry: () -> Unit,
    compact: Boolean = false,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(if (compact) 20.dp else 30.dp), strokeWidth = 2.dp)
            Spacer(Modifier.height(8.dp))
            Text("正在解析播放地址…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (error.isNotBlank()) {
            Text(error, fontSize = 12.sp, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onRetry) { Text("重试") }
        } else if (isVideo) {
            Text("正在准备播放器…", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

/** 媒体直链可能含中文文件名（如 80s 的 .../斗罗大陆第001话.mp4），ExoPlayer 需要合法百分号编码。 */
private fun encodeMediaUrl(raw: String): String = buildString {
    for (ch in raw) {
        when {
            ch.code in 33..126 -> append(ch)
            ch == ' ' -> append("%20")
            else -> append(java.net.URLEncoder.encode(ch.toString(), "UTF-8"))
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}