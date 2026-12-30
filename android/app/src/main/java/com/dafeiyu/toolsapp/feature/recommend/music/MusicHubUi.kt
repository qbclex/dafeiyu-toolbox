package com.dafeiyu.toolsapp.feature.recommend.music

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.fetchThumb
import com.dafeiyu.toolsapp.ui.shell.FishColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

// ---------------------------------------------------------------- 配色（仿暮光工具箱 4.1.2 音乐 · 深色）

internal object HubColors {
    /**
     * 壳层（首页 / 榜单 / 歌单 / 搜索 / 下载列表）跟随工具箱明暗主题；播放页、歌词页、
     * 播放队列使用封面取色的深色渐变，不受此开关影响，始终保持深色。
     */
    private var light by mutableStateOf(false)
    val isLight: Boolean get() = light

    fun applyLight(enable: Boolean) {
        if (light != enable) light = enable
    }

    // 固定深色（深色主题 & 深色渐变头卡使用）
    private val DarkBg = Color(0xFF0B0D0C)
    private val DarkSurface = Color(0xFF151917)
    private val DarkSurfaceRow = Color(0xFF141816)
    private val DarkSurfaceHi = Color(0xFF1F2422)
    private val DarkInk = Color(0xFFF2F5F3)
    private val DarkInkSoft = Color(0xFF98A39D)
    private val DarkInkFaint = Color(0xFF6B7670)
    private val DarkMint = Color(0xFFA9D8BE)
    private val DarkMintBright = Color(0xFFC9E8D3)
    private val DarkMintDeep = Color(0xFF24382D)
    private val DarkPillBg = Color(0xFF1F2C25)
    private val DarkSelected = Color(0xFF3E5C49)
    private val DarkDivider = Color(0xFF202624)

    val Bg: Color get() = if (light) Color(0xFFF6F2EA) else DarkBg
    val Surface: Color get() = if (light) Color(0xFFFFFFFF) else DarkSurface
    val SurfaceRow: Color get() = if (light) Color(0xFFFFFEFB) else DarkSurfaceRow
    val SurfaceHi: Color get() = if (light) Color(0xFFF1ECE2) else DarkSurfaceHi
    /** 置顶渐变头卡保持深色，让白色文案始终可读。 */
    val HeroTop = Color(0xFF37533F)
    val HeroBottom = Color(0xFF233729)
    val Selected: Color get() = if (light) FishColors.Accent.copy(alpha = 0.14f) else DarkSelected
    /** 选中行上的文字颜色（深色选中底用白字，浅色浅底用主色字）。 */
    val OnSelected: Color get() = if (light) lerp(FishColors.Accent, Color.Black, 0.18f) else Color.White
    val Ink: Color get() = if (light) Color(0xFF1E2422) else DarkInk
    val InkSoft: Color get() = if (light) Color(0xFF5E6862) else DarkInkSoft
    val InkFaint: Color get() = if (light) Color(0xFF8D9691) else DarkInkFaint
    val Mint: Color get() = if (light) lerp(FishColors.Accent, Color.Black, 0.16f) else DarkMint
    /** 亮色按钮底：浅色下用主色，文字用 [ButtonInk]。 */
    val MintBright: Color get() = if (light) FishColors.Accent else DarkMintBright
    val ButtonInk: Color get() = if (light) Color.White else Color(0xFF143024)
    val MintDeep: Color get() = if (light) lerp(FishColors.Accent, Color.White, 0.84f) else DarkMintDeep
    val PillBg: Color get() = if (light) lerp(FishColors.Accent, Color.White, 0.88f) else DarkPillBg
    val Peach: Color get() = if (light) Color(0xFFD9654A) else Color(0xFFF2A283)
    val PeachStrong = Color(0xFFF09A7A)
    val Periwinkle = Color(0xFF7E91EE)
    val BlueMedia: Color get() = FishColors.Accent
    val TagBg = Color(0xFFD5E3B4)
    val TagInk = Color(0xFF3D4A22)
    val Divider: Color get() = if (light) Color(0xFFE5DFD3) else DarkDivider
    // 音源管理等暖色深色子页固定深色，不随明暗切换
    val WarmBg = Color(0xFF181411)
    val WarmCard = Color(0xFF25201D)
    val FallbackWarm = Color(0xFF9A6238)
    val Error: Color get() = if (light) Color(0xFFBA1A1A) else Color(0xFFFF8A80)
}

// ---------------------------------------------------------------- 数据模型

internal data class Chart(
    val key: String,
    val title: String,
    val keyword: String,
    val top: Color,
    val bottom: Color,
)

internal val CHARTS = listOf(
    Chart("hot", "热歌榜", "热门歌曲", Color(0xFF8C5526), Color(0xFF2B1C12)),
    Chart("new", "新歌榜", "新歌", Color(0xFF7A3226), Color(0xFF2C1714)),
    Chart("rise", "飙升榜", "飙升", Color(0xFF6B4A1E), Color(0xFF241D11)),
    Chart("douyin", "短视频热歌", "抖音 热歌", Color(0xFF234636), Color(0xFF11201A)),
    Chart("hua", "华语金曲", "华语 经典", Color(0xFF25424C), Color(0xFF101D22)),
)

internal data class Playlist(
    val key: String,
    val title: String,
    val keyword: String,
    val badge: String,
    val plays: String,
    val category: String,
    val tint: Color,
)

internal val PLAYLISTS = listOf(
    Playlist("kr100", "收藏量100w+韩语热歌合集", "韩语 热歌", "今日精选", "242万", "韩语", Color(0xFF5B76C4)),
    Playlist("good", "开口即惊艳！好评如潮的神仙歌曲", "热门 歌曲", "编辑精选", "352万", "流行", Color(0xFFC9A189)),
    Playlist("djcar", "车载劲爆DJ：提神醒脑不犯困", "车载 DJ", "DJ", "429万", "DJ", Color(0xFF6EA04A)),
    Playlist("emo", "原来情绪上头了，连听歌也会哭啊", "伤感 情歌", "情绪", "253万", "华语", Color(0xFF8E9BB0)),
    Playlist("silent", "停止联系，是我们做过最默契的事", "粤语 伤感", "粤语", "313万", "华语", Color(0xFF9A8DC2)),
    Playlist("old", "经典老歌大放送！一人一首代表作", "华语 经典", "怀旧", "1.1亿", "华语", Color(0xFFC0554C)),
    Playlist("djnet", "短视频DJ热门歌曲｜网红BGM", "DJ 热歌", "热门", "477万", "DJ", Color(0xFF7E6BCB)),
    Playlist("love", "爱的故事翻篇，被爱的人不用道歉", "英文 情歌", "英文", "372万", "欧美", Color(0xFFD98C9E)),
    Playlist("guofeng", "古风戏腔丨一曲舞霓裳清影醉红颜", "古风", "古风", "95万", "古风", Color(0xFF4E9A97)),
    Playlist("hot2026", "2026全网热门歌曲盘点", "热门歌曲", "盘点", "189万", "流行", Color(0xFF6F9D6B)),
    Playlist("campus", "校园时光机｜青春里的那首歌", "校园 青春", "青春", "168万", "流行", Color(0xFF6E9CC4)),
    Playlist("night", "深夜治愈｜一个人也要好好睡", "英文 治愈", "治愈", "276万", "欧美", Color(0xFF4F699B)),
)

internal val PLAZA_CATS = listOf("最热", "华语", "流行", "韩语", "欧美", "DJ", "古风")

// ---------------------------------------------------------------- 颜色工具

internal fun shade(base: Color, keep: Float): Color {
    val t = (1f - keep).coerceIn(0f, 1f)
    return Color(
        red = (base.red * keep + 0.05f * t).coerceIn(0f, 1f),
        green = (base.green * keep + 0.05f * t).coerceIn(0f, 1f),
        blue = (base.blue * keep + 0.05f * t).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

/** 调整 HSV：饱和度与明度倍数，minV 保底，避免深色封面渐变太黑。 */
internal fun vivid(base: Color, satMul: Float, valMul: Float, minV: Float = 0f): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.rgb(
            (base.red * 255f).toInt().coerceIn(0, 255),
            (base.green * 255f).toInt().coerceIn(0, 255),
            (base.blue * 255f).toInt().coerceIn(0, 255),
        ),
        hsv,
    )
    hsv[1] = (hsv[1] * satMul).coerceIn(0f, 1f)
    hsv[2] = (hsv[2] * valMul).coerceIn(minV, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

internal fun lightAccent(base: Color, amount: Float = 0.56f): Color {
    val a = amount.coerceIn(0f, 1f)
    return Color(
        red = base.red + (1f - base.red) * a,
        green = base.green + (1f - base.green) * a,
        blue = base.blue + (1f - base.blue) * a,
        alpha = 1f,
    )
}

internal fun averageColor(bmp: Bitmap): Color {
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return HubColors.FallbackWarm
    val stepX = (w / 24).coerceAtLeast(1)
    val stepY = (h / 24).coerceAtLeast(1)
    var r = 0.0
    var g = 0.0
    var b = 0.0
    var weight = 0.0
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bmp.getPixel(x, y)
            val pr = android.graphics.Color.red(px) / 255f
            val pg = android.graphics.Color.green(px) / 255f
            val pb = android.graphics.Color.blue(px) / 255f
            val mx = maxOf(pr, pg, pb)
            val mn = minOf(pr, pg, pb)
            val sat = if (mx > 0f) (mx - mn) / mx else 0f
            val wgt = 0.25 + sat
            r += pr * wgt
            g += pg * wgt
            b += pb * wgt
            weight += wgt
            x += stepX
        }
        y += stepY
    }
    if (weight <= 0.0) return HubColors.FallbackWarm
    return Color(
        (r / weight).toFloat().coerceIn(0f, 1f),
        (g / weight).toFloat().coerceIn(0f, 1f),
        (b / weight).toFloat().coerceIn(0f, 1f),
    )
}

@Composable
internal fun rememberBackdrop(url: String): Pair<Color, ImageBitmap?> {
    val context = LocalContext.current
    var base by remember(url) { mutableStateOf(HubColors.FallbackWarm) }
    var bmp by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isBlank()) {
            base = HubColors.FallbackWarm
            bmp = null
            return@LaunchedEffect
        }
        val res = withContext(Dispatchers.IO) {
            val b = fetchThumb(context, url) ?: return@withContext null
            averageColor(b) to b.asImageBitmap()
        }
        if (res != null) {
            base = res.first
            bmp = res.second
        } else {
            base = HubColors.FallbackWarm
            bmp = null
        }
    }
    return base to bmp
}

// ---------------------------------------------------------------- 基础组件

@Composable
internal fun HubCover(
    pic: String,
    size: Dp,
    corner: Dp = 14.dp,
    fallback: Color = HubColors.SurfaceHi,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(fallback, fallback.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center,
    ) {
        if (pic.isNotBlank()) {
            key(pic) { RemoteThumb(pic, Modifier.fillMaxSize()) }
        } else {
            Icon(
                Icons.Rounded.MusicNote, contentDescription = null,
                tint = Color.White.copy(alpha = 0.42f), modifier = Modifier.size(size * 0.38f),
            )
        }
    }
}

@Composable
internal fun HubTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(46.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回",
                    tint = HubColors.Ink, modifier = Modifier.size(26.dp),
                )
            }
            Text(
                title, color = HubColors.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 2.dp),
            )
        } else {
            Text(
                title, color = HubColors.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 16.dp),
            )
        }
        actions()
    }
}

@Composable
internal fun HubSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, color = HubColors.Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = modifier)
}

@Composable
internal fun PillMore(text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(HubColors.PillBg).clickable(onClick = onClick)
            .padding(start = 13.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = HubColors.Mint, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "更多",
            tint = HubColors.Mint, modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
internal fun StatPill(text: String, icon: ImageVector? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF20302A)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color(0xFFD6E4DB), modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, color = Color(0xFFE7EFEA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun CircleShortcut(icon: ImageVector, label: String, tint: Color, bg: Color, onClick: () -> Unit) {
    Column(
        Modifier.width(86.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(label, color = HubColors.Ink.copy(alpha = 0.92f), fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
internal fun ChartCard(
    chart: Chart,
    songs: List<MusicHubKit.Song>,
    fullWidth: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(312.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(chart.top, chart.bottom)))
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HubCover(songs.firstOrNull()?.pic.orEmpty(), 98.dp, 18.dp, fallback = chart.top.copy(alpha = 0.9f))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(chart.title, color = Color.White, fontSize = 17.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(9.dp))
                if (songs.isEmpty()) {
                    Text("打开榜单查看歌曲", color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp)
                } else {
                    songs.take(3).forEachIndexed { i, s ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${i + 1}", color = Color.White.copy(alpha = 0.82f), fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold, modifier = Modifier.width(20.dp),
                            )
                            Text(
                                "${s.name} · ${s.artist}", color = Color.White.copy(alpha = 0.95f), fontSize = 12.5.sp,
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
internal fun PlaylistFeatureRow(
    pl: Playlist,
    cover: String,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(26.dp)).background(HubColors.Surface)
            .clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubCover(cover, 106.dp, 22.dp, fallback = pl.tint)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(HubColors.MintDeep).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(pl.badge, color = HubColors.Mint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = HubColors.Ink.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(pl.plays, color = HubColors.Ink.copy(alpha = 0.72f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(pl.title, color = HubColors.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(HubColors.MintBright).clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "播放${pl.title}", tint = HubColors.ButtonInk, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
internal fun PlaylistWideCard(
    pl: Playlist,
    cover: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.width(162.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(162.dp).clip(RoundedCornerShape(22.dp))) {
            HubCover(cover, 162.dp, 22.dp, fallback = pl.tint, modifier = Modifier.matchParentSize())
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))),
                ),
            )
            Row(
                Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text(pl.plays, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            pl.title, color = HubColors.Ink, fontSize = 13.5.sp, lineHeight = 18.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
internal fun PlaylistGridCell(
    pl: Playlist,
    cover: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(18.dp))) {
            HubCover(cover, 112.dp, 18.dp, fallback = pl.tint, modifier = Modifier.matchParentSize())
            Row(
                Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.52f)).padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text(pl.plays, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            pl.title, color = HubColors.Ink, fontSize = 13.sp, lineHeight = 17.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
internal fun ArtistCell(
    artist: ArtistDirectory.Entry,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    showSongCount: Boolean = true,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(76.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(lightAccent(tint, 0.18f), shade(tint, 0.62f)))),
                contentAlignment = Alignment.Center,
            ) {
                if (artist.pic.isNotBlank()) {
                    key(artist.pic) { RemoteThumb(artist.pic, Modifier.fillMaxSize()) }
                } else {
                    Text(artist.name.take(1), color = Color.White.copy(alpha = 0.94f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (rank != null) {
                Box(
                    Modifier.align(Alignment.TopStart).offset(x = 1.dp, y = 1.dp)
                        .size(22.dp).clip(CircleShape)
                        .background(if (rank <= 3) HubColors.PeachStrong else HubColors.SurfaceHi),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        rank.toString(),
                        color = if (rank <= 3) Color(0xFF3A1B10) else HubColors.InkSoft,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            artist.name, color = HubColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (showSongCount) {
            Spacer(Modifier.height(2.dp))
            Text("${artist.songCount} 首", color = HubColors.InkSoft, fontSize = 11.sp, maxLines = 1)
        }
    }
}

internal fun artistTint(artist: ArtistDirectory.Entry): Color {
    var hash = 0
    for (ch in artist.name) hash = hash * 31 + ch.code
    return listOf(
        Color(0xFF7A5638), Color(0xFF4A5E7A), Color(0xFF4C4A48), Color(0xFF3E5F63),
        Color(0xFF6A4C5E), Color(0xFF7A4A3C), Color(0xFF5C4C7A), Color(0xFF3F5B49),
        Color(0xFF5A4E3A), Color(0xFF6E5C4A),
    )[kotlin.math.abs(hash) % 10]
}

@Composable
internal fun SongRow(
    song: MusicHubKit.Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    rank: Int? = null,
    showCard: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onViewCover: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
) {
    var menu by remember { mutableStateOf(false) }
    val bg = when {
        isCurrent -> HubColors.Selected
        showCard -> HubColors.SurfaceRow
        else -> Color.Transparent
    }
    Row(
        modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (showCard) 3.5.dp else 0.dp)
            .clip(RoundedCornerShape(20.dp)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rank != null) {
            Text(
                rank.toString(),
                color = if (rank <= 3) HubColors.Peach else HubColors.InkSoft,
                fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp),
            )
        }
        Box(contentAlignment = Alignment.Center) {
            HubCover(song.pic, 54.dp, 13.dp)
            if (isCurrent) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)).background(Color.Black.copy(alpha = 0.36f)))
                Icon(
                    if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Pause,
                    contentDescription = "正在播放", tint = Color.White, modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.name, color = if (isCurrent) HubColors.Mint else HubColors.Ink,
                fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                listOf(song.artist, song.album).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                color = if (isCurrent) HubColors.Mint.copy(alpha = 0.78f) else HubColors.InkSoft,
                fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(MusicHubKit.durationText(song.duration), color = HubColors.InkFaint, fontSize = 11.5.sp)
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(38.dp)) {
            Icon(
                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "取消收藏 ${song.name}" else "收藏 ${song.name}",
                tint = if (isFavorite) HubColors.Peach else HubColors.Ink.copy(alpha = 0.86f),
                modifier = Modifier.size(22.dp),
            )
        }
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Rounded.MoreVert, contentDescription = "更多 ${song.name}",
                    tint = HubColors.Ink.copy(alpha = 0.86f), modifier = Modifier.size(22.dp),
                )
            }
            DropdownMenu(
                expanded = menu, onDismissRequest = { menu = false },
                containerColor = HubColors.SurfaceHi, shape = RoundedCornerShape(18.dp),
            ) {
                DropdownMenuItem(text = { Text("播放", color = HubColors.Ink, fontSize = 15.sp) }, onClick = { menu = false; onClick() })
                if (onAddToPlaylist != null) {
                    DropdownMenuItem(
                        text = { Text("加入歌单", color = HubColors.Ink, fontSize = 15.sp) },
                        onClick = { menu = false; onAddToPlaylist() },
                    )
                }
                DropdownMenuItem(text = { Text("下载歌曲", color = HubColors.Ink, fontSize = 15.sp) }, onClick = { menu = false; onDownload() })
                DropdownMenuItem(text = { Text("查看封面", color = HubColors.Ink, fontSize = 15.sp) }, onClick = { menu = false; onViewCover() })
                DropdownMenuItem(
                    text = { Text(if (isFavorite) "取消收藏" else "收藏", color = HubColors.Ink, fontSize = 15.sp) },
                    onClick = { menu = false; onToggleFavorite() },
                )
            }
        }
    }
}

@Composable
internal fun EmptyBadge(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(92.dp).clip(CircleShape).background(HubColors.MintDeep), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = HubColors.Mint, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, color = HubColors.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = HubColors.InkSoft, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
    }
}

/** 首页常驻搜索入口：胶囊形，点击进入搜索页（对齐网易云 / QQ 音乐顶部搜索条）。 */
@Composable
internal fun HubSearchEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp).height(44.dp)
            .clip(RoundedCornerShape(22.dp)).background(HubColors.Surface)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = HubColors.InkSoft, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(MusicHubKit.SEARCH_HINT, color = HubColors.InkFaint, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(HubColors.PillBg).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("搜索", color = HubColors.Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** 首页排行榜小卡（网易云风格三列）：封面叠榜名 + 下方前三首。 */
@Composable
internal fun ChartMiniCard(
    chart: Chart,
    songs: List<MusicHubKit.Song>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))) {
            HubCover(
                songs.firstOrNull()?.pic.orEmpty(), 100.dp, 16.dp,
                fallback = chart.top.copy(alpha = 0.9f), modifier = Modifier.matchParentSize(),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, chart.bottom.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.72f)),
                    ),
                ),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 8.dp, bottom = 9.dp)) {
                Text(
                    chart.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "TOP 3 · 每日更新", color = Color.White.copy(alpha = 0.72f), fontSize = 9.5.sp,
                    maxLines = 1, modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        if (songs.isEmpty()) {
            Text("打开榜单查看歌曲", color = HubColors.InkSoft, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 2.dp))
        } else {
            songs.take(3).forEachIndexed { i, s ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${i + 1}", color = if (i == 0) HubColors.Peach else HubColors.InkSoft,
                        fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(15.dp),
                    )
                    Text(
                        s.name, color = HubColors.Ink, fontSize = 11.5.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun HubMiniPlayer(
    song: MusicHubKit.Song?,
    cover: String,
    playing: Boolean,
    resolving: Boolean,
    progress: Float = 0f,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onQueue: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp)).background(Color(0xFF1B1F1D))
            .clickable(onClick = onClick),
    ) {
        // 顶部细进度条：一眼看到播放进度（对齐主流音乐 App 悬浮迷你条）
        Box(Modifier.fillMaxWidth().height(2.5.dp).background(Color.White.copy(alpha = 0.10f))) {
            Box(
                Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(HubColors.Peach),
            )
        }
        Row(
            Modifier.fillMaxWidth().height(62.dp).padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (song != null) {
                HubCover(cover.ifBlank { song.pic }, 44.dp, 12.dp)
            } else {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(HubColors.BlueMedia), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song?.name ?: "正在准备音乐", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    song?.artist ?: MusicHubKit.PLATFORM_DESC, color = Color(0xFF9AA49E), fontSize = 11.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(HubColors.Peach).clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    resolving -> CircularProgressIndicator(
                        Modifier.size(18.dp), color = Color(0xFF3A1B10), strokeWidth = 2.dp,
                    )
                    playing -> Icon(
                        Icons.Rounded.Pause, contentDescription = MusicHubKit.PAUSE,
                        tint = Color(0xFF3A1B10), modifier = Modifier.size(24.dp),
                    )
                    else -> Icon(
                        Icons.Rounded.PlayArrow, contentDescription = MusicHubKit.PLAY,
                        tint = Color(0xFF3A1B10), modifier = Modifier.size(26.dp),
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Rounded.SkipNext, contentDescription = MusicHubKit.NEXT,
                    tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(24.dp),
                )
            }
            if (onQueue != null) {
                IconButton(onClick = onQueue, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "播放列表",
                        tint = Color.White.copy(alpha = 0.86f), modifier = Modifier.size(23.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 播放页

@Composable
private fun PlayerProgress(fraction: Float, onSeek: (Float) -> Unit) {
    var widthPx by remember { mutableIntStateOf(1) }
    Box(
        Modifier.fillMaxWidth().height(30.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { pos -> onSeek((pos.x / widthPx).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val f = fraction.coerceIn(0f, 1f)
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = Color.White.copy(alpha = 0.20f), size = size, cornerRadius = r)
            val w = size.width * f
            if (w > 0f) drawRoundRect(color = HubColors.Peach, size = Size(w, size.height), cornerRadius = r)
        }
        Box(
            Modifier.offset { IntOffset((widthPx * f - 8f).toInt(), 0) }
                .size(width = 6.dp, height = 20.dp).clip(RoundedCornerShape(3.dp))
                .background(Color(0xFFFFE3D5)),
        )
    }
}

@Composable
private fun PlayerCircleButton(icon: ImageVector, desc: String, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = Color.White.copy(alpha = 0.95f), modifier = Modifier.size(size * 0.50f))
    }
}

/** 播放页底部操作项：图标 + 文字标签 + 可选角标（对齐主流音乐 App 底部功能栏）。 */
@Composable
private fun PlayerDockItem(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    badge: String = "",
    badgeAccent: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                icon, contentDescription = label, tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(23.dp),
            )
            if (badge.isNotBlank()) {
                Box(
                    Modifier.offset(x = 12.dp, y = (-3).dp).clip(RoundedCornerShape(8.dp))
                        .background(if (badgeAccent) HubColors.Peach else Color.White.copy(alpha = 0.26f))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        badge,
                        color = if (badgeAccent) Color(0xFF3A1B10) else Color.White,
                        fontSize = 8.5.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun PlayerMenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, color = Color.White, fontSize = 15.sp) },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(21.dp))
        },
        onClick = onClick,
    )
}

/** 播放页 ↔ 歌词页共享元素：封面、歌名、歌手沿同一条曲线连续移动/缩放。 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun rememberNpShared(
    sharedScope: SharedTransitionScope?,
    animScope: AnimatedVisibilityScope?,
    key: String,
): Modifier {
    if (sharedScope == null || animScope == null) return Modifier
    return with(sharedScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animScope,
            boundsTransform = { _, _ -> tween(460, easing = FastOutSlowInEasing) },
        )
    }
}

@Composable
internal fun MusicPlayerOverlay(
    song: MusicHubKit.Song,
    cover: String,
    brText: String,
    qualityLabel: String,
    sourceLabel: String,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    favorite: Boolean,
    nextTitle: String,
    queueSize: Int,
    shuffle: Boolean,
    repeatOne: Boolean,
    speedText: String,
    sleepLabel: String,
    lyrics: List<MusicHubKit.LrcLine> = emptyList(),
    onCollapse: () -> Unit,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onFavorite: () -> Unit,
    onCover: () -> Unit,
    onDownload: () -> Unit,
    onStop: () -> Unit,
    onLyrics: () -> Unit,
    onKaraoke: () -> Unit,
    onSleepTimer: () -> Unit,
    onSpeed: () -> Unit,
    onQueue: () -> Unit,
    onQuality: () -> Unit,
    onSource: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    sharedScope: SharedTransitionScope? = null,
    animScope: AnimatedVisibilityScope? = null,
) {
    val (base, bmp) = rememberBackdrop(cover.ifBlank { song.pic })
    val top = vivid(base, 1.05f, 0.92f, 0.26f)
    val mid = vivid(base, 1.0f, 0.50f, 0.14f)
    val bottom = vivid(base, 0.92f, 0.20f, 0.06f)
    var menu by remember { mutableStateOf(false) }
    // 左右滑动切歌：跟手位移 + 松手判定上一首 / 下一首
    var dragX by remember { mutableFloatStateOf(0f) }
    val nextAction by rememberUpdatedState(onNext)
    val prevAction by rememberUpdatedState(onPrev)
    val coverShared = rememberNpShared(sharedScope, animScope, "np-cover")
    val titleShared = rememberNpShared(sharedScope, animScope, "np-title")
    val artistShared = rememberNpShared(sharedScope, animScope, "np-artist")
    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    // 播放页歌词预览：当前行 + 下一行（无歌词时回退到「下一首」提示）
    val lyricIdx = lyrics.indexOfLast { it.timeMs <= positionMs }
    val lyricNow = if (lyricIdx >= 0) lyrics[lyricIdx].text else ""
    val lyricNext = lyrics.getOrNull(lyricIdx + 1)?.text.orEmpty()
    val previewMain = lyricNow.ifBlank { lyricNext }
    val previewSub = if (lyricNow.isBlank()) "" else lyricNext

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, mid, bottom)))) {
        if (bmp != null) {
            Image(
                bmp, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.16f),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.06f), Color.Transparent, Color.Black.copy(alpha = 0.26f)),
                ),
            ),
        )
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val coverSize = minOf(maxWidth - 64.dp, maxHeight * 0.35f)
            val density = LocalDensity.current
            val screenW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val thresholdPx = with(density) { 64.dp.toPx() }
            Column(
                Modifier.fillMaxSize().padding(horizontal = 22.dp)
                    .graphicsLayer {
                        translationX = dragX
                        val f = (abs(dragX) / screenW).coerceIn(0f, 1f)
                        alpha = 1f - f * 0.55f
                        rotationZ = (dragX / screenW) * 2.5f
                    }
                    .pointerInput(song.rid) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val x = dragX
                                dragX = 0f
                                if (x <= -thresholdPx) nextAction() else if (x >= thresholdPx) prevAction()
                            },
                            onDragCancel = { dragX = 0f },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                dragX = (dragX + amount).coerceIn(-screenW * 0.4f, screenW * 0.4f)
                            },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth().height(46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onCollapse, modifier = Modifier.size(42.dp).offset(x = (-8).dp)) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown, contentDescription = "收起播放页",
                            tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(30.dp),
                        )
                    }
                    Text(
                        "正在播放", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp,
                        fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    )
                    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(42.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.MoreVert, contentDescription = "更多",
                                tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(24.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = menu, onDismissRequest = { menu = false },
                            containerColor = Color(0xFF1E2321), shape = RoundedCornerShape(18.dp),
                        ) {
                            PlayerMenuItem(Icons.Rounded.Lyrics, "查看歌词") { menu = false; onLyrics() }
                            PlayerMenuItem(Icons.Rounded.Image, "查看封面") { menu = false; onCover() }
                            PlayerMenuItem(
                                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                if (favorite) "取消收藏" else "收藏歌曲",
                            ) { menu = false; onFavorite() }
                            PlayerMenuItem(Icons.Rounded.Download, "下载歌曲") { menu = false; onDownload() }
                            PlayerMenuItem(Icons.Rounded.Tune, "管理音源") { menu = false; onSource() }
                            PlayerMenuItem(Icons.Rounded.StopCircle, "停止播放") { menu = false; onStop() }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Box(Modifier.size(coverSize + 56.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(coverSize + 56.dp).background(
                            Brush.radialGradient(
                                listOf(lightAccent(base, 0.35f).copy(alpha = 0.36f), Color.Transparent),
                            ),
                        ),
                    )
                    Box(
                        Modifier.then(coverShared).size(coverSize).clip(RoundedCornerShape(26.dp))
                            .shadow(18.dp, RoundedCornerShape(26.dp)).clickable(onClick = onLyrics),
                        contentAlignment = Alignment.Center,
                    ) {
                        HubCover(cover.ifBlank { song.pic }, coverSize, 26.dp, fallback = base)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Text(
                            song.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.then(titleShared),
                        )
                    }
                    Box(Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onFavorite), contentAlignment = Alignment.Center) {
                        Icon(
                            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (favorite) "取消收藏" else "收藏歌曲",
                            tint = if (favorite) HubColors.Peach else Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Text(
                            song.artist, color = Color.White.copy(alpha = 0.78f), fontSize = 13.5.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.then(artistShared),
                        )
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onQuality).padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(brText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                PlayerProgress(fraction = fraction, onSeek = onSeek)
                Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                    Text(
                        MusicHubKit.durationText((positionMs / 1000).toInt()),
                        color = Color.White.copy(alpha = 0.72f), fontSize = 11.5.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        MusicHubKit.durationText((durationMs / 1000).toInt()),
                        color = Color.White.copy(alpha = 0.72f), fontSize = 11.5.sp,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onShuffle, modifier = Modifier.size(46.dp)) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = if (shuffle) "随机播放：开启，点击关闭" else "随机播放：关闭，点击开启",
                            tint = if (shuffle) HubColors.Peach else Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(25.dp),
                        )
                    }
                    PlayerCircleButton(Icons.Rounded.SkipPrevious, MusicHubKit.PREV, 54.dp, onPrev)
                    Box(
                        Modifier.size(82.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFFFBB99F), Color(0xFFEE8E75))))
                            .clickable(onClick = onToggle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) MusicHubKit.PAUSE else MusicHubKit.PLAY,
                            tint = Color(0xFF431C12), modifier = Modifier.size(40.dp),
                        )
                    }
                    PlayerCircleButton(Icons.Rounded.SkipNext, MusicHubKit.NEXT, 54.dp, onNext)
                    IconButton(onClick = onRepeat, modifier = Modifier.size(46.dp)) {
                        Icon(
                            if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = if (repeatOne) "单曲循环，点击切换为列表循环" else "列表循环，点击切换为单曲循环",
                            tint = if (repeatOne) HubColors.Peach else Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                // 歌词预览：当前行 + 下一行，点击进入歌词页
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onLyrics)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        previewMain.ifBlank { if (nextTitle.isNotBlank()) "下一首：$nextTitle" else "点击查看歌词" },
                        color = Color.White.copy(alpha = 0.96f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    )
                    if (previewSub.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            previewSub, color = Color.White.copy(alpha = 0.52f), fontSize = 12.5.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (sourceLabel.isNotBlank() || sleepLabel.isNotBlank()) {
                    Text(
                        listOf(
                            if (sourceLabel.isNotBlank()) "音源 $sourceLabel" else "",
                            if (sleepLabel.isNotBlank()) "定时 $sleepLabel 后暂停" else "",
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        color = Color.White.copy(alpha = 0.5f), fontSize = 10.5.sp, maxLines = 1,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    PlayerDockItem(Icons.Rounded.Lyrics, "歌词", Modifier.weight(1f), onClick = onLyrics)
                    PlayerDockItem(Icons.Rounded.Mic, "跟唱", Modifier.weight(1f), onClick = onKaraoke)
                    PlayerDockItem(
                        Icons.Rounded.Bedtime, if (sleepLabel.isBlank()) "定时" else "定时 $sleepLabel",
                        Modifier.weight(1f), onClick = onSleepTimer,
                    )
                    PlayerDockItem(
                        Icons.Rounded.Speed, "倍速", Modifier.weight(1f),
                        badge = if (speedText == "1x") "" else speedText, onClick = onSpeed,
                    )
                    PlayerDockItem(
                        Icons.AutoMirrored.Rounded.QueueMusic, "列表", Modifier.weight(1f),
                        badge = if (queueSize > 0) queueSize.toString() else "",
                        badgeAccent = true, onClick = onQueue,
                    )
                }
            }
        }
    }
}

/** 逐字词条：字符 + 起止时间（毫秒），用于当前行的逐字点亮。 */
private data class LyricChar(val ch: Char, val startMs: Long, val endMs: Long)

private data class TimedLyric(val line: MusicHubKit.LrcLine, val chars: List<LyricChar>)

/** 不发音的字符（空格、标点、括号等）：不占演唱时间，避免高亮在标点处停留。 */
private fun isSilentLyricChar(c: Char): Boolean {
    if (c.isWhitespace()) return true
    return when (c) {
        '，', '。', '、', '；', '：', '？', '！', '…', '—', '–', '～', '·', '•',
        ',', '.', ';', ':', '?', '!', '~', '-', '_', '/', '\\', '|',
        '（', '）', '(', ')', '【', '】', '[', ']', '「', '」', '『', '』',
        '“', '”', '‘', '’', '"', '\'', '《', '》', '〈', '〉', '《', '》', '♪', '♫',
        -> true
        else -> false
    }
}

/**
 * 把歌词行展开成逐字时间轴：
 * - 有 yrc 逐字/逐词时间片时严格按词片时间展开，词片内只对发音字符均分时长，空格/标点瞬时点亮；
 * - 没有逐字时间时按「有效发音字数」在行时长内插值，不再用 420ms/字的硬截断，
 *   行时长以到下一行起点为上限，行尾留有长间奏时按字数封顶避免高亮拖得过慢。
 */
private fun buildTimedLyrics(lyrics: List<MusicHubKit.LrcLine>): List<TimedLyric> =
    lyrics.mapIndexed { index, line ->
        val text = line.text
        val chars = ArrayList<LyricChar>(text.length)
        if (line.words.isNotEmpty()) {
            for (w in line.words) {
                val wStart = w.timeMs
                val wDur = w.durationMs.coerceAtLeast(1L)
                val contentCount = w.text.count { !isSilentLyricChar(it) }
                if (contentCount == 0) {
                    w.text.forEach { chars.add(LyricChar(it, wStart, wStart)) }
                    continue
                }
                val per = (wDur / contentCount).coerceAtLeast(1L)
                var sung = 0
                for (c in w.text) {
                    if (isSilentLyricChar(c)) {
                        chars.add(LyricChar(c, wStart + per * sung, wStart + per * sung))
                        continue
                    }
                    val s = wStart + per * sung
                    val e = if (sung == contentCount - 1) wStart + wDur else s + per
                    chars.add(LyricChar(c, s, e.coerceAtLeast(s + 1)))
                    sung++
                }
            }
        } else if (text.isNotEmpty()) {
            val lineStart = line.timeMs
            var span = line.durationMs
            if (span <= 0L) {
                val next = lyrics.getOrNull(index + 1)?.timeMs
                if (next != null && next > lineStart) span = next - lineStart
            }
            val nEff = text.count { !isSilentLyricChar(it) }
            if (nEff == 0) {
                text.forEach { chars.add(LyricChar(it, lineStart, lineStart)) }
            } else {
                val dur = when {
                    span <= 0L -> nEff * 340L
                    else -> minOf(span, maxOf(nEff * 800L, 1600L))
                }.coerceAtLeast(nEff.toLong())
                val per = (dur / nEff).coerceAtLeast(1L)
                var sung = 0
                text.forEach { c ->
                    if (isSilentLyricChar(c)) {
                        chars.add(LyricChar(c, lineStart + per * sung, lineStart + per * sung))
                    } else {
                        val s = lineStart + per * sung
                        val e = if (sung == nEff - 1) lineStart + dur else s + per
                        chars.add(LyricChar(c, s, e.coerceAtLeast(s + 1)))
                        sung++
                    }
                }
            }
        }
        TimedLyric(line, chars)
    }

@Composable
internal fun MusicLyricsOverlay(
    song: MusicHubKit.Song,
    cover: String,
    lyrics: List<MusicHubKit.LrcLine>,
    loading: Boolean,
    positionMs: Long,
    playing: Boolean,
    karaoke: Boolean,
    onToggleKaraoke: () -> Unit,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onCollapse: () -> Unit,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    sharedScope: SharedTransitionScope? = null,
    animScope: AnimatedVisibilityScope? = null,
) {
    val (base, bmp) = rememberBackdrop(cover.ifBlank { song.pic })
    val coverShared = rememberNpShared(sharedScope, animScope, "np-cover")
    val titleShared = rememberNpShared(sharedScope, animScope, "np-title")
    val artistShared = rememberNpShared(sharedScope, animScope, "np-artist")
    val top = vivid(base, 1.0f, 0.66f, 0.20f)
    val mid = vivid(base, 1.0f, 0.36f, 0.10f)
    val bottom = vivid(base, 0.9f, 0.14f, 0.03f)
    // 逐字点亮需要高频进度：每 33ms 直接读播放器位置，且只让当前行重组，避免整列刷新
    val smoothPos = remember { mutableLongStateOf(positionMs) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        while (true) {
            runCatching { MusicPlaybackCore.mainPlayer().currentPosition }.getOrNull()?.let { p ->
                if (p >= 0L) smoothPos.longValue = p
            }
            delay(33)
        }
    }
    LaunchedEffect(positionMs, playing) {
        if (!playing || abs(positionMs - smoothPos.longValue) > 700L) smoothPos.longValue = positionMs
    }
    val timed = remember(lyrics) { buildTimedLyrics(lyrics) }
    val current by remember(timed) {
        derivedStateOf {
            if (timed.isEmpty()) -1 else timed.indexOfLast { it.line.timeMs <= smoothPos.longValue }
        }
    }
    val durationMs = MusicPlaybackCore.durationMs.longValue
    val frac = if (durationMs > 0) (smoothPos.longValue.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, mid, bottom)))) {
        if (bmp != null) {
            Image(
                bmp, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.18f),
            )
        }
        // 暗色遮罩：压暗背景、提高歌词对比度（对齐主流歌词页）
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.32f), Color.Black.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.52f)),
                ),
            ),
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // 顶部：返回 + 小封面 + 歌名/歌手 + 跟唱模式 + 收藏
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCollapse, modifier = Modifier.size(42.dp)) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown, contentDescription = "返回播放页",
                        tint = Color.White.copy(alpha = 0.94f), modifier = Modifier.size(30.dp),
                    )
                }
                Box(
                    Modifier.then(coverShared).size(42.dp).clip(RoundedCornerShape(11.dp)).clickable(onClick = onCollapse),
                    contentAlignment = Alignment.Center,
                ) {
                    HubCover(cover.ifBlank { song.pic }, 42.dp, 11.dp, fallback = base)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        song.name, color = Color.White, fontSize = 16.5.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.then(titleShared),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        song.artist, color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.then(artistShared),
                    )
                }
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(if (karaoke) HubColors.Peach.copy(alpha = 0.24f) else Color.Transparent)
                        .clickable(onClick = onToggleKaraoke),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Mic, contentDescription = if (karaoke) "退出跟唱模式" else "开启跟唱模式",
                        tint = if (karaoke) HubColors.Peach else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(21.dp),
                    )
                }
                Box(Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onFavorite), contentAlignment = Alignment.Center) {
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (favorite) "取消收藏" else "收藏歌曲",
                        tint = if (favorite) HubColors.Peach else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            if (karaoke) {
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(50))
                        .background(HubColors.Peach.copy(alpha = 0.20f)).padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        "跟唱模式 · 当前行放大 / 逐字高亮 · 点击歌词可跳转", color = HubColors.Peach,
                        fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            // 歌词区域：当前行自动滚动到视觉中心
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val centerPx = with(LocalDensity.current) { (maxHeight * 0.34f).toPx().toInt() }
                val bottomPad = maxHeight * 0.42f
                when {
                    loading && lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White.copy(alpha = 0.7f), strokeWidth = 2.dp)
                            Spacer(Modifier.height(10.dp))
                            Text("正在加载歌词…", color = Color.White.copy(alpha = 0.66f), fontSize = 14.sp)
                        }
                    }
                    lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("暂无歌词", color = Color.White.copy(alpha = 0.66f), fontSize = 14.sp)
                    }
                    else -> {
                        val state = rememberLazyListState()
                        LaunchedEffect(timed.size, karaoke) {
                            // 首次拿到歌词 / 切换模式时直接定位，稍后的 current 变化再用动画滚动
                            if (current >= 0) state.scrollToItem(current, -centerPx)
                        }
                        LaunchedEffect(current, timed.size, karaoke) {
                            if (current >= 0) state.animateScrollToItem(current, -centerPx)
                        }
                        LazyColumn(
                            state = state,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = bottomPad),
                        ) {
                            itemsIndexed(timed) { i, item ->
                                val active = i == current
                                LyricLineRow(
                                    item = item,
                                    active = active,
                                    passed = i < current,
                                    karaoke = karaoke,
                                    posProvider = if (active) ({ smoothPos.longValue }) else null,
                                    onSeek = { onSeekTo(item.line.timeMs) },
                                )
                            }
                        }
                    }
                }
            }
            // 底部：进度条 + 时间 + 播放控制（与主流歌词页一致）
            Column(
                Modifier.fillMaxWidth().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f))),
                ).padding(horizontal = 22.dp).padding(top = 6.dp, bottom = 10.dp),
            ) {
                LyricProgressBar(fraction = frac, onSeek = { f -> if (durationMs > 0) onSeekTo((durationMs * f).toLong()) })
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        MusicHubKit.durationText((smoothPos.longValue / 1000).toInt()),
                        color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        MusicHubKit.durationText((durationMs / 1000).toInt()),
                        color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = MusicHubKit.PREV, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(18.dp))
                    Box(
                        Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.94f)).clickable(onClick = onToggle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) MusicHubKit.PAUSE else MusicHubKit.PLAY,
                            tint = Color(0xFF1A1D1C), modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = MusicHubKit.NEXT, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}

/** 歌词页底部细进度条：点击 / 拖动跳转。 */
@Composable
private fun LyricProgressBar(fraction: Float, onSeek: (Float) -> Unit) {
    var widthPx by remember { mutableIntStateOf(1) }
    Box(
        Modifier.fillMaxWidth().height(24.dp).onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { pos -> onSeek((pos.x / widthPx).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.fillMaxWidth().height(3.dp)) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = Color.White.copy(alpha = 0.22f), size = size, cornerRadius = r)
            val w = size.width * fraction.coerceIn(0f, 1f)
            if (w > 0f) drawRoundRect(color = Color.White.copy(alpha = 0.92f), size = Size(w, size.height), cornerRadius = r)
        }
        Box(
            Modifier.offset { IntOffset((widthPx * fraction.coerceIn(0f, 1f) - 5f).toInt(), 0) }
                .size(10.dp).clip(CircleShape).background(Color.White),
        )
    }
}

/** 单行歌词：当前行按字逐字点亮（未唱半透明、已唱点亮，正在唱的字在两个颜色间平滑过渡）。 */
@Composable
private fun LyricLineRow(
    item: TimedLyric,
    active: Boolean,
    passed: Boolean,
    karaoke: Boolean,
    posProvider: (() -> Long)?,
    onSeek: () -> Unit,
) {
    val fontSize = when {
        karaoke && active -> 36.sp
        karaoke -> 26.sp
        active -> 33.sp
        else -> 25.sp
    }
    val lineHeight = when {
        karaoke && active -> 52.sp
        karaoke -> 38.sp
        active -> 48.sp
        else -> 36.sp
    }
    val lit = if (karaoke) HubColors.Peach else Color.White
    val unlit = Color.White.copy(alpha = 0.44f)
    Box(
        Modifier.fillMaxWidth().clickable(onClick = onSeek)
            .padding(horizontal = 22.dp, vertical = if (active) 16.dp else 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (active && posProvider != null) {
            val pos = posProvider()
            val text = buildAnnotatedString {
                for (c in item.chars) {
                    val color = when {
                        pos <= c.startMs -> unlit
                        pos >= c.endMs -> lit
                        else -> {
                            val f = ((pos - c.startMs).toFloat() / (c.endMs - c.startMs).coerceAtLeast(1L))
                                .coerceIn(0f, 1f)
                            lerp(unlit, lit, f)
                        }
                    }
                    withStyle(SpanStyle(color = color)) { append(c.ch) }
                }
            }
            Text(
                text,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                lineHeight = lineHeight,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(
                item.line.text,
                color = Color.White.copy(alpha = if (passed) 0.30f else 0.56f),
                fontSize = fontSize,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                lineHeight = lineHeight,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---------------------------------------------------------------- 播放列表 / 音源管理 / 封面

@Composable
internal fun QueueSheet(
    queue: List<MusicHubKit.Song>,
    queueIndex: Int,
    cover: String,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val (base, _) = rememberBackdrop(cover)
    val accentTop = vivid(base, 1.05f, 0.78f, 0.32f)
    val accentBottom = vivid(base, 1.0f, 0.44f, 0.16f)
    val rowHeight = 82.dp
    val density = LocalDensity.current
    val currentQueue by rememberUpdatedState(queue)
    val currentOnMove by rememberUpdatedState(onMove)
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(onClick = onDismiss),
        ) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF1B1C1B))
                    .clickable(enabled = true, onClick = {})
                    .navigationBarsPadding().padding(bottom = 10.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.28f)))
                }
                Text(
                    "播放列表 · ${queue.size}", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
                if (queue.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                        Text("播放列表是空的", color = Color(0xFF98A39D), fontSize = 14.sp)
                    }
                } else {
                    Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                        queue.forEachIndexed { index, song ->
                            val active = index == queueIndex
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .then(
                                        if (active) Modifier.background(Brush.horizontalGradient(listOf(accentTop, accentBottom)))
                                        else Modifier,
                                    )
                                    .clickable { onSelect(index); onDismiss() }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    HubCover(song.pic, 46.dp, 12.dp, fallback = if (active) accentBottom else Color(0xFF243029))
                                    if (active) {
                                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f)))
                                        Icon(Icons.Rounded.Equalizer, contentDescription = "正在播放", tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        song.name, color = Color.White,
                                        fontSize = 15.5.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        song.artist,
                                        color = if (active) Color.White.copy(alpha = 0.85f) else Color(0xFF98A39D),
                                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(38.dp)) {
                                    Icon(
                                        Icons.Rounded.Close, contentDescription = "从播放列表移除${song.name}",
                                        tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    Modifier.size(38.dp).pointerInput(Unit) {
                                        val rowPx = with(density) { rowHeight.toPx() }
                                        detectDragGestures(
                                            onDragStart = { dragIndex = index; dragDy = 0f },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                if (dragIndex < 0) return@detectDragGestures
                                                dragDy += amount.y
                                                val shift = (dragDy / rowPx).toInt()
                                                if (shift != 0) {
                                                    val last = (currentQueue.size - 1).coerceAtLeast(0)
                                                    val target = (dragIndex + shift).coerceIn(0, last)
                                                    if (target != dragIndex) {
                                                        currentOnMove(dragIndex, target)
                                                        dragIndex = target
                                                        dragDy -= shift * rowPx
                                                    }
                                                }
                                            },
                                            onDragEnd = { dragIndex = -1; dragDy = 0f },
                                            onDragCancel = { dragIndex = -1; dragDy = 0f },
                                        )
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.DragHandle, contentDescription = "拖动调整${song.name}播放顺序",
                                        tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(22.dp),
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

@Composable
internal fun SourcesPage(
    sourceMode: String,
    quality: String,
    onSource: (String) -> Unit,
    onQuality: (String) -> Unit,
    onBack: () -> Unit,
    lxLabel: String = "",
    onImportLx: () -> Unit = {},
    onClearLx: () -> Unit = {},
    onImportBuiltinLx: (BuiltinLxSource) -> Unit = {},
    mfLabel: String = "",
    onImportMf: () -> Unit = {},
    onClearMf: () -> Unit = {},
    onImportBuiltinMf: (BuiltinMfPlugin) -> Unit = {},
) {
    val sourceRows = buildList {
        add(Triple("auto", "自动选源", "按音质挑源：无损优先 Meting 1，标准 / 高品质优先长青，失败依次降级"))
        add(Triple("m1", "Meting 1", "整首 FLAC · api.qijieya.cn"))
        add(Triple("m2", "Meting 2", "整首 320k · 部分会员曲仅试听会自动跳过"))
        add(Triple("cq", "长青", "128k / 320k 整首 · 175.27.166.236"))
        if (lxLabel.isNotBlank()) {
            add(Triple("lx", "洛雪脚本", "自定义洛雪音源 · 自动模式兜底解析"))
        }
        if (mfLabel.isNotBlank()) {
            add(Triple("mf", "MusicFree 插件", "插件自带搜索 + 播放直链 · 独立音源"))
        }
    }
    val qualityRows = listOf(
        Triple("128k", "标准 128k", "更省流量，适合移动网络"),
        Triple("320k", "高品质 320k", "常用音质，兼顾体积与听感"),
        Triple("flac", "无损 FLAC", "文件较大，优先整首无损源"),
    )
    Column(Modifier.fillMaxSize().background(HubColors.WarmBg).statusBarsPadding()) {
        HubTopBar("音源管理", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(
                "播放音源", color = HubColors.Peach, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp),
            )
            sourceRows.forEach { (code, title, desc) ->
                OptionRow(title = title, desc = desc, selected = sourceMode == code, onClick = { onSource(code) })
                Spacer(Modifier.height(10.dp))
            }
            Text(
                "音质", color = HubColors.Peach, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 10.dp),
            )
            qualityRows.forEach { (code, title, desc) ->
                OptionRow(title = title, desc = desc, selected = quality == code, onClick = { onQuality(code) })
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(HubColors.WarmCard).padding(18.dp),
            ) {
                Text("内置音源", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("搜索、歌词与封面：网易云公开接口", color = HubColors.InkSoft, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    "播放直链由 Meting 与长青解析，全部内置无需额外配置；遇到部分会员曲只给试听片段时会自动跳过并换下一个音源。",
                    color = Color.White.copy(alpha = 0.82f), fontSize = 13.5.sp, lineHeight = 20.sp,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(HubColors.Peach.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text("内置音源", color = HubColors.Peach, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(HubColors.WarmCard).padding(18.dp),
            ) {
                Text("洛雪音源脚本", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (lxLabel.isNotBlank()) {
                    Text("已导入：$lxLabel", color = HubColors.Mint, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "自定义洛雪脚本用于播放直链兜底解析，切换音源或清除后立即生效。",
                        color = Color.White.copy(alpha = 0.82f), fontSize = 13.5.sp, lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LxAction("重新导入", onImportLx, Modifier.weight(1f))
                        LxAction("清除", onClearLx, Modifier.weight(1f))
                    }
                } else {
                    Text(
                        "可导入洛雪（LX Music）音源脚本（.js），用来自定义播放直链解析，作为自动模式的兜底音源。",
                        color = Color.White.copy(alpha = 0.82f), fontSize = 13.5.sp, lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    LxAction("导入洛雪脚本", onImportLx, Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "内置洛雪音源 · 点击一键导入",
                    color = HubColors.Peach, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BuiltinMusicSourceCatalog.lxSources.forEach { src ->
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(HubColors.Mint.copy(alpha = 0.13f))
                                .border(1.dp, HubColors.Mint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { onImportBuiltinLx(src) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(src.name, color = HubColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(HubColors.WarmCard).padding(18.dp),
            ) {
                Text("MusicFree 音源插件", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (mfLabel.isNotBlank()) {
                    Text("已导入：$mfLabel", color = HubColors.Mint, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "插件自带搜索与播放直链，作为独立音源使用：选「MusicFree 插件」后，搜索与播放都走该插件。",
                        color = Color.White.copy(alpha = 0.82f), fontSize = 13.5.sp, lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LxAction("重新导入", onImportMf, Modifier.weight(1f))
                        LxAction("清除", onClearMf, Modifier.weight(1f))
                    }
                } else {
                    Text(
                        "可导入 MusicFree 插件（commonjs module.exports，自带 search / getMediaSource），作为独立音源搜索并播放。",
                        color = Color.White.copy(alpha = 0.82f), fontSize = 13.5.sp, lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    LxAction("导入 MusicFree 插件", onImportMf, Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "内置 MusicFree 插件 · 点击一键导入",
                    color = HubColors.Peach, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BuiltinMusicSourceCatalog.mfPlugins.forEach { src ->
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(HubColors.Mint.copy(alpha = 0.13f))
                                .border(1.dp, HubColors.Mint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { onImportBuiltinMf(src) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(src.name, color = HubColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LxAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(HubColors.Peach)
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color(0xFF1B1410), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OptionRow(title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(if (selected) Color(0xFF2B2521) else HubColors.WarmCard)
            .border(
                if (selected) 1.dp else 0.dp,
                if (selected) HubColors.Peach.copy(alpha = 0.55f) else Color.Transparent,
                RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(desc, color = HubColors.InkSoft, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.width(10.dp))
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = "使用中", tint = HubColors.Peach, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun LxImportDialog(
    title: String = "导入洛雪音源脚本",
    hint: String = "粘贴脚本 URL（http 开头）或直接粘贴 .js 脚本内容",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(HubColors.WarmCard).padding(20.dp),
        ) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(
                hint,
                color = HubColors.InkSoft, fontSize = 13.sp, lineHeight = 18.sp,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF151816))
                    .border(1.dp, HubColors.Peach.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
            ) {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxSize(),
                    placeholder = { Text("https://… 或 /* … */", color = HubColors.InkSoft, fontSize = 13.sp) },
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp, lineHeight = 18.sp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = HubColors.Peach,
                    ),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF232826))
                        .clickable(onClick = onDismiss).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("取消", color = HubColors.InkSoft, fontSize = 15.sp)
                }
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(HubColors.Peach)
                        .clickable { onConfirm(text) }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("导入", color = Color(0xFF1B1410), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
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
            Modifier.fillMaxSize().background(Color(0xF20A0B0B)).clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(300.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF1F2422)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cover.isNotBlank()) {
                        key(cover) { RemoteThumb(cover, Modifier.fillMaxSize()) }
                    } else {
                        Icon(
                            Icons.Rounded.MusicNote, contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(88.dp),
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
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
