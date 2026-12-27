package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.navigation.FeatureCatalog
import com.dafeiyu.toolsapp.navigation.FeatureEntry

private const val ALL_TOOLS = "__all"

/**
 * 分类（Material 3 NavigationRail + 自适应网格）：
 * 左侧一条带图标的分类导航栏，右侧卡片直接摊开当前分类的工具网格。
 * 选中分类由 AppNavHost 提升保存，工作台「分类速览」点进来会直接定位到对应分类。
 */
@Composable
fun CategoryScreen(
    onOpenRoute: (String) -> Unit,
    selectedGroup: String? = null,
    onSelectGroup: (String?) -> Unit = {},
) {
    val context = LocalContext.current
    val selected = selectedGroup ?: ALL_TOOLS
    var favorites by remember { mutableStateOf(ShellPrefs.favorites(context)) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val groups = remember {
        FeatureCatalog.groups.mapNotNull { group ->
            val entries = FeatureCatalog.entries.filter { it.group == group }
            if (entries.isEmpty()) null else group to entries
        }
    }
    val toolCount = FeatureCatalog.entries.size
    val scheme = MaterialTheme.colorScheme

    fun closeSearch() {
        if (searchOpen) keyboard?.hide()
        searchOpen = false
        query = ""
    }

    fun toggleFavorite(entry: FeatureEntry) {
        favoriteAction(context, entry)
        favorites = ShellPrefs.favorites(context)
    }

    SearchFocusEffect(searchOpen, searchFocus, keyboard)
    SearchBackHandler(searchOpen) { closeSearch() }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        if (searchOpen) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(10.dp))
                ShellSearchBar(
                    query = query,
                    active = true,
                    onQueryChange = { query = it },
                    onActivate = {},
                    onClearOrCancel = { closeSearch() },
                    focusRequester = searchFocus,
                    placeholder = "搜索工具名 / 描述 / 分类",
                )
                Spacer(Modifier.height(10.dp))
                SearchResultsPanel(
                    query = query,
                    onQueryChange = { query = it },
                    onOpenRoute = { route ->
                        closeSearch()
                        onOpenRoute(route)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            return@Box
        }

        Column(Modifier.fillMaxSize()) {
            // 顶部：大标题 + 计数 + 圆形搜索按钮
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WhaleBadge(28.dp, corner = 8.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("分类", fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${groups.size} 个分类 · $toolCount 个工具",
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                Surface(
                    onClick = { searchOpen = true },
                    shape = CircleShape,
                    color = scheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "搜索工具",
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxSize().padding(start = 8.dp, end = 12.dp, bottom = 10.dp),
            ) {
                // 左侧分类导航栏（NavigationRail 风格：图标 + 文字，选中铺淡分类色）
                LazyColumn(
                    Modifier.width(96.dp).fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    item(key = "rail_all") {
                        RailItem(
                            label = "全部",
                            icon = Icons.Rounded.Apps,
                            selected = selectedGroup == null,
                            accent = scheme.primary,
                            onClick = { onSelectGroup(null) },
                        )
                    }
                    items(groups, key = { "rail_${it.first}" }) { (group, _) ->
                        RailItem(
                            label = group,
                            icon = groupGlyph(group),
                            selected = selected == group,
                            accent = groupColor(group),
                            onClick = { onSelectGroup(group) },
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                // 右侧工具网格：整张卡片跟随界面风格
                AppCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    corner = 26.dp,
                ) {
                    if (selected == ALL_TOOLS) {
                        key(ALL_TOOLS) {
                            AllToolsGrid(
                                groups = groups,
                                total = toolCount,
                                favorites = favorites,
                                onOpenRoute = onOpenRoute,
                                onToggleFavorite = { toggleFavorite(it) },
                                onSelectGroup = onSelectGroup,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        val entries = groups.firstOrNull { it.first == selected }?.second.orEmpty()
                        key(selected) {
                            GroupGrid(
                                group = selected,
                                entries = entries,
                                favorites = favorites,
                                onOpenRoute = onOpenRoute,
                                onToggleFavorite = { toggleFavorite(it) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 左侧分类导航栏的一行：上方分类图标、下方分类名，选中时整行铺一层淡分类色、图标与文字用分类色。 */
@Composable
private fun RailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val bg = if (selected) lerp(scheme.surface, accent, if (dark) 0.24f else 0.13f) else Color.Transparent
    val fg = if (selected) {
        if (dark) lerp(accent, Color.White, 0.35f) else lerp(accent, Color.Black, 0.12f)
    } else {
        scheme.onSurfaceVariant
    }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 单个分类：大号分类图标 + 名称 + 数量胶囊 + 一句话说明，下面是三列自适应工具网格。 */
@Composable
private fun GroupGrid(
    group: String,
    entries: List<FeatureEntry>,
    favorites: List<String>,
    onOpenRoute: (String) -> Unit,
    onToggleFavorite: (FeatureEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = groupColor(group)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 88.dp),
        modifier = modifier,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "hero_$group") {
            GroupHero(group = group, count = entries.size, accent = accent)
        }
        items(entries, key = { it.route }) { entry ->
            ToolChipCell(
                entry = entry,
                favorited = favorites.contains(entry.route),
                onClick = { onOpenRoute(entry.route) },
                onLongClick = { onToggleFavorite(entry) },
                glyphSize = 56.dp,
                corner = 19.dp,
                labelSize = 12.5.sp,
            )
        }
    }
}

@Composable
private fun GroupHero(group: String, count: Int, accent: Color) {
    val scheme = MaterialTheme.colorScheme
    val blurb = FeatureCatalog.groupBlurb[group].orEmpty()
    Column(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    groupGlyph(group),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(group, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    CountBadge("$count 个工具", accent)
                }
                if (blurb.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        blurb,
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(scheme.outlineVariant.copy(alpha = 0.55f)),
        )
    }
}

/** 「全部」：按分类分组铺开，每组一个小标题（点标题可跳到该分类），滑到哪都知道自己在哪一类。 */
@Composable
private fun AllToolsGrid(
    groups: List<Pair<String, List<FeatureEntry>>>,
    total: Int,
    favorites: List<String>,
    onOpenRoute: (String) -> Unit,
    onToggleFavorite: (FeatureEntry) -> Unit,
    onSelectGroup: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 88.dp),
        modifier = modifier,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "all_header") {
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("全部工具", fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                CountBadge("$total 个", scheme.primary)
                Spacer(Modifier.weight(1f))
                Text(
                    "长按图标可收藏",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                )
            }
        }
        groups.forEach { (group, entries) ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "header_$group") {
                GroupHeader(
                    title = group,
                    count = entries.size,
                    accent = groupColor(group),
                    onClick = { onSelectGroup(group) },
                )
            }
            items(entries, key = { it.route }) { entry ->
                ToolChipCell(
                    entry = entry,
                    favorited = favorites.contains(entry.route),
                    onClick = { onOpenRoute(entry.route) },
                    onLongClick = { onToggleFavorite(entry) },
                    glyphSize = 56.dp,
                    corner = 19.dp,
                    labelSize = 12.5.sp,
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(
    title: String,
    count: Int,
    accent: Color,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick) else Modifier)
            .padding(start = 6.dp, end = 4.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                groupGlyph(title),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
        }
        Spacer(Modifier.width(7.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        Text(
            "$count",
            fontSize = 11.sp,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
