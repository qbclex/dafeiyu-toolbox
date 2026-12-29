package com.dafeiyu.toolsapp.feature.recommend.movie

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dafeiyu.toolsapp.feature.recommend.douban.DoubanKit
import com.dafeiyu.toolsapp.feature.recommend.ui.fetchThumb
import androidx.compose.ui.graphics.lerp
import com.dafeiyu.toolsapp.ui.shell.FishColors
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.settings.moviesources.MovieSource
import com.dafeiyu.toolsapp.feature.settings.moviesources.MovieSourceCatalog
import com.dafeiyu.toolsapp.feature.settings.moviesources.SourceKind
import com.dafeiyu.toolsapp.feature.settings.moviesources.LiveChannel
import com.dafeiyu.toolsapp.feature.settings.moviesources.BuiltinLiveCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 影视中心深色配色（取自暮光工具箱 4.1.2 影视模块）。 */
internal object MovieColors {
    /**
     * 壳层（推荐 / 筛选 / 番剧 / 排行 / 历史 / 搜索 / 影视源）跟随工具箱明暗主题与主色；
     * 播放器（FreeMoviePlayer）使用固定深色的 [PlayerColors]，始终保持深色。
     */
    private var light by mutableStateOf(false)
    val isLight: Boolean get() = light

    fun applyLight(enable: Boolean) {
        if (light != enable) light = enable
    }

    val Bg: Color get() = if (light) Color(0xFFF6F2EA) else Color(0xFF0B0F0C)
    val Panel: Color get() = if (light) Color(0xFFF9F6EF) else Color(0xFF0F1510)
    val Card: Color get() = if (light) Color(0xFFFFFFFF) else Color(0xFF151B16)
    val CardHi: Color get() = if (light) Color(0xFFF3EEE3) else Color(0xFF1A211B)
    val Selected: Color get() = if (light) lerp(FishColors.Accent, Color.White, 0.80f) else Color(0xFF2D4031)
    val SelectedSoft: Color get() = if (light) lerp(FishColors.Accent, Color.White, 0.86f) else Color(0xFF23382C)
    val Green: Color get() = if (light) lerp(FishColors.Accent, Color.White, 0.72f) else Color(0xFF355A40)
    val Mint: Color get() = if (light) lerp(FishColors.Accent, Color.Black, 0.10f) else Color(0xFFA7D0AF)
    val MintBright: Color get() = if (light) lerp(FishColors.Accent, Color.Black, 0.16f) else Color(0xFFC3EECB)
    val MintSoft: Color get() = if (light) lerp(FishColors.Accent, Color.Black, 0.18f) else Color(0xFFAFC5B1)
    val MintDeep: Color get() = if (light) lerp(FishColors.Accent, Color.White, 0.84f) else Color(0xFF23482F)
    val Ink: Color get() = if (light) Color(0xFF1E2422) else Color(0xFFDFE8DD)
    val InkSoft: Color get() = if (light) Color(0xFF5E6862) else Color(0xFFA4ADA4)
    val InkFaint: Color get() = if (light) Color(0xFF8D9691) else Color(0xFF77807A)
    val Stroke: Color get() = if (light) Color(0xFFE5DFD3) else Color(0xFF2A342C)
    val StrokeHi: Color get() = if (light) Color(0xFFD6CFC2) else Color(0xFF424A42)
    /** 开关滑块 / 选中角标上的深色文字（浅色主题改用白色）。 */
    val SwitchThumb: Color get() = if (light) Color.White else Color(0xFF102016)
    val BadgeBg = Color(0xE6253A2D)
    val DangerBg = Color(0xFF3A1B1B)
    val DangerInk = Color(0xFFFFDAD6)
    val DangerAccent = Color(0xFFFFB4AB)
    val Scrim = Color(0x99000000)
}

/** 播放器专用固定深色配色：播放页始终保持深色，不随明暗主题变化。 */
internal object PlayerColors {
    val Bg = Color(0xFF0B0F0C)
    val Panel = Color(0xFF0F1510)
    val Card = Color(0xFF151B16)
    val CardHi = Color(0xFF1A211B)
    val Selected = Color(0xFF2D4031)
    val SelectedSoft = Color(0xFF23382C)
    val Green = Color(0xFF355A40)
    val Mint = Color(0xFFA7D0AF)
    val MintBright = Color(0xFFC3EECB)
    val MintSoft = Color(0xFFAFC5B1)
    val MintDeep = Color(0xFF23482F)
    val Ink = Color(0xFFDFE8DD)
    val InkSoft = Color(0xFFA4ADA4)
    val InkFaint = Color(0xFF77807A)
    val Stroke = Color(0xFF2A342C)
    val StrokeHi = Color(0xFF424A42)
    val BadgeBg = Color(0xE6253A2D)
    val DangerBg = Color(0xFF3A1B1B)
    val DangerInk = Color(0xFFFFDAD6)
    val DangerAccent = Color(0xFFFFB4AB)
    val Scrim = Color(0x99000000)
}

/** 海报：走应用统一的封面缓存，加载中/失败显示深色占位。 */
@Composable
internal fun MoviePoster(
    url: String,
    modifier: Modifier = Modifier,
    corner: Dp = 14.dp,
    fallbackIcon: ImageVector = Icons.Rounded.Movie,
    showFallbackLabel: Boolean = false,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, url) {
        if (url.isNotBlank()) {
            val bmp = withContext(Dispatchers.IO) { runCatching { fetchThumb(context, url) }.getOrNull() }
            if (bmp != null) value = bmp.asImageBitmap()
        }
    }
    Box(
        modifier.clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF202822), Color(0xFF111713)))),
        contentAlignment = Alignment.Center,
    ) {
        val pic = bitmap
        if (pic != null) {
            Image(pic, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(fallbackIcon, contentDescription = null, tint = Color(0xFF44514A), modifier = Modifier.size(30.dp))
                if (showFallbackLabel) {
                    Spacer(Modifier.height(6.dp))
                    Text("No Cover", color = Color(0xFF59655D), fontSize = 11.sp)
                }
            }
        }
    }
}

/** 顶栏：返回 + 大标题 + 右侧操作图标。 */
@Composable
internal fun MovieTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MovieColors.Ink,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            title,
            color = MovieColors.Ink,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = if (onBack != null) 2.dp else 16.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
internal fun MovieTopAction(icon: ImageVector, desc: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = desc, tint = MovieColors.Ink.copy(alpha = 0.88f), modifier = Modifier.size(23.dp))
    }
}

/** 分区标题：20sp 粗体 + 可选右侧操作。 */
@Composable
internal fun MovieSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = MovieColors.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** 三列网格海报卡：2:3 海报 + 右上评分角标 + 底部标题与副标题。 */
@Composable
internal fun MoviePosterCard(
    item: DoubanKit.Item,
    modifier: Modifier = Modifier,
    meta: String? = null,
    showRating: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier.aspectRatio(2f / 3f).clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF111713)).clickable(onClick = onClick),
    ) {
        MoviePoster(item.thumb.ifBlank { item.cover }, Modifier.fillMaxSize(), corner = 14.dp)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to Color.Transparent,
                    0.72f to Color(0xB3070A08),
                    1f to Color(0xF2070A08),
                ),
            ),
        )
        if (showRating && item.rating.isNotBlank()) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(7.dp).clip(RoundedCornerShape(8.dp))
                    .background(MovieColors.BadgeBg).padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(item.rating, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 9.dp, vertical = 9.dp)) {
            Text(
                item.title,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!meta.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    meta,
                    color = Color(0xFFD4D7D8),
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 一行三列海报（不足三张用空白补齐）。 */
@Composable
internal fun MoviePosterRow(
    row: List<DoubanKit.Item>,
    meta: (DoubanKit.Item) -> String? = { null },
    showRating: Boolean = true,
    onClick: (DoubanKit.Item) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        row.forEach { item ->
            MoviePosterCard(item, Modifier.weight(1f), meta = meta(item), showRating = showRating) { onClick(item) }
        }
        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** 首页顶部「主编推荐」横滑大卡（右侧露出下一张卡片边缘）。 */
@Composable
internal fun MovieHeroCarousel(items: List<DoubanKit.Item>, onPick: (DoubanKit.Item) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(items, key = { i, it -> "hero_${it.title}_$i" }) { i, item ->
            Box(
                Modifier.width(292.dp).height(188.dp).clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF14201A)).clickable { onPick(item) },
            ) {
                MoviePoster(item.cover.ifBlank { item.thumb }, Modifier.fillMaxSize(), corner = 22.dp)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.42f to Color(0x33000000),
                            0.72f to Color(0xB3070A08),
                            1f to Color(0xF2070A08),
                        ),
                    ),
                )
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    val badge = when (i % 3) {
                        0 -> "主编推荐"
                        1 -> "今日必看"
                        else -> "口碑佳作"
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Color(0xB31E211C))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(badge, color = Color(0xFFF1ECE4), fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        item.title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = item.genres.replace(" ", " · ").ifBlank { item.subtitle }
                    if (sub.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(sub, color = Color(0xE6FFFFFF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** 首页「观看历史」竖版海报卡：封面 + 底部标题/集数 + 右上进度角标。 */
@Composable
internal fun MovieHistoryCard(entry: WatchEntry, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(MovieColors.Panel).clickable(onClick = onClick)) {
        if (entry.pic.isNotBlank()) {
            MoviePoster(entry.pic, Modifier.fillMaxSize(), corner = 16.dp, fallbackIcon = Icons.Rounded.History)
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(listOf(Color(0xFF27342C), Color(0xFF121814))),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = null,
                        tint = Color(0xFF4B5A51),
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("No Cover", color = Color(0xFF5D6A62), fontSize = 11.sp)
                }
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.5f to Color(0x22000000),
                    0.7f to Color(0xB3070A08),
                    1f to Color(0xF2070A08),
                ),
            ),
        )
        if (entry.positionMs > 0 && entry.durationMs > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(7.dp).clip(RoundedCornerShape(50))
                    .background(Color(0xCC1D2B22)).padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text("${entry.percent}%", color = Color(0xFFCFE8D5), fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 9.dp, vertical = 9.dp)) {
            Text(
                entry.name,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                entry.episode.ifBlank { "已观看" },
                color = Color(0xD9FFFFFF),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 底部四 Tab：推荐 / 筛选 / 番剧 / 排行（选中项带深绿圆角底）。 */
@Composable
internal fun MovieBottomBar(activeTab: Int, onTab: (Int) -> Unit) {
    val tabs = listOf(
        "推荐" to Icons.Rounded.Explore,
        "筛选" to Icons.Rounded.FilterList,
        "番剧" to Icons.Rounded.LiveTv,
        "排行" to Icons.Rounded.BarChart,
    )
    Row(
        Modifier.fillMaxWidth().background(MovieColors.Bg).navigationBarsPadding().height(62.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { i, (label, icon) ->
            val selected = i == activeTab
            val pillColor by animateColorAsState(
                targetValue = if (selected) MovieColors.SelectedSoft else Color.Transparent,
                animationSpec = tween(200), label = "movieTabPill",
            )
            val iconTint by animateColorAsState(
                targetValue = if (selected) MovieColors.Mint else MovieColors.InkSoft,
                animationSpec = tween(200), label = "movieTabIcon",
            )
            val textTint by animateColorAsState(
                targetValue = if (selected) MovieColors.Mint else MovieColors.InkSoft,
                animationSpec = tween(200), label = "movieTabText",
            )
            Column(
                Modifier.weight(1f).clickable { onTab(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.width(54.dp).height(30.dp).clip(RoundedCornerShape(12.dp))
                        .background(pillColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(label, color = textTint, fontSize = 11.sp)
            }
        }
    }
}

/** 悬浮的筛选按钮（筛选 / 番剧 / 排行 页底部居中）。 */
@Composable
internal fun MovieFilterFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(52.dp).clip(CircleShape).background(MovieColors.Green).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.FilterList, contentDescription = "筛选", tint = MovieColors.MintBright, modifier = Modifier.size(23.dp))
    }
}

/** 筛选条件底部弹层：频道 / 类型 / 地区 / 排序 四行胶囊，选中项深绿实底 + 对勾。 */
@Composable
internal fun MovieFilterSheet(
    cat: String,
    type: String,
    region: String,
    sort: Int,
    onCat: (String) -> Unit,
    onType: (String) -> Unit,
    onRegion: (String) -> Unit,
    onSort: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier.fillMaxSize().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        ) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(MovieColors.Panel)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            ) {
                Box(
                    Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally)
                        .width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(MovieColors.StrokeHi),
                )
                Text(
                    "筛选条件",
                    color = MovieColors.Ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp),
                )
                FilterChipRow(DoubanKit.CATS, cat, onCat)
                FilterChipRow(DoubanKit.TYPES, type, onType)
                FilterChipRow(DoubanKit.REGIONS, region, onRegion)
                FilterChipRow(DoubanKit.SORTS, DoubanKit.SORTS.getOrElse(sort) { DoubanKit.SORTS[0] }) { label ->
                    onSort(DoubanKit.SORTS.indexOf(label).coerceAtLeast(0))
                }
            }
        }
    }
}

@Composable
private fun FilterChipRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { label ->
            val sel = label == selected
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.clip(shape)
                    .background(if (sel) MovieColors.Selected else MovieColors.Panel)
                    .then(if (sel) Modifier else Modifier.border(1.dp, MovieColors.StrokeHi, shape))
                    .clickable { onSelect(label) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sel) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MovieColors.MintSoft, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    label,
                    color = if (sel) MovieColors.MintSoft else MovieColors.InkSoft,
                    fontSize = 14.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

// ==================================================================== 观看历史

/** 观看历史条目（按片名去重，记录线路、集数与进度）。 */
data class WatchEntry(
    val name: String,
    val pic: String,
    val sourceName: String,
    val episode: String,
    val positionMs: Long,
    val durationMs: Long,
) {
    val percent: Int
        get() = if (durationMs > 0) ((positionMs * 100) / durationMs).toInt().coerceIn(0, 100) else 0

    val timeText: String get() = "${fmtPlayTime(positionMs)} / ${fmtPlayTime(durationMs)}"
}

internal fun fmtPlayTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/** 观看历史页列表行：封面 + 片名 / 线路 / 集数与进度 / 进度条 / 时间 + 删除。 */
@Composable
internal fun MovieHistoryRow(
    entry: WatchEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp)).background(MovieColors.Card)
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(72.dp).height(100.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF16201A)),
            contentAlignment = Alignment.Center,
        ) {
            if (entry.pic.isNotBlank()) {
                MoviePoster(entry.pic, Modifier.fillMaxSize(), corner = 12.dp, fallbackIcon = Icons.Rounded.History)
            } else {
                Icon(Icons.Rounded.History, contentDescription = null, tint = Color(0xFF425249), modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.name,
                    color = MovieColors.Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "删除记录", tint = MovieColors.InkFaint, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                entry.sourceName.ifBlank { "默认线路" },
                color = MovieColors.InkSoft,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                entry.episode.ifBlank { "正片" } + "  ${entry.percent}%",
                color = MovieColors.InkSoft,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(MovieColors.Stroke),
            ) {
                Box(
                    Modifier.fillMaxWidth((entry.percent / 100f).coerceIn(0f, 1f)).height(3.dp).background(MovieColors.Mint),
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(entry.timeText, color = MovieColors.InkFaint, fontSize = 11.sp)
        }
    }
}

/** 通用空态 / 错误 / 加载。 */
@Composable
internal fun MovieCenterLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MovieColors.Mint, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
    }
}

@Composable
internal fun MovieEmptyBlock(icon: ImageVector, title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 86.dp, start = 30.dp, end = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(MovieColors.CardHi), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = MovieColors.Mint, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = MovieColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = MovieColors.InkSoft, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun MovieErrorBlock(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 86.dp, start = 28.dp, end = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(MovieColors.CardHi), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MovieColors.InkSoft, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(message, color = MovieColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.clip(RoundedCornerShape(18.dp)).background(MovieColors.MintDeep)
                .clickable(onClick = onRetry).padding(horizontal = 22.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MovieColors.MintBright, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("重试", color = MovieColors.MintBright, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
internal fun MovieHistoryPage(
    entries: List<WatchEntry>,
    onBack: () -> Unit,
    onOpen: (WatchEntry) -> Unit,
    onDelete: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(MovieColors.Bg)) {
        MovieTopBar(title = "观看历史", onBack = onBack)
        if (entries.isEmpty()) {
            MovieEmptyBlock(Icons.Rounded.History, "还没有观看记录", "播放过的影片会出现在这里，方便继续观看")
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp)) {
                items(entries, key = { it.name }) { entry ->
                    MovieHistoryRow(entry, onClick = { onOpen(entry) }, onDelete = { onDelete(entry.name) })
                }
            }
        }
    }
}

// ==================================================================== 搜索

/** 搜索结果行：海报 + 片名 / 年份·地区·类型 / 备注 / 线路与集数。 */
@Composable
internal fun MovieSearchRow(
    movie: FreeMovieKit.Movie,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sourceLabel: String = "",
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(68.dp).height(96.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF16201A)),
            contentAlignment = Alignment.Center,
        ) {
            if (movie.pic.isNotBlank()) {
                MoviePoster(movie.pic, Modifier.fillMaxSize(), corner = 12.dp)
            } else {
                Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color(0xFF44514A), modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                movie.name,
                color = MovieColors.Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                sourceLabel.ifBlank { movie.variants.joinToString(" / ") { it.sourceName } },
                color = MovieColors.InkSoft,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                movie.remarks.takeIf { it.isNotBlank() },
                listOf(movie.year, movie.area, movie.typeName).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotBlank() },
            ).joinToString("  ")
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(meta, color = MovieColors.InkFaint, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            Text("共 ${movie.episodeCount} 集", color = MovieColors.InkFaint, fontSize = 11.sp)
        }
    }
}

@Composable
private fun KeywordChipRow(keywords: List<String>, onPick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        keywords.forEach { kw ->
            Text(
                kw,
                color = MovieColors.InkSoft,
                fontSize = 13.sp,
                maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(MovieColors.Card)
                    .clickable { onPick(kw) }.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** 搜索页：顶栏返回 + 输入框（清空 / 搜索）；结果列表 / 搜索历史与热门词 / 空态。 */
@Composable
internal fun MovieSearchPage(
    input: String,
    onInput: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    searching: Boolean,
    finished: Boolean,
    movies: List<FreeMovieKit.Movie>,
    bySource: Map<String, List<FreeMovieKit.Movie>> = emptyMap(),
    selectedSource: String = "",
    onSelectSource: (String) -> Unit = {},
    scanned: Int,
    totalSources: Int,
    recent: List<String>,
    hot: List<String>,
    onPickKeyword: (String) -> Unit,
    onClearRecent: () -> Unit,
    onPickMovie: (FreeMovieKit.Movie) -> Unit,
) {
    val showResults = searching || finished
    Column(Modifier.fillMaxSize().background(MovieColors.Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(58.dp).padding(start = 4.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MovieColors.Ink,
                    modifier = Modifier.size(24.dp),
                )
            }
            Row(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(MovieColors.Card)
                    .padding(start = 16.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (input.isEmpty()) {
                        Text("输入影片名/演员名进行搜索", color = MovieColors.InkFaint, fontSize = 14.sp, maxLines = 1)
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = onInput,
                        singleLine = true,
                        textStyle = TextStyle(color = MovieColors.Ink, fontSize = 15.sp),
                        cursorBrush = SolidColor(MovieColors.Mint),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (input.isNotEmpty()) {
                    IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "清空", tint = MovieColors.InkSoft, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onSubmit, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索", tint = MovieColors.Ink, modifier = Modifier.size(22.dp))
                }
            }
        }
        when {
            showResults -> {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (searching) {
                        CircularProgressIndicator(Modifier.size(13.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        when {
                            searching -> "正在搜索…已扫描 $scanned/$totalSources 个源，找到 ${movies.size} 部"
                            movies.isEmpty() -> FreeMovieKit.EMPTY
                            else -> "共 ${movies.size} 部 · 点击即播，支持多线路切换"
                        },
                        color = MovieColors.InkSoft,
                        fontSize = 12.sp,
                    )
                }
                if (finished && movies.isEmpty()) {
                    MovieEmptyBlock(Icons.Rounded.Search, FreeMovieKit.EMPTY, "换个片名或减少关键词再试")
                } else if (bySource.isNotEmpty()) {
                    // 左侧来源切换栏 + 右侧该来源的搜索结果（对照暮光影视搜索页）
                    val active = if (selectedSource in bySource) selectedSource else bySource.keys.first()
                    Row(Modifier.fillMaxSize()) {
                        LazyColumn(
                            Modifier.width(112.dp).background(Color(0xFF101412)),
                            contentPadding = PaddingValues(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(bySource.keys.toList(), key = { "src_$it" }) { name ->
                                val selected = name == active
                                Box(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) MovieColors.MintDeep else MovieColors.Card)
                                        .clickable { onSelectSource(name) }
                                        .padding(start = 10.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                                ) {
                                    Text(
                                        name,
                                        color = if (selected) MovieColors.MintBright else MovieColors.InkSoft,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 26.dp),
                                    )
                                    Box(
                                        Modifier.align(Alignment.TopEnd).padding(top = 2.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) MovieColors.Mint else MovieColors.CardHi)
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            bySource[name].orEmpty().size.toString(),
                                            color = if (selected) MovieColors.SwitchThumb else MovieColors.InkSoft,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                        }
                        LazyColumn(
                            Modifier.weight(1f).fillMaxSize(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
                        ) {
                            items(bySource[active].orEmpty(), key = { "${active}_${it.name}" }) { movie ->
                                MovieSearchRow(movie, sourceLabel = active, onClick = { onPickMovie(movie) })
                            }
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp)) {
                        items(movies, key = { it.name }) { movie ->
                            MovieSearchRow(movie, onClick = { onPickMovie(movie) })
                        }
                    }
                }
            }
            input.isNotBlank() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MovieColors.InkFaint.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp),
                )
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (recent.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("搜索历史", color = MovieColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            "清空",
                            color = MovieColors.InkSoft,
                            fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClearRecent)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    KeywordChipRow(recent, onPickKeyword)
                }
                Text(
                    "热门搜索",
                    color = MovieColors.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 18.dp, top = 16.dp, bottom = 8.dp),
                )
                KeywordChipRow(hot, onPickKeyword)
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

// ==================================================================== 影视源管理

@Composable
private fun MovieSourceRow(source: MovieSource, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MovieColors.Card)
                .clickable { onChecked(!checked) }.padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(MovieColors.MintDeep), contentAlignment = Alignment.Center) {
                Icon(
                    if (source.kind == SourceKind.WEBSITE) Icons.Rounded.Movie else Icons.Rounded.LiveTv,
                    contentDescription = null,
                    tint = MovieColors.Mint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    source.name,
                    color = MovieColors.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (source.summary.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        source.summary,
                        color = MovieColors.InkSoft,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onChecked,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MovieColors.SwitchThumb,
                    checkedTrackColor = MovieColors.Mint,
                    checkedBorderColor = MovieColors.Mint,
                    uncheckedThumbColor = MovieColors.InkSoft,
                    uncheckedTrackColor = MovieColors.CardHi,
                    uncheckedBorderColor = MovieColors.StrokeHi,
                ),
            )
        }
    }
}

private fun LazyListScope.movieSourceGroup(
    title: String,
    sources: List<MovieSource>,
    enabledIds: Set<String>,
    onToggle: (String, Boolean) -> Unit,
) {
    item(key = "group_$title") {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = MovieColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(sources.size.toString(), color = MovieColors.InkSoft, fontSize = 13.sp)
        }
    }
    items(sources, key = { "src_${it.id}" }) { source ->
        MovieSourceRow(source, source.id in enabledIds) { on -> onToggle(source.id, on) }
    }
}

/** 影视源管理页：启用统计卡 + 全部关闭/全部开启 + 影视网站 / 资源站开关列表。 */
@Composable
internal fun MovieSourcesPage(
    enabledIds: Set<String>,
    userSources: List<MovieSource> = emptyList(),
    importing: Boolean = false,
    liveChannels: List<LiveChannel> = emptyList(),
    importingLive: Boolean = false,
    onToggle: (String, Boolean) -> Unit,
    onSetAll: (Boolean) -> Unit,
    onImportTvBox: (String) -> Unit,
    onRemoveUserSource: (String) -> Unit,
    onImportLive: (String) -> Unit,
    onImportLiveList: (String, String) -> Unit,
    onRemoveLive: (String) -> Unit,
    onPlayLive: (LiveChannel) -> Unit,
    onBack: () -> Unit,
) {
    var tvBoxUrl by remember { mutableStateOf("") }
    var liveUrl by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(MovieColors.Bg)) {
        MovieTopBar(title = "影视源管理", onBack = onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 30.dp)) {
            item(key = "summary") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF25392B), Color(0xFF182219))))
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(Color(0x55A7D0AF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = Color(0xFFC3EECB), modifier = Modifier.size(38.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("选择搜索源", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "已启用 ${enabledIds.size} / ${MovieSourceCatalog.all.size} 个源。关闭的源不会出现在影视搜索结果中。",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "全部关闭",
                            color = MovieColors.InkSoft,
                            fontSize = 14.sp,
                            modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { onSetAll(false) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "全部开启",
                            color = MovieColors.MintBright,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(MovieColors.MintDeep)
                                .clickable { onSetAll(true) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            item(key = "import") {
                TvBoxImportCard(tvBoxUrl, importing, { tvBoxUrl = it }, { onImportTvBox(tvBoxUrl) })
            }
            item(key = "import_live") {
                LiveImportCard(liveUrl, importingLive, { liveUrl = it }, { onImportLive(liveUrl) })
            }
            item(key = "builtin_live") {
                BuiltinLiveSection(importingLive, onImportLiveList)
            }
            if (userSources.isNotEmpty()) {
                item(key = "user_group") {
                    Text(
                        "已导入源",
                        color = MovieColors.Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                    )
                }
                items(userSources, key = { "user_${it.id}" }) { s ->
                    UserMovieSourceRow(s) { onRemoveUserSource(s.id) }
                }
            }
            if (liveChannels.isNotEmpty()) {
                item(key = "live_group") {
                    Text(
                        "直播频道",
                        color = MovieColors.Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                    )
                }
                items(liveChannels, key = { "live_${it.url}" }) { c ->
                    LiveChannelRow(c, onPlay = { onPlayLive(c) }, onRemove = { onRemoveLive(c.url) })
                }
            }
            movieSourceGroup("影视网站", MovieSourceCatalog.websites, enabledIds, onToggle)
            movieSourceGroup("资源站", MovieSourceCatalog.apis, enabledIds, onToggle)
        }
    }
}

@Composable
private fun TvBoxImportCard(
    url: String,
    importing: Boolean,
    onUrlChange: (String) -> Unit,
    onImport: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp)).background(MovieColors.Card).padding(14.dp),
    ) {
        Text("导入 TVBox / 影视仓接口", color = MovieColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("粘贴多仓接口地址，自动解析其中的 MacCMS 影视源", color = MovieColors.InkSoft, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        BasicTextField(
            value = url,
            onValueChange = onUrlChange,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MovieColors.CardHi)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            textStyle = TextStyle(color = MovieColors.Ink, fontSize = 13.sp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            decorationBox = { inner ->
                if (url.isEmpty()) {
                    Text("https://…/xxx.json", color = MovieColors.InkSoft, fontSize = 13.sp)
                }
                inner()
            },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "精选仓（国内镜像）" to "https://fastly.jsdelivr.net/gh/jifeng250/tvbox-sources@main/tvbox.json",
            ).forEach { (label, preset) ->
                Text(
                    label,
                    color = MovieColors.InkSoft,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(MovieColors.CardHi)
                        .clickable { onUrlChange(preset) }.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (importing) "解析中…" else "导入",
                color = MovieColors.MintBright,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(MovieColors.MintDeep)
                    .clickable(enabled = !importing) { onImport() }.padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun UserMovieSourceRow(source: MovieSource, onRemove: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MovieColors.Card)
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(MovieColors.MintDeep), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = MovieColors.Mint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    source.name,
                    color = MovieColors.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (source.summary.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        source.summary,
                        color = MovieColors.InkSoft,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Delete, contentDescription = "删除", tint = MovieColors.InkSoft, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun LiveImportCard(
    url: String,
    importing: Boolean,
    onUrlChange: (String) -> Unit,
    onImport: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp)).background(MovieColors.Card).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Tv, contentDescription = null, tint = MovieColors.Mint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("导入直播源", color = MovieColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text("粘贴 TVBox 接口地址，自动解析其中的 lives 直播频道（m3u / m3u8 / txt）", color = MovieColors.InkSoft, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        BasicTextField(
            value = url,
            onValueChange = onUrlChange,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MovieColors.CardHi)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            textStyle = TextStyle(color = MovieColors.Ink, fontSize = 13.sp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            decorationBox = { inner ->
                if (url.isEmpty()) {
                    Text("https://…/api.json（含 lives 直播源）", color = MovieColors.InkSoft, fontSize = 13.sp)
                }
                inner()
            },
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "欧歌直播（gitee）" to "https://gitee.com/ouguoqiang/tvbox/raw/master/api.json",
                "高天流云（国内镜像）" to "https://fastly.jsdelivr.net/gh/gaotianliuyun/gao@master/js.json",
            ).forEach { (label, preset) ->
                Text(
                    label,
                    color = MovieColors.InkSoft,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(MovieColors.CardHi)
                        .clickable { onUrlChange(preset) }.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (importing) "解析中…" else "导入",
                color = MovieColors.MintBright,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(MovieColors.MintDeep)
                    .clickable(enabled = !importing) { onImport() }.padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun BuiltinLiveSection(importing: Boolean, onImport: (String, String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp)).background(MovieColors.Card).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = MovieColors.Mint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("内置直播源", color = MovieColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text("来自华缘社影视聚合，实测可达的频道列表，点击一键加载", color = MovieColors.InkSoft, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        BuiltinLiveCatalog.all.groupBy { it.group }.forEach { (group, sources) ->
            Text(
                group,
                color = MovieColors.InkSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sources.forEach { s ->
                    Text(
                        s.name,
                        color = MovieColors.Ink,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(MovieColors.CardHi)
                            .clickable(enabled = !importing) { onImport(s.url, s.name) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveChannelRow(channel: LiveChannel, onPlay: () -> Unit, onRemove: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MovieColors.Card)
                .clickable(onClick = onPlay).padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(MovieColors.MintDeep), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Tv, contentDescription = null, tint = MovieColors.Mint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    channel.name,
                    color = MovieColors.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "点击播放直播",
                    color = MovieColors.InkSoft,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Delete, contentDescription = "删除", tint = MovieColors.InkSoft, modifier = Modifier.size(20.dp))
            }
        }
    }
}








