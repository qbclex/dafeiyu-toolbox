package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 三档底色各自使用的填充色：
 * [header] 永远非空；[stripe] 为 null 就是不画隔行，[column] 是竖向列线。
 *
 * 表头不再是「onSurface 压一层 8%」那种几乎看不出的灰，而是把主色薄薄压进
 * surface 的实色（浅色 ≈ #E6E9F7）。
 */
data class TableFills(
    val header: Color,
    val stripe: Color?,
    val line: Color,
    val column: Color,
)

@Composable
fun tableFills(mode: TableTint): TableFills {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.45f
    val header = lerp(
        lerp(scheme.surface, scheme.primary, if (dark) 0.16f else 0.09f),
        scheme.onSurface,
        if (dark) 0.02f else 0.035f,
    )
    val stripe = scheme.onSurface.copy(alpha = if (dark) 0.055f else 0.055f)
    val line = scheme.outline.copy(alpha = if (dark) 0.5f else 0.62f)
    val column = scheme.outline.copy(alpha = if (dark) 0.45f else 0.55f)
    return when (mode) {
        TableTint.FOLLOW -> TableFills(header, null, line, column)
        TableTint.FILL -> TableFills(header, stripe, line, column)
        TableTint.NONE -> TableFills(Color.Transparent, null, line, column)
    }
}

/**
 * 一档底色的小样：两列三行，表头一档、隔行一档，横竖网格都画，
 * 选中的那档描主色边。
 */
@Composable
private fun TableMini(mode: TableTint, selected: Boolean) {
    val fills = tableFills(mode)
    val scheme = MaterialTheme.colorScheme
    Canvas(Modifier.size(width = 58.dp, height = 38.dp)) {
        val w = size.width
        val h = size.height
        val row = h / 3f
        val radius = 5.dp.toPx()
        val outline = androidx.compose.ui.geometry.Rect(0f, 0f, w, h)

        // 底：铺一层 surface，浅色主题里小样才不会透出卡片底
        drawRoundRect(
            color = scheme.surface,
            cornerRadius = CornerRadius(radius),
            size = Size(w, h),
        )

        // 填充与网格都裁进圆角里
        clipRectLike(radius, w, h) {
            if (fills.header != Color.Transparent) {
                drawRect(color = fills.header, topLeft = Offset(0f, 0f), size = Size(w, row))
            }
            fills.stripe?.let { stripe ->
                drawRect(color = stripe, topLeft = Offset(0f, row * 2f), size = Size(w, row))
            }
            val grid = Stroke(width = 0.7.dp.toPx())
            drawLine(fills.line, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = grid.width)
            drawLine(fills.line, Offset(0f, row), Offset(w, row), strokeWidth = grid.width)
            drawLine(fills.line, Offset(0f, row * 2f), Offset(w, row * 2f), strokeWidth = grid.width)
        }

        drawRoundRect(
            color = if (selected) scheme.primary else scheme.outline.copy(alpha = 0.65f),
            cornerRadius = CornerRadius(radius),
            size = Size(outline.width, outline.height),
            style = Stroke(width = if (selected) 1.4.dp.toPx() else 0.8.dp.toPx()),
        )
    }
}

/** 圆角裁剪的小工具：Canvas 里直接裁成圆角矩形再画。 */
private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.clipRectLike(
    radius: Float,
    w: Float,
    h: Float,
    block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) {
    val path = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                cornerRadius = CornerRadius(radius),
            ),
        )
    }
    clipPath(path) { block() }
}

/** 表格底色三选一，带小样；点哪档立刻落盘。 */
@Composable
fun TableTintPicker(
    mode: TableTint,
    onSelect: (TableTint) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        TableTint.entries.forEachIndexed { index, option ->
            if (index > 0) SettingsDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(option) }
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TableMini(option, selected = mode == option)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        option.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        option.hint,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                RadioButton(
                    selected = mode == option,
                    onClick = { onSelect(option) },
                    colors = RadioButtonDefaults.colors(selectedColor = FishColors.Blue),
                )
            }
        }
        content()
    }
}

/**
 * 一张真表格的样子：外壳圆角 + 表头 + 三行数据 + 横竖网格，
 * 设置页的「预览」和搜索结果列表用的是同一套 [tableFills]。
 */
@Composable
fun TablePreviewCard(
    mode: TableTint,
    columns: List<String> = listOf("工具", "分类"),
    rows: List<List<String>> = listOf(
        listOf("聚合壁纸", "壁纸"),
        listOf("影视", "推荐"),
        listOf("音乐", "推荐"),
        listOf("计算器", "计算换算"),
    ),
    modifier: Modifier = Modifier,
) {
    val fills = tableFills(mode)
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surface)
            .border(0.8.dp, fills.line, RoundedCornerShape(10.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().background(fills.header).padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            columns.forEachIndexed { index, name ->
                Text(
                    name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (index == 0) scheme.onSurface else scheme.onSurfaceVariant,
                    modifier = if (index == 0) Modifier.weight(1f) else Modifier.width(64.dp),
                )
            }
        }
        rows.forEachIndexed { index, cells ->
            Box(Modifier.fillMaxWidth().height(0.6.dp).background(fills.line))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (index % 2 == 1) fills.stripe ?: Color.Transparent else Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                cells.forEachIndexed { i, cell ->
                    Text(
                        cell,
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant,
                        modifier = if (i == 0) Modifier.weight(1f) else Modifier.width(64.dp),
                    )
                }
            }
        }
    }
}
