package com.dafeiyu.toolsapp.ui.shell

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.navigation.FeatureCatalog
import com.dafeiyu.toolsapp.navigation.FeatureEntry

private val categoryColors = listOf(
    FishColors.Blue, FishColors.Orange, FishColors.Green, FishColors.Red,
    Color(0xFF7C6BD6), Color(0xFF3C9AA8), Color(0xFFC98A3C), Color(0xFFB05D82),
)

private const val ALL_TOOLS = "__all"

private fun groupColor(group: String): Color =
    categoryColors[FeatureCatalog.groups.indexOf(group).mod(categoryColors.size)]

/**
 * 分类：先给一层紧凑索引（25 行，一屏能看到七八个分类），
 * 点进去是两列磁贴。索引行和磁贴都带功能图标，跟着设置换样式。
 */
@Composable
fun CategoryScreen(onOpenRoute: (String) -> Unit) {
    // 用 rememberSaveable：从工具页返回到 __categories 时，composable 会重新组合，
    // 普通 remember 会丢掉选中的分类，导致直接退回总分类页；这里让状态随返回栈恢复。
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = selected != null) { selected = null }
    val groups = remember {
        FeatureCatalog.groups.mapNotNull { group ->
            val items = FeatureCatalog.entries.filter { it.group == group }
            if (items.isEmpty()) null else group to items
        }
    }
    val forward = selected != null
    AnimatedContent(
        targetState = selected,
        transitionSpec = {
            val slide = tween<androidx.compose.ui.unit.IntOffset>(230, easing = FastOutSlowInEasing)
            val appear = tween<Float>(190, easing = FastOutSlowInEasing)
            val disappear = tween<Float>(150)
            if (forward) {
                (slideInHorizontally(initialOffsetX = { it / 18 }, animationSpec = slide) + fadeIn(appear)) togetherWith
                    (slideOutHorizontally(targetOffsetX = { -it / 22 }, animationSpec = slide) + fadeOut(disappear))
            } else {
                (slideInHorizontally(initialOffsetX = { -it / 22 }, animationSpec = slide) + fadeIn(appear)) togetherWith
                    (slideOutHorizontally(targetOffsetX = { it / 18 }, animationSpec = slide) + fadeOut(disappear))
            }
        },
        label = "categoryPage",
        modifier = Modifier.fillMaxSize(),
    ) { target ->
        when (val picked = target) {
            null -> CategoryIndex(
                groups = groups,
                onPick = { selected = it },
                onOpenAll = { selected = ALL_TOOLS },
                onOpenRoute = onOpenRoute,
            )
            ALL_TOOLS -> CategoryDetail(
                group = "全部工具",
                entries = FeatureCatalog.entries,
                onBack = { selected = null },
                onOpenRoute = onOpenRoute,
            )
            else -> CategoryDetail(
                group = picked,
                entries = groups.firstOrNull { it.first == picked }?.second.orEmpty(),
                onBack = { selected = null },
                onOpenRoute = onOpenRoute,
            )
        }
    }
}

@Composable
private fun CategoryIndex(
    groups: List<Pair<String, List<FeatureEntry>>>,
    onPick: (String) -> Unit,
    onOpenAll: () -> Unit,
    onOpenRoute: (String) -> Unit,
) {
    val toolCount = FeatureCatalog.entries.size
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("分类", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${groups.size} 个分类 · $toolCount 个工具",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                    }
                    WhaleMark(size = 60.dp)
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    onClick = { onOpenRoute("FunctionSearch") },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "直接搜工具名 / 描述",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                // 第一行：全部工具，省得为了找个东西先进分类
                Surface(
                    onClick = onOpenAll,
                    color = lerp(MaterialTheme.colorScheme.surface, FishColors.Blue, 0.07f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    GroupRow(
                        glyph = {
                            FeatureGlyph(
                                glyph = FeatureGlyphMap.of(null, null, "全部工具"),
                                color = FishColors.Blue,
                                size = 38.dp,
                                corner = 13.dp,
                            )
                        },
                        title = "全部工具",
                        subtitle = "$toolCount 个工具 · 一个大网格，慢慢逛",
                        color = FishColors.Blue,
                        trailing = "$toolCount",
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        items(groups) { (group, entries) ->
            val color = groupColor(group)
            Surface(
                onClick = { onPick(group) },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                GroupRow(
                    glyph = {
                        FeatureGlyph(
                            glyph = groupGlyph(group),
                            color = color,
                            size = 38.dp,
                            corner = 13.dp,
                        )
                    },
                    title = group,
                    subtitle = entries.take(3).joinToString("、") { it.title },
                    color = color,
                    trailing = "${entries.size}",
                )
            }
        }
        item {
            Text(
                "长按任意磁贴可以收藏，收藏会出现在工作台顶部",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp, start = 2.dp),
            )
        }
    }
}

@Composable
private fun GroupRow(
    glyph: @Composable () -> Unit,
    title: String,
    subtitle: String,
    color: Color,
    trailing: String,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        glyph()
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                subtitle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            trailing,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryDetail(
    group: String,
    entries: List<FeatureEntry>,
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
) {
    val context = LocalContext.current
    var favorites by remember { mutableStateOf(ShellPrefs.favorites(context)) }
    val color = if (group == "全部工具") FishColors.Blue else groupColor(group)

    fun toggle(entry: FeatureEntry) {
        val added = ShellPrefs.toggleFavorite(context, entry.route)
        favorites = ShellPrefs.favorites(context)
        if (added) Feedback.done(context) else Feedback.tap(context)
        Toast.makeText(
            context,
            if (added) "已收藏「${entry.title}」" else "已取消收藏「${entry.title}」",
            Toast.LENGTH_SHORT,
        ).show()
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回分类")
            }
            Column(Modifier.weight(1f)) {
                Text(group, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${entries.size} 个工具 · 长按收藏",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
            FeatureGlyph(
                glyph = FeatureGlyphMap.of(null, if (group == "全部工具") null else group, group),
                color = color,
                size = 36.dp,
                corner = 12.dp,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(entries, key = { it.route }) { entry ->
                ToolTile(
                    entry = entry,
                    favorited = favorites.contains(entry.route),
                    onClick = { onOpenRoute(entry.route) },
                    onLongClick = { toggle(entry) },
                    color = groupColor(entry.group),
                )
            }
        }
    }
}

/** 分类里的一枚工具磁贴：图形在上、名字在下，右上角一枚收藏星。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolTile(
    entry: FeatureEntry,
    favorited: Boolean,
    color: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                ToolGlyph(
                    route = entry.route,
                    group = entry.group,
                    color = color,
                    size = 36.dp,
                    corner = 12.dp,
                    title = entry.title,
                )
                Spacer(Modifier.weight(1f))
                if (favorited) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "已收藏",
                        tint = Color(0xFFF0A93C),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                entry.title,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                entry.description,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
