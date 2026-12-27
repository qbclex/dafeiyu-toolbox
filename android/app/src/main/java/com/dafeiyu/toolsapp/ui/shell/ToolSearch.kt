package com.dafeiyu.toolsapp.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.navigation.FeatureCatalog
import com.dafeiyu.toolsapp.navigation.FeatureEntry
import kotlinx.coroutines.delay

/**
 * 外壳统一的搜索胶囊：没点开时只是一条提示文字（整条可点），
 * 点开后原地变成输入框，不再弹第二个搜索框。
 */
@Composable
fun ShellSearchBar(
    query: String,
    active: Boolean,
    onQueryChange: (String) -> Unit,
    onActivate: () -> Unit,
    onClearOrCancel: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索工具、功能一站直达",
) {
    val scheme = MaterialTheme.colorScheme
    val emphasis by animateFloatAsState(if (active) 1f else 0f, label = "searchBarActive")
    Surface(
        onClick = { if (!active) onActivate() },
        color = scheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = if (active) 1.5.dp else 0.8.dp,
            color = if (active) scheme.primary else scheme.outline.copy(alpha = 0.55f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .graphicsLayer {
                scaleX = 1f + 0.012f * emphasis
                scaleY = 1f + 0.012f * emphasis
            },
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = if (active) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (!active) {
                    Text(
                        placeholder,
                        color = scheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                placeholder,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = scheme.onSurface),
                            cursorBrush = SolidColor(scheme.primary),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        )
                    }
                }
            }
            if (active) {
                IconButton(onClick = onClearOrCancel) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = if (query.isEmpty()) "取消" else "清空",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * 全局搜索结果：紧贴搜索胶囊下沿展开，一直铺到键盘上沿。
 * 结果是一张表（表头 + 隔行浅底 + 细分隔线），底色跟设置里的「表格底色」一致。
 */
@Composable
fun SearchResultsPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tableTint = ShellPrefs.tableTint(context)
    val fills = tableFills(tableTint)
    var recent by remember { mutableStateOf(ShellPrefs.searchHistory(context)) }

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
        ShellPrefs.saveSearchHistory(context, list)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 2.dp,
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
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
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
                    SearchTableRow(index = index, fills = fills, isLast = index == shown.lastIndex) {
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

/** 表格行：整行铺满、方角，隔行一档淡底，行尾一根细线。 */
@Composable
private fun SearchTableRow(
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

/** 搜索页返回键：有历史/输入时先收起搜索，再交给外部返回。 */
@Composable
internal fun SearchBackHandler(enabled: Boolean, onClose: () -> Unit) {
    BackHandler(enabled = enabled) { onClose() }
}

/** 搜索激活时的公共副作用：自动聚焦并弹出键盘。 */
@Composable
internal fun SearchFocusEffect(active: Boolean, focusRequester: FocusRequester, keyboard: androidx.compose.ui.platform.SoftwareKeyboardController?) {
    LaunchedEffect(active) {
        if (active) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
}