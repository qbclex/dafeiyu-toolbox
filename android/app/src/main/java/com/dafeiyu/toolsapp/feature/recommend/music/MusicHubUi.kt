package com.dafeiyu.toolsapp.feature.recommend.music

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.fetchThumb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 音乐页配色：照暮光音乐工具的浅薄荷绿 + 米色卡片。 */
internal object HubColors {
    val Bg = Color(0xFFF3F8F4)
    val BgSoft = Color(0xFFEFF5F1)
    val Ink = Color(0xFF12382B)
    val InkSoft = Color(0xFF667D72)
    val InkFaint = Color(0xFF9AAFA4)
    val Leaf = Color(0xFF2A7F5B)
    val LeafSoft = Color(0xFFDFF1E7)
    val LeafPill = Color(0xFFD3EBDD)
    val TagBg = Color(0xFFD3EFE3)
    val TagInk = Color(0xFF23785C)
    val Selected = Color(0xFFDDF3E5)
    val TabBar = Color(0xFFE8F2EB)
    val MiniPlayer = Color(0xFFFBE9E6)
    val MiniPlayerAccent = Color(0xFFDD3F35)
    val Coral = Color(0xFFD9483C)
    val CardBeige = Color(0xFFF1E9DF)
    val PlayerPlay = Color(0xFFFBB2AA)
    val PlayerPlayInk = Color(0xFF5A1B16)
    val FallbackBase = Color(0xFFB63F32)
}

internal data class Chart(val key: String, val title: String, val keyword: String, val tint: Color)

internal data class Playlist(val title: String, val keyword: String, val tint: Color, val plays: String)

internal val CHARTS = listOf(
    Chart("hot", "热歌榜", "热门歌曲", Color(0xFFF1E9DF)),
    Chart("rise", "飙升榜", "飙升", Color(0xFFE7F2EA)),
    Chart("new", "新歌榜", "新歌", Color(0xFFE9EEF8)),
    Chart("douyin", "短视频热歌", "抖音 热歌", Color(0xFFF8ECE2)),
    Chart("hua", "华语金曲", "华语 经典", Color(0xFFF1E7F0)),
)

internal val PLAYLISTS = listOf(
    Playlist("KPOP女团的回响：以锋芒…", "K-POP 热门", Color(0xFFC9C2E6), "7675"),
    Playlist("流行 | 流行的音乐间是歌…", "伤感 情歌", Color(0xFFB8C4E8), "3万"),
    Playlist("2026短视频最火DJ舞曲", "抖音 热歌", Color(0xFFD8C3C0), "6万"),
    Playlist("原来情绪上头了，连听歌也会…", "华语 青春", Color(0xFFE3C7B4), "1.2万"),
    Playlist("英文耐听BGM | 拒绝焦虑内耗", "英文 放松", Color(0xFFB9D2DB), "8.6万"),
    Playlist("粤语 | 那些年的老歌", "粤语 经典", Color(0xFFCBD9C4), "2.4万"),
)

@Composable
internal fun HubCover(
    pic: String,
    size: Dp,
    corner: Dp = 12.dp,
    fallbackTint: Color = HubColors.LeafSoft,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(fallbackTint, fallbackTint.copy(alpha = 0.62f)))),
        contentAlignment = Alignment.Center,
    ) {
        if (pic.isNotBlank()) {
            key(pic) { RemoteThumb(pic, Modifier.fillMaxSize()) }
        } else {
            Icon(
                Icons.Rounded.MusicNote, contentDescription = null,
                tint = HubColors.Leaf.copy(alpha = 0.7f), modifier = Modifier.size(size * 0.42f),
            )
        }
    }
}

@Composable
internal fun HubTopBar(title: String, onBack: () -> Unit, onSearch: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回",
                tint = HubColors.Ink, modifier = Modifier.size(23.dp),
            )
        }
        Text(
            title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = HubColors.Ink,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp),
        )
        Spacer(Modifier.weight(1f))
        if (onSearch != null) {
            IconButton(onClick = onSearch) {
                Icon(
                    Icons.Rounded.Search, contentDescription = "搜索",
                    tint = HubColors.Ink, modifier = Modifier.size(23.dp),
                )
            }
        }
    }
}

@Composable
internal fun HubSectionHeader(title: String, icon: ImageVector, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = HubColors.Leaf, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = HubColors.Ink)
        Spacer(Modifier.weight(1f))
        if (onClick != null) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(HubColors.LeafSoft).clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "更多",
                    tint = HubColors.Leaf, modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
internal fun HubChartCard(
    chart: Chart,
    songs: List<MusicHubKit.Song>,
    loading: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = chart.tint,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.width(304.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            HubCover(
                pic = songs.firstOrNull()?.pic.orEmpty(),
                size = 92.dp, corner = 14.dp, fallbackTint = Color.White.copy(alpha = 0.55f),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    chart.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = HubColors.Ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                if (songs.isEmpty()) {
                    repeat(3) {
                        Text(
                            if (loading) "加载中…" else "暂无数据",
                            fontSize = 11.5.sp, color = HubColors.InkSoft,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                } else {
                    songs.take(3).forEachIndexed { i, s ->
                        Row(Modifier.padding(bottom = 4.dp)) {
                            Text(
                                "${i + 1}", fontSize = 11.5.sp, color = HubColors.InkSoft,
                                fontWeight = FontWeight.Medium, modifier = Modifier.width(15.dp),
                            )
                            Text(
                                "${s.name} · ${s.artist}", fontSize = 11.5.sp,
                                color = HubColors.Ink.copy(alpha = 0.88f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HubPlaylistCard(
    p: Playlist,
    cover: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(p.tint, p.tint.copy(alpha = 0.72f)))),
        ) {
            if (cover.isNotBlank()) {
                RemoteThumb(cover, Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.MusicNote, contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(36.dp),
                    )
                }
            }
            Row(
                Modifier.align(Alignment.TopStart).padding(7.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x8C121212))
                    .padding(horizontal = 6.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Headphones, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(10.dp),
                )
                Spacer(Modifier.width(2.dp))
                Text(p.plays, color = Color.White, fontSize = 9.5.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            p.title, fontSize = 12.5.sp, color = HubColors.Ink, lineHeight = 16.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun HubSongRow(
    song: MusicHubKit.Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onViewCover: () -> Unit,
    onDownload: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(if (isCurrent) HubColors.Selected else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HubCover(song.pic, 52.dp, 12.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    color = if (isCurrent) HubColors.Coral else HubColors.Ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.clip(RoundedCornerShape(4.dp)).background(HubColors.TagBg)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text("网易", fontSize = 9.sp, color = HubColors.TagInk, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        song.artist, fontSize = 11.5.sp, color = HubColors.InkSoft,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                if (isCurrent && isPlaying) "播放中" else MusicHubKit.durationText(song.duration),
                fontSize = 11.5.sp, color = if (isCurrent) HubColors.Coral else HubColors.InkSoft,
            )
            Spacer(Modifier.width(2.dp))
            Box(
                Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "取消收藏" else "收藏",
                    tint = if (isFavorite) HubColors.Coral else HubColors.Ink.copy(alpha = 0.75f),
                    modifier = Modifier.size(19.dp),
                )
            }
            Box(
                Modifier.size(34.dp).clip(CircleShape).clickable { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.MoreVert, contentDescription = "更多",
                    tint = HubColors.Ink.copy(alpha = 0.75f), modifier = Modifier.size(19.dp),
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("播放") }, onClick = { menu = false; onClick() })
                    DropdownMenuItem(text = { Text("下载歌曲") }, onClick = { menu = false; onDownload() })
                    DropdownMenuItem(text = { Text("查看封面") }, onClick = { menu = false; onViewCover() })
                    DropdownMenuItem(
                        text = { Text(if (isFavorite) "取消收藏" else "收藏") },
                        onClick = { menu = false; onToggleFavorite() },
                    )
                }
            }
        }
    }
}

@Composable
internal fun HubMiniPlayer(
    song: MusicHubKit.Song,
    cover: String,
    playing: Boolean,
    resolving: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(56.dp)
            .shadow(6.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(RoundedCornerShape(28.dp)).background(HubColors.MiniPlayer)
            .clickable(onClick = onClick).padding(start = 7.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubCover(cover.ifBlank { song.pic }, 42.dp, 11.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = HubColors.Ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist, fontSize = 10.5.sp, color = HubColors.InkSoft,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(HubColors.MiniPlayerAccent)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (resolving) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) MusicHubKit.PAUSE else MusicHubKit.PLAY,
                    tint = Color.White, modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(Modifier.width(2.dp))
        Box(
            Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onNext),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.SkipNext, contentDescription = MusicHubKit.NEXT,
                tint = HubColors.Ink, modifier = Modifier.size(23.dp),
            )
        }
    }
}

private data class HubTab(val label: String, val icon: ImageVector)

private val HUB_TABS = listOf(
    HubTab("推荐", Icons.Rounded.Explore),
    HubTab("收藏", Icons.Rounded.FavoriteBorder),
    HubTab("最近播放", Icons.Rounded.History),
    HubTab("下载", Icons.Rounded.Download),
)

@Composable
internal fun HubBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HubColors.TabBar).navigationBarsPadding()
            .padding(top = 6.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HUB_TABS.forEachIndexed { i, tab ->
            val active = i == selected
            Column(Modifier.weight(1f).clickable { onSelect(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.width(46.dp).height(28.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (active) HubColors.LeafPill else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon, contentDescription = tab.label,
                        tint = if (active) HubColors.Leaf else HubColors.InkSoft.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    tab.label, fontSize = 10.sp,
                    color = if (active) HubColors.Ink else HubColors.InkSoft,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
internal fun HubEmptyState(icon: ImageVector, title: String, subtitle: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(76.dp).clip(CircleShape).background(HubColors.LeafSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = HubColors.Leaf, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = HubColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = HubColors.InkSoft, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
    }
}

// ------------------------------------------------------------ 播放器与歌词

private fun shade(base: Color, keep: Float): Color {
    val darkR = 0.10f
    val darkG = 0.08f
    val darkB = 0.08f
    return Color(
        red = (base.red * keep + darkR * (1f - keep)).coerceIn(0f, 1f),
        green = (base.green * keep + darkG * (1f - keep)).coerceIn(0f, 1f),
        blue = (base.blue * keep + darkB * (1f - keep)).coerceIn(0f, 1f),
    )
}

private fun averageColor(bmp: Bitmap): Color {
    val small = Bitmap.createScaledBitmap(bmp, 24, 24, true)
    var r = 0f
    var g = 0f
    var b = 0f
    var w = 0f
    for (y in 0 until small.height) {
        for (x in 0 until small.width) {
            val c = small.getPixel(x, y)
            val rr = ((c shr 16) and 0xFF) / 255f
            val gg = ((c shr 8) and 0xFF) / 255f
            val bb = (c and 0xFF) / 255f
            val mx = maxOf(rr, gg, bb)
            val mn = minOf(rr, gg, bb)
            val sat = if (mx > 0f) (mx - mn) / mx else 0f
            val weight = 0.25f + sat * 1.2f
            r += rr * weight
            g += gg * weight
            b += bb * weight
            w += weight
        }
    }
    if (w <= 0f) return HubColors.FallbackBase
    val scale = 1f / w
    return Color((r * scale).coerceIn(0f, 1f), (g * scale).coerceIn(0f, 1f), (b * scale).coerceIn(0f, 1f))
}

/** 从封面取一个主色调 + 位图，用于播放页/歌词页的深色渐变背景。 */
@Composable
internal fun rememberBackdrop(url: String): Pair<Color, ImageBitmap?> {
    val context = LocalContext.current
    var base by remember(url) { mutableStateOf(HubColors.FallbackBase) }
    var image by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        base = HubColors.FallbackBase
        image = null
        val key = url.trim()
        if (key.isEmpty()) return@LaunchedEffect
        val bmp = withContext(Dispatchers.IO) { runCatching { fetchThumb(context, key) }.getOrNull() }
        if (bmp != null) {
            base = averageColor(bmp)
            image = bmp.asImageBitmap()
        }
    }
    return base to image
}

@Composable
private fun PlayerSquareButton(
    icon: ImageVector,
    desc: String,
    size: Dp,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.30f))
            .background(
                if (active) HubColors.PlayerPlay.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.10f),
            ).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, contentDescription = desc,
            tint = if (active) HubColors.PlayerPlayInk else Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(size * 0.46f),
        )
    }
}

@Composable
private fun PlayerPillIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, contentDescription = desc, tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
internal fun MusicPlayerOverlay(
    song: MusicHubKit.Song,
    cover: String,
    sourceLabel: String,
    brLabel: String,
    qualityLabel: String,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    favorite: Boolean,
    nextTitle: String,
    queueSize: Int,
    shuffle: Boolean,
    repeatOne: Boolean,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onFavorite: () -> Unit,
    onCover: () -> Unit,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onQuality: () -> Unit,
    onSource: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
) {
    val (base, bmp) = rememberBackdrop(cover.ifBlank { song.pic })
    val top = shade(base, 0.84f)
    val mid = shade(base, 0.48f)
    val bottom = shade(base, 0.24f)
    var menu by remember { mutableStateOf(false) }
    val chipText = listOf(sourceLabel.ifBlank { "网易" }, brLabel).filter { it.isNotBlank() }.joinToString(" · ")

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, mid, bottom)))) {
        if (bmp != null) {
            Image(
                bmp, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.24f },
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.30f)),
                ),
            ),
        )
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val coverSize = minOf(maxWidth - 52.dp, maxHeight * 0.34f)
            Column(
                Modifier.fillMaxSize().padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.size(width = 38.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.42f)))
                Spacer(Modifier.height(18.dp))
                Box(
                    Modifier.size(coverSize).clip(RoundedCornerShape(28.dp))
                        .shadow(18.dp, RoundedCornerShape(28.dp)).clickable(onClick = onCover),
                    contentAlignment = Alignment.Center,
                ) {
                    HubCover(
                        cover.ifBlank { song.pic }, coverSize, 28.dp,
                        fallbackTint = base.copy(alpha = 0.75f),
                    )
                }
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            song.name, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFFA7E3D2))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(chipText, fontSize = 10.sp, color = Color(0xFF0E4637), fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                listOf(song.artist, song.album).filter { it.isNotBlank() }.joinToString(" · "),
                                color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onFavorite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (favorite) "取消收藏" else "收藏",
                            tint = if (favorite) Color(0xFFFF9C93) else Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).clickable { menu = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert, contentDescription = "更多",
                            tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(23.dp),
                        )
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (favorite) "取消收藏" else "收藏歌曲") },
                                onClick = { menu = false; onFavorite() },
                            )
                            DropdownMenuItem(text = { Text("查看封面") }, onClick = { menu = false; onCover() })
                            DropdownMenuItem(text = { Text("音质 · $qualityLabel") }, onClick = { menu = false; onQuality() })
                            DropdownMenuItem(text = { Text("音源 · $sourceLabel") }, onClick = { menu = false; onSource() })
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                Slider(
                    value = fraction,
                    onValueChange = onSeek,
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color(0xFFF6B6AD),
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                    Text(
                        MusicHubKit.durationText((positionMs / 1000).toInt()),
                        color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        MusicHubKit.durationText((durationMs / 1000).toInt()),
                        color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerSquareButton(Icons.Rounded.Shuffle, "随机播放", 50.dp, active = shuffle, onClick = onShuffle)
                    PlayerSquareButton(Icons.Rounded.SkipPrevious, MusicHubKit.PREV, 50.dp, onClick = onPrev)
                    Box(
                        Modifier.size(78.dp).clip(RoundedCornerShape(24.dp)).background(HubColors.PlayerPlay)
                            .clickable(onClick = onToggle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) MusicHubKit.PAUSE else MusicHubKit.PLAY,
                            tint = HubColors.PlayerPlayInk, modifier = Modifier.size(40.dp),
                        )
                    }
                    PlayerSquareButton(Icons.Rounded.SkipNext, MusicHubKit.NEXT, 50.dp, onClick = onNext)
                    PlayerSquareButton(
                        if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        if (repeatOne) "单曲循环" else "列表循环", 50.dp, active = repeatOne, onClick = onRepeat,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    if (nextTitle.isNotBlank()) "下一首: $nextTitle" else "已是最后一首",
                    color = Color.White.copy(alpha = 0.82f), fontSize = 12.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.padding(bottom = 12.dp).height(50.dp).clip(RoundedCornerShape(25.dp))
                        .background(Color.White.copy(alpha = 0.10f)).padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                ) {
                    PlayerPillIcon(Icons.Rounded.Lyrics, "歌词", onLyrics)
                    Box {
                        PlayerPillIcon(Icons.AutoMirrored.Rounded.QueueMusic, "播放列表", onQueue)
                        if (queueSize > 0) {
                            Box(
                                Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp)
                                    .clip(RoundedCornerShape(8.dp)).background(Color(0xFFFF7C74))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    queueSize.toString(), color = Color(0xFF3A1512),
                                    fontSize = 8.5.sp, fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    PlayerPillIcon(Icons.Rounded.GraphicEq, "音质", onQuality)
                    PlayerPillIcon(Icons.Rounded.Tune, "音源", onSource)
                }
            }
        }
    }
}

@Composable
internal fun MusicLyricsOverlay(
    song: MusicHubKit.Song,
    cover: String,
    sourceLabel: String,
    lyrics: List<MusicHubKit.LrcLine>,
    loading: Boolean,
    positionMs: Long,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onBack: () -> Unit,
    onSeekTo: (Long) -> Unit,
) {
    val (base, bmp) = rememberBackdrop(cover.ifBlank { song.pic })
    val top = shade(base, 0.44f)
    val mid = shade(base, 0.22f)
    val bottom = shade(base, 0.10f)
    val current = if (lyrics.isEmpty()) -1 else lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val listState = rememberLazyListState()
    LaunchedEffect(current, lyrics.size) {
        if (current >= 0) listState.animateScrollToItem((current - 3).coerceAtLeast(0))
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, mid, bottom)))) {
        if (bmp != null) {
            Image(
                bmp, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.12f },
            )
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.align(Alignment.CenterHorizontally).size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.4f)),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).clickable(onClick = onBack),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HubCover(cover.ifBlank { song.pic }, 44.dp, 12.dp, fallbackTint = base.copy(alpha = 0.7f))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        song.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFFA7E3D2))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                sourceLabel.ifBlank { "网易" }, color = Color(0xFF0E4637),
                                fontSize = 9.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            listOf(song.artist, song.album).filter { it.isNotBlank() }.joinToString(" · "),
                            color = Color.White.copy(alpha = 0.68f), fontSize = 11.5.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onFavorite),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (favorite) "取消收藏" else "收藏",
                        tint = if (favorite) Color(0xFFFF9C93) else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            if (lyrics.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (loading) "正在加载歌词…" else "暂无歌词",
                        color = Color.White.copy(alpha = 0.55f), fontSize = 14.sp,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    contentPadding = PaddingValues(top = 32.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(lyrics) { i, line ->
                        val active = i == current
                        Text(
                            line.text,
                            fontSize = if (active) 25.sp else 20.sp,
                            lineHeight = if (active) 34.sp else 29.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) Color.White else Color.White.copy(alpha = if (i < current) 0.30f else 0.45f),
                            modifier = Modifier.fillMaxWidth().clickable { onSeekTo(line.timeMs) }
                                .padding(vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------ 弹层

@Composable
internal fun HubSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)).clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val swallow = remember { MutableInteractionSource() }
            Surface(
                modifier = Modifier.fillMaxWidth().clickable(interactionSource = swallow, indication = null, onClick = {}),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = HubColors.Bg,
            ) {
                Column(Modifier.navigationBarsPadding().padding(top = 10.dp, bottom = 14.dp)) {
                    Box(
                        Modifier.align(Alignment.CenterHorizontally).size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp)).background(HubColors.Ink.copy(alpha = 0.18f)),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        title, Modifier.padding(horizontal = 20.dp),
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = HubColors.Ink,
                    )
                    Spacer(Modifier.height(6.dp))
                    content()
                }
            }
        }
    }
}

@Composable
internal fun HubSheetOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title, fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) HubColors.Leaf else HubColors.Ink,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 11.5.sp, color = HubColors.InkSoft)
            }
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "已选", tint = HubColors.Leaf, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun HubCoverDialog(cover: String, title: String, artist: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color(0xE60B0B0B)).clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(300.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF232323)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cover.isNotBlank()) {
                        key(cover) { RemoteThumb(cover, Modifier.fillMaxSize()) }
                    } else {
                        Icon(
                            Icons.Rounded.MusicNote, contentDescription = null,
                            tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(88.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    artist, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
