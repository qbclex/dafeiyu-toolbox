package com.dafeiyu.toolsapp.feature.recommend.music

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.ui.shell.Feedback
import kotlin.math.roundToInt

/**
 * 迷你悬浮窗的全局显隐开关：小说阅读页等纯文字界面会临时抑制 App 内悬浮窗，
 * 此时音乐控制交给系统媒体胶囊（MediaSession + MediaStyle 通知）承载，避免遮挡文字。
 */
object MusicFloatVisibility {
    val suppressed = mutableStateOf(false)
}

/**
 * 音乐迷你悬浮窗（仿暮光「音乐悬浮控制器」）：
 * - 收起态：圆形专辑封面悬浮球，外圈显示播放进度，可拖动、松手吸附到屏幕左右边缘；
 * - 展开态：迷你卡片，显示封面/歌名/歌手、播放暂停、下一首、关闭，同样可拖动；
 * - 不依赖无障碍或系统悬浮窗权限，只在工具箱页面内悬浮。
 * 播放器状态复用 [MusicPlaybackCore]，位置持久化到 SharedPreferences。
 */
@Composable
fun MusicFloatingWindow(
    modifier: Modifier = Modifier,
    onOpenPlayer: () -> Unit = {},
) {
    val song by MusicPlaybackCore.nowSong
    val playing by MusicPlaybackCore.playing
    val positionMs by MusicPlaybackCore.positionMs
    val durationMs by MusicPlaybackCore.durationMs
    val coverPic by MusicPlaybackCore.coverPic
    val current = song ?: return
    // 小说阅读页等界面由系统媒体胶囊接管，不画 App 内悬浮窗
    if (MusicFloatVisibility.suppressed.value) return
    val context = LocalContext.current
    // 离开音乐页后 MusicHubScreen 的进度轮询已停止，这里在悬浮窗存活期间继续刷新进度
    LaunchedEffect(playing) {
        while (playing) {
            runCatching { MusicPlaybackCore.mainPlayer().currentPosition }.getOrNull()?.let { p ->
                if (p >= 0L) MusicPlaybackCore.positionMs.longValue = p
            }
            kotlinx.coroutines.delay(500)
        }
    }
    val prefs = remember { context.applicationContext.getSharedPreferences("music_float_window", Context.MODE_PRIVATE) }

    var expanded by rememberSaveable { mutableStateOf(false) }
    // 关闭按钮只对当前歌曲生效，切歌后悬浮窗会重新出现
    var closedFor by rememberSaveable { mutableStateOf("") }
    val songKey = current.rid.toString() + "|" + current.urlId + "|" + current.name
    LaunchedEffect(songKey) {
        if (closedFor.isNotEmpty() && closedFor != songKey) closedFor = ""
    }
    if (closedFor == songKey) return
    // 关闭按钮弹出确认框：彻底关闭音乐，或只隐藏悬浮窗继续播放
    var showCloseDialog by remember { mutableStateOf(false) }

    val openPlayer by rememberUpdatedState(onOpenPlayer)
    val coverUrl = coverPic.ifBlank { current.pic }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        val edge = with(density) { 10.dp.roundToPx() }
        val bubblePx = with(density) { 58.dp.roundToPx() }
        val cardW = with(density) { 300.dp.roundToPx() }
        val cardH = with(density) { 66.dp.roundToPx() }
        val itemW = if (expanded) cardW else bubblePx
        val itemH = if (expanded) cardH else bubblePx
        var pos by remember { mutableStateOf<IntOffset?>(null) }
        val fallback = remember(maxW, maxH, bubblePx) {
            val sx = prefs.getInt("x", -1)
            val sy = prefs.getInt("y", -1)
            if (sx >= 0 && sy >= 0) {
                IntOffset(
                    sx.coerceIn(0, (maxW - bubblePx).coerceAtLeast(0)),
                    sy.coerceIn(edge, (maxH - bubblePx - edge).coerceAtLeast(edge)),
                )
            } else {
                IntOffset(
                    (maxW - bubblePx - edge).coerceAtLeast(0),
                    (maxH - bubblePx - with(density) { 132.dp.roundToPx() }).coerceAtLeast(edge),
                )
            }
        }
        val cur = pos ?: fallback
        val x = cur.x.coerceIn(0, (maxW - itemW).coerceAtLeast(0))
        val y = cur.y.coerceIn(edge, (maxH - itemH - edge).coerceAtLeast(edge))

        // 拖动 + 点击手势：收起态支持拖动/点击展开；展开态只处理拖动，内部按钮走各自 clickable
        // 注意：悬浮窗自身会随拖动移动，pointer 的本地坐标是相对「移动后的自己」的，
        // 因此必须换算到根坐标系（本地坐标 + 当前偏移）再算位移，否则位置会越拖越偏。
        fun dragModifier(tapOnRelease: (() -> Unit)?) = Modifier.pointerInput(maxW, maxH, itemW, itemH, expanded) {
            val minX = 0
            val maxX = (maxW - itemW).coerceAtLeast(0)
            val minY = edge
            val maxY = (maxH - itemH - edge).coerceAtLeast(edge)
            fun clamp(p: IntOffset) = IntOffset(
                p.x.coerceIn(minX, maxX),
                p.y.coerceIn(minY, maxY),
            )
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val start = clamp(pos ?: fallback)
                // 按下时的根坐标 = 本地按下点 + 当时偏移
                val downRoot = down.position + Offset(start.x.toFloat(), start.y.toFloat())
                var dragging = false
                var last = start
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    // 当前根坐标：用 pos（始终最新）而非捕获的旧值，避免拖动反馈导致漂移
                    val cur = clamp(pos ?: start)
                    val root = change.position + Offset(cur.x.toFloat(), cur.y.toFloat())
                    val total = root - downRoot
                    if (!dragging && total.getDistance() > viewConfiguration.touchSlop) {
                        dragging = true
                    }
                    if (dragging) {
                        change.consume()
                        last = clamp(
                            IntOffset(
                                (start.x + total.x).roundToInt(),
                                (start.y + total.y).roundToInt(),
                            ),
                        )
                        pos = last
                    }
                }
                if (dragging) {
                    // 松手后吸附到最近的左右边缘；展开态保持在屏幕内
                    val centerX = last.x + itemW / 2
                    val snappedX = if (centerX < maxW / 2) edge else (maxW - itemW - edge).coerceAtLeast(edge)
                    val finalPos = IntOffset(snappedX, last.y)
                    pos = finalPos
                    prefs.edit().putInt("x", finalPos.x).putInt("y", finalPos.y).apply()
                } else {
                    tapOnRelease?.invoke()
                }
            }
        }

        if (!expanded) {
            // 收起态：专辑封面悬浮球 + 环形进度
            Box(
                Modifier
                    .offset { IntOffset(x, y) }
                    .size(58.dp)
                    .shadow(8.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .semantics { contentDescription = "音乐悬浮窗" }
                    .then(dragModifier(tapOnRelease = {
                        Feedback.tap(context)
                        expanded = true
                    })),
                contentAlignment = Alignment.Center,
            ) {
                if (coverUrl.isNotBlank()) {
                    RemoteThumb(url = coverUrl, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                // 环形进度
                val fraction = if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val ringColor = MaterialTheme.colorScheme.primary
                androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                    val stroke = 2.5.dp.toPx()
                    val inset = stroke / 2f
                    drawArc(
                        color = Color.Black.copy(alpha = 0.28f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                    )
                    if (fraction > 0f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                        )
                    }
                }
            }
        } else {
            // 展开态：迷你控制卡片
            Surface(
                modifier = Modifier
                    .offset { IntOffset(x, y) }
                    .width(300.dp)
                    .height(66.dp)
                    .shadow(10.dp, RoundedCornerShape(22.dp), clip = false)
                    .then(dragModifier(tapOnRelease = null))
                    .semantics { contentDescription = "音乐悬浮控制器" },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                tonalElevation = 2.dp,
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // 点封面收起成悬浮球
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    Feedback.tap(context)
                                    expanded = false
                                }
                                .semantics { contentDescription = "收起悬浮窗" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (coverUrl.isNotBlank()) {
                                RemoteThumb(url = coverUrl, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable {
                                    Feedback.tap(context)
                                    openPlayer()
                                }
                                .semantics { contentDescription = "打开播放页" },
                        ) {
                            Text(
                                current.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (current.artist.isNotBlank()) {
                                Text(
                                    current.artist,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = { MusicPlaybackCore.playPrev() },
                            modifier = Modifier.size(34.dp).semantics { contentDescription = "上一首" },
                        ) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        IconButton(
                            onClick = { MusicPlaybackCore.togglePlay() },
                            modifier = Modifier.size(36.dp).semantics { contentDescription = if (playing) "暂停" else "播放" },
                        ) {
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        IconButton(
                            onClick = { MusicPlaybackCore.playNext() },
                            modifier = Modifier.size(34.dp).semantics { contentDescription = "下一首" },
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                Feedback.tap(context)
                                showCloseDialog = true
                            },
                            modifier = Modifier.size(30.dp).semantics { contentDescription = "关闭悬浮窗" },
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    // 底部细进度条
                    val fraction = if (durationMs > 0L) {
                        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Box(
                        Modifier.fillMaxWidth().height(2.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(fraction).height(2.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }

    if (showCloseDialog) {
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text("关闭音乐？", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "「关闭音乐」会停止播放并收起悬浮窗；「仅隐藏悬浮窗」只隐藏这个悬浮球，音乐继续播放，切歌后会再次出现。",
                    fontSize = 13.5.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showCloseDialog = false
                    closedFor = songKey
                    MusicPlaybackCore.stopPlayback()
                }) { Text("关闭音乐") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showCloseDialog = false
                        closedFor = songKey
                    }) { Text("仅隐藏悬浮窗") }
                    TextButton(onClick = { showCloseDialog = false }) { Text("取消") }
                }
            },
        )
    }
}
