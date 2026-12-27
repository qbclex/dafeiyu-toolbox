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
    val style = LocalAppStyle.current
    val emphasis by animateFloatAsState(if (active) 1f else 0f, label = "searchBarActive")
    AppSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer {
                scaleX = 1f + 0.012f * emphasis
                scaleY = 1f + 0.012f * emphasis
            },
        shape = RoundedCornerShape(if (style == AppStyle.MINIMAL) 13.dp else 24.dp),
        border = BorderStroke(
            width = if (active) 1.5.dp else 0.8.dp,
            color = if (active) scheme.primary else scheme.outline.copy(alpha = if (style == AppStyle.MINIMAL) 0.9f else 0.55f),
        ),
        shadowElevation = 0.dp,
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .clickable(enabled = !active) { onActivate() }
                .padding(start = 14.dp, end = 4.dp),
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
 * 结果是一张表（表头 + 每行文字），画哪些线由设置里的「表格底线」决定（完整网格 / 仅行底线 / 仅表头底线 / 无底线），
 * 表身不铺任何底色。
 */
@Composable
fun SearchResultsPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tableLine = ShellPrefs.tableLine(context)
    val lines = tableLines(tableLine)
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

    AppCard(modifier = modifier.fillMaxSize(), corner = 20.dp) {
        Column(Modifier.fillMaxSize()) {
            // 表头：不铺底色，只在需要时在下方画一根底线
            Row(
                Modifier
                    .fillMaxWidth()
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
            if (lines.headerLine) {
                Box(Modifier.fillMaxWidth().height(0.7.dp).background(lines.color))
            }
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
                    SearchTableRow(index = index, lines = lines, isLast = index == shown.lastIndex) {
                        SearchResultRow(entry, lines) {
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

/** 表格行：整行铺满、不铺底色，按「表格底线」档位决定行尾是否画一根细线。 */
@Composable
private fun SearchTableRow(
    index: Int,
    lines: TableLines,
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
            .graphicsLayer { this.alpha = alpha; translationY = offsetY },
    ) {
        content()
        if (lines.rowLine && !isLast) {
            Box(Modifier.fillMaxWidth().height(0.7.dp).background(lines.color))
        }
    }
}

/** 一行两列：左边图形 + 名称/描述，右边分类；只有「完整网格」才画中间的列分隔竖线。 */
@Composable
private fun SearchResultRow(entry: FeatureEntry, lines: TableLines, onClick: () -> Unit) {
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
                size = 36.dp,
                corner = 12.dp,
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
        if (lines.columnLine) {
            Box(Modifier.width(0.7.dp).fillMaxHeight().background(lines.color))
        }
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