package com.dafeiyu.toolsapp.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.ui.shell.AppCard

/**
 * 工具页统一卡片：和首页工作台共用同一套 AppCard
 * （极简 = 细线平面小圆角 / 标准 = 白色圆角卡片 / 液态玻璃 = 半透明玻璃面板）。
 *
 * 各工具页原来直接用 Material3 的 Card（灰色调容器），在三种界面风格下都和首页对不上；
 * 这里保留同样的调用方式，只把外观换成全应用统一的设计，工具页不用逐处改参数。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    colors: CardColors? = null,
    elevation: CardElevation? = null,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppCard(modifier = modifier, corner = 22.dp, content = content)
}

/** 可点击卡片：外观与 [Card] 一致，点击时带 Material 水波纹。 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: CardColors? = null,
    elevation: CardElevation? = null,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppCard(
        modifier = modifier.then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        corner = 22.dp,
        content = content,
    )
}

/** 工具页顶部分页栏：默认为不透明 surface，会把全局背景纹理盖住，这里统一透明底、主色指示器。 */
@Composable
fun TabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit,
) {
    androidx.compose.material3.TabRow(
        selectedTabIndex = selectedTabIndex,
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary,
        tabs = tabs,
    )
}

/** 可横向滚动的分页栏，同样透明底，避免盖住 AppBackground。 */
@Composable
fun ScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    edgePadding: Dp = 12.dp,
    tabs: @Composable () -> Unit,
) {
    androidx.compose.material3.ScrollableTabRow(
        selectedTabIndex = selectedTabIndex,
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary,
        edgePadding = edgePadding,
        tabs = tabs,
    )
}