package com.dafeiyu.toolsapp.ui.shell

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.navigation.FeatureCatalog
import com.dafeiyu.toolsapp.navigation.FeatureEntry
import kotlinx.coroutines.delay

private val resultColors = listOf(
    FishColors.Blue, FishColors.Orange, FishColors.Green, FishColors.Red,
    Color(0xFF7C6BD6), Color(0xFF3C9AA8), Color(0xFFC98A3C), Color(0xFFB05D82),
)

private fun groupColor(group: String): Color =
    resultColors[FeatureCatalog.groups.indexOf(group).mod(resultColors.size)]

@Composable
fun WorkbenchScreen(
    onOpenRoute: (String) -> Unit,
    onOpenCategories: () -> Unit,
) {
    val context = LocalContext.current
    var favorites by remember { mutableStateOf(ShellPrefs.favorites(context)) }
    val toolCount = FeatureCatalog.entries.size
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun closeSearch() {
        if (searchOpen) keyboard?.hide()
        searchOpen = false
        query = ""
    }

    fun toggleFavorite(route: String) {
        val entry = FeatureCatalog.byRoute[route]
        val title = entry?.title ?: route
        val added = ShellPrefs.toggleFavorite(context, route)
        favorites = ShellPrefs.favorites(context)
        if (added) Feedback.done(context) else Feedback.tap(context)
        Toast.makeText(
            context,
            if (added) "已收藏：$title" else "已取消收藏：$title",
            Toast.LENGTH_SHORT,
        ).show()
    }

    // 搜索框就是胶囊本身：开启后原地聚焦并弹键盘，不再出现第二个输入框
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            searchFocus.requestFocus()
            keyboard?.show()
        }
    }

    BackHandler(enabled = searchOpen) { closeSearch() }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(10.dp))
            HeroCard(
                toolCount = toolCount,
                query = query,
                onQueryChange = { query = it },
                searchActive = searchOpen,
                onSearch = { searchOpen = true },
                onClearOrCancel = { closeSearch() },
                focusRequester = searchFocus,
            )

            Box(Modifier.weight(1f)) {
                if (searchOpen) {
                    // 结果卡紧贴胶囊下沿展开，一直铺到键盘上沿，不再是「一小块 + 一大片空白」
                    SearchResultsCard(
                        query = query,
                        onQueryChange = { query = it },
                        onOpenRoute = { route ->
                            closeSearch()
                            onOpenRoute(route)
                        },
                        modifier = Modifier.fillMaxSize().padding(top = 10.dp),
                    )
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(12.dp))
                    FavoritesCard(
                        favorites = favorites,
                        onOpenRoute = onOpenRoute,
                        onOpenCategories = onOpenCategories,
                        onToggle = { route -> toggleFavorite(route) },
                    )

                    Spacer(Modifier.height(22.dp))
                    SectionHeader("为你推荐", "全部分类", onOpenCategories)
                    Spacer(Modifier.height(10.dp))
                    FeatureMainCard(
                        route = "AggregatedWallpaper",
                        title = "壁纸",
                        subtitle = "全网 24 个来源 · 瀑布流混排",
                        cta = "去逛逛",
                        color = FishColors.Blue,
                        onClick = { onOpenRoute("AggregatedWallpaper") },
                        onLongClick = { toggleFavorite("AggregatedWallpaper") },
                        favorited = favorites.contains("AggregatedWallpaper"),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeatureHalfCard(
                            route = "Media",
                            title = "影视",
                            subtitle = "电影剧集 · 直接在应用里看",
                            color = FishColors.Red,
                            onClick = { onOpenRoute("Media") },
                            onLongClick = { toggleFavorite("Media") },
                            favorited = favorites.contains("Media"),
                            modifier = Modifier.weight(1f),
                        )
                        FeatureHalfCard(
                            route = "MusicHub",
                            title = "音乐",
                            subtitle = "热歌榜单 · 三档音质",
                            color = FishColors.Green,
                            onClick = { onOpenRoute("MusicHub") },
                            onLongClick = { toggleFavorite("MusicHub") },
                            favorited = favorites.contains("MusicHub"),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniBadgeTile(
                            "AiHotNews", "AI 热点", FishColors.Blue,
                            { onOpenRoute("AiHotNews") },
                            Modifier.weight(1f),
                            onLongClick = { toggleFavorite("AiHotNews") },
                            favorited = favorites.contains("AiHotNews"),
                        )
                        MiniBadgeTile(
                            "DailyEnglish", "每日英语", FishColors.Orange,
                            { onOpenRoute("DailyEnglish") },
                            Modifier.weight(1f),
                            onLongClick = { toggleFavorite("DailyEnglish") },
                            favorited = favorites.contains("DailyEnglish"),
                        )
                        MiniBadgeTile(
                            "HistoryToday", "历史今天", FishColors.Red,
                            { onOpenRoute("HistoryToday") },
                            Modifier.weight(1f),
                            onLongClick = { toggleFavorite("HistoryToday") },
                            favorited = favorites.contains("HistoryToday"),
                        )
                        MiniBadgeTile(
                            "AiModelRanking", "AI 排行", FishColors.Green,
                            { onOpenRoute("AiModelRanking") },
                            Modifier.weight(1f),
                            onLongClick = { toggleFavorite("AiModelRanking") },
                            favorited = favorites.contains("AiModelRanking"),
                        )
                    }

                    // 学习与阅读：首页也直接露出来，不用再进「全部工具」翻
                    Spacer(Modifier.height(22.dp))
                    SectionHeader("学习与阅读", "全部分类", onOpenCategories)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeatureHalfCard(
                            route = "Novel",
                            title = "小说阅读",
                            subtitle = "热门推荐 · 多源搜索",
                            color = FishColors.SeaDeep,
                            onClick = { onOpenRoute("Novel") },
                            onLongClick = { toggleFavorite("Novel") },
                            favorited = favorites.contains("Novel"),
                            modifier = Modifier.weight(1f),
                        )
                        FeatureHalfCard(
                            route = "FocusStudy",
                            title = "专注时刻",
                            subtitle = "正计时 · 番茄倒计时",
                            color = FishColors.Blue,
                            onClick = { onOpenRoute("FocusStudy") },
                            onLongClick = { toggleFavorite("FocusStudy") },
                            favorited = favorites.contains("FocusStudy"),
                            modifier = Modifier.weight(1f),
                        )
                        FeatureHalfCard(
                            route = "WordBook",
                            title = "单词",
                            subtitle = "12 本词库 · 离线背词",
                            color = FishColors.Green,
                            onClick = { onOpenRoute("WordBook") },
                            onLongClick = { toggleFavorite("WordBook") },
                            favorited = favorites.contains("WordBook"),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(3) { index ->
                            Box(
                                Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(if (index == 1) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (index == 1) FishColors.SeaDeep else FishColors.SeaDeep.copy(alpha = 0.35f)),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    WaveBanner()
                    Text(
                        "共 $toolCount 个工具 · 大肥鱼出品",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                }
                }
            }
        }
    }
}

@Composable
private fun SearchResultsCard(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("function_search", Context.MODE_PRIVATE) }
    val tableTint = ShellPrefs.tableTint(context)
    val fills = tableFills(tableTint)
    var recent by remember {
        mutableStateOf(prefs.getString("recent", "").orEmpty().split('\n').filter { it.isNotBlank() })
    }

    val results = remember(query) {
        if (query.isBlank()) FeatureCatalog.entries
        else FeatureCatalog.entries.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true) ||
                it.route.contains(query, ignoreCase = true) ||
                it.group.contains(query, ignoreCase = true)
        }
    }
    val shown = results.take(120)

    fun commitRecent(q: String) {
        if (q.isBlank()) return
        val list = (listOf(q) + recent.filter { it != q }).take(8)
        recent = list
        prefs.edit().putString("recent", list.joinToString("\n")).apply()
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(0.8.dp, fills.line),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 表头：主色薄压的一档底色，和表身的分隔线一起把整块读成一张表
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(fills.header)
                    .padding(start = 16.dp, end = 14.dp, top = 11.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (query.isBlank()) "工具" else "搜索结果",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = FishColors.Blue.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        results.size.toString(),
                        fontSize = 10.sp,
                        color = FishColors.Blue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (results.size > shown.size) {
                    Text(
                        "仅显示前 ${shown.size} 项",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    "分类",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(70.dp),
                    textAlign = TextAlign.End,
                )
            }
            HorizontalDivider(color = fills.line, thickness = 0.6.dp)
            LazyColumn(Modifier.fillMaxSize()) {
                if (query.isBlank() && recent.isNotEmpty()) {
                    item {
                        Text(
                            "最近搜索",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 6.dp),
                        )
                    }
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            recent.take(5).forEach { term ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.clickable {
                                        Feedback.tap(context)
                                        onQueryChange(term)
                                    },
                                ) {
                                    Text(
                                        term,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (shown.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedWhale(size = 64.dp, phasePeriod = 3600)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "没有找到「$query」，换个关键词试试",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                itemsIndexed(shown) { index, entry ->
                    TableRow(
                        index = index,
                        fills = fills,
                        isLast = index == shown.lastIndex,
                    ) {
                        SearchResultRow(entry, fills) {
                            commitRecent(query)
                            Feedback.done(context)
                            onOpenRoute(entry.route)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 表格行：整行铺满、方角，隔行一档淡底，行尾一根细线。
 * 不再做成圆角小卡——那样隔行底色看不出来，整列也不像一张表。
 */
@Composable
private fun TableRow(
    index: Int,
    fills: TableFills,
    isLast: Boolean,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        if (index < 14) delay(60L + index * 18L)
        visible = true
    }
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "rowAlpha")
    val offsetY by animateFloatAsState(
        if (visible) 0f else with(density) { (-6).dp.toPx() },
        label = "rowOffset",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha; translationY = offsetY }
            .background(if (index % 2 == 1) fills.stripe ?: Color.Transparent else Color.Transparent),
    ) {
        content()
        if (!isLast) {
            Box(Modifier.fillMaxWidth().height(0.6.dp).background(fills.line))
        }
    }
}

/** 一行两列：左边图形 + 名称/描述，右边分类；中间一根竖向网格线。 */
@Composable
private fun SearchResultRow(entry: FeatureEntry, fills: TableFills, onClick: () -> Unit) {
    val color = groupColor(entry.group)
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolGlyph(
                route = entry.route,
                group = entry.group,
                color = color,
                size = 32.dp,
                corner = 11.dp,
                title = entry.title,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    entry.description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Box(Modifier.width(0.6.dp).fillMaxHeight().background(fills.column))
        Box(Modifier.width(70.dp).padding(end = 14.dp), contentAlignment = Alignment.CenterEnd) {
            Text(
                entry.group,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.End,
            )
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesCard(
    favorites: List<String>,
    onOpenRoute: (String) -> Unit,
    onOpenCategories: () -> Unit,
    onToggle: (String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (favorites.isEmpty()) {
                Text("🐟  我的收藏还在空着", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(
                    "长按任意工具磁贴即可收藏，收藏后会出现在这里最显眼的位置",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "去逛逛分类  →",
                    color = FishColors.Orange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onOpenCategories),
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("我的收藏", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "长按可增删",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                favorites.chunked(2).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { route ->
                            FavoriteMiniTile(
                                route = route,
                                onClick = { onOpenRoute(route) },
                                onLongClick = { onToggle(route) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteMiniTile(
    route: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = FeatureCatalog.byRoute[route]
    val title = entry?.title ?: route
    val color = groupColor(entry?.group ?: "")
    val shape = RoundedCornerShape(18.dp)
    val wash = lerp(MaterialTheme.colorScheme.surface, color, 0.06f)
    Surface(
        color = wash,
        shape = shape,
        modifier = modifier
            .height(66.dp)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolGlyph(
                route = route,
                group = entry?.group,
                color = color,
                size = 36.dp,
                corner = 12.dp,
                title = title,
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    entry?.group ?: "工具",
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(
                Icons.Rounded.Star,
                contentDescription = "已收藏",
                tint = Color(0xFFF0A93C),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}
