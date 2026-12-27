package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
 * 分类：左边一条分类栏、右边直接摊开工具图标网格。
 * 进分类页就能一眼看完全部分类，点左边换组、点图标即开，不用一层层往下钻。
 */
@Composable
fun CategoryScreen(onOpenRoute: (String) -> Unit) {
    val context = LocalContext.current
    // 从工具页返回到 __categories 时组合会重建，用 rememberSaveable 保住选中的分类
    var selected by rememberSaveable { mutableStateOf(ALL_TOOLS) }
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
            // 顶部：标题 + 计数 + 搜索按钮
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WhaleBadge(26.dp, corner = 8.dp)
                        Spacer(Modifier.width(5.dp))
                        Text("分类", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "${groups.size} 个分类 · $toolCount 个工具",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = { searchOpen = true }) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "搜索工具",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            Row(
                Modifier.fillMaxSize().padding(start = 10.dp, end = 12.dp, bottom = 10.dp),
            ) {
                // 左侧分类栏
                LazyColumn(
                    Modifier.width(92.dp).fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item {
                        RailItem(
                            label = "全部",
                            selected = selected == ALL_TOOLS,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = { selected = ALL_TOOLS },
                        )
                    }
                    items(groups) { (group, _) ->
                        RailItem(
                            label = group,
                            selected = selected == group,
                            accent = groupColor(group),
                            onClick = { selected = group },
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                // 右侧工具网格：卡片跟随界面风格（极简细边 / 标准圆角 / 液态玻璃）
                AppCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    corner = 26.dp,
                ) {
                    if (selected == ALL_TOOLS) {
                        AllToolsGrid(
                            groups = groups,
                            favorites = favorites,
                            onOpenRoute = onOpenRoute,
                            onToggleFavorite = { toggleFavorite(it) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        val entries = groups.firstOrNull { it.first == selected }?.second.orEmpty()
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

/** 左侧分类栏的一行：选中时整行铺一层淡主色、文字加粗。 */
@Composable
private fun RailItem(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val bg = if (selected) lerp(scheme.surface, accent, if (dark) 0.26f else 0.14f) else Color.Transparent
    Box(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) accent else scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GroupGrid(
    group: String,
    entries: List<FeatureEntry>,
    favorites: List<String>,
    onOpenRoute: (String) -> Unit,
    onToggleFavorite: (FeatureEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            GroupHeader(title = group, count = entries.size, accent = groupColor(group))
        }
        items(entries, key = { it.route }) { entry ->
            ToolChipCell(
                entry = entry,
                favorited = favorites.contains(entry.route),
                onClick = { onOpenRoute(entry.route) },
                onLongClick = { onToggleFavorite(entry) },
                glyphSize = 54.dp,
                corner = 18.dp,
                labelSize = 12.5.sp,
            )
        }
    }
}

/** 「全部」：按分类分组铺开，每组一个小标题，滑到哪都知道自己在哪一类。 */
@Composable
private fun AllToolsGrid(
    groups: List<Pair<String, List<FeatureEntry>>>,
    favorites: List<String>,
    onOpenRoute: (String) -> Unit,
    onToggleFavorite: (FeatureEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        groups.forEach { (group, entries) ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "header_$group") {
                GroupHeader(title = group, count = entries.size, accent = groupColor(group))
            }
            items(entries, key = { it.route }) { entry ->
                ToolChipCell(
                    entry = entry,
                    favorited = favorites.contains(entry.route),
                    onClick = { onOpenRoute(entry.route) },
                    onLongClick = { onToggleFavorite(entry) },
                    glyphSize = 52.dp,
                    corner = 17.dp,
                    labelSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(title: String, count: Int, accent: Color) {
    Row(
        Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(width = 3.dp, height = 13.dp).clip(RoundedCornerShape(2.dp)).background(accent),
        )
        Spacer(Modifier.width(6.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        Text(
            "$count",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}