package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 表格底线在界面上的具体取值：控制画哪几根线、线的颜色。
 * 只画线、不铺任何底色——底色那块是之前对「表格底线」的误读，已经改回真正的线。
 */
data class TableLines(
    val headerLine: Boolean,
    val rowLine: Boolean,
    val columnLine: Boolean,
    val color: Color,
)

/** 按设置里的底线档位算出表格要画的线；颜色统一用主题的弱前景色，深浅色自动适配。 */
@Composable
fun tableLines(mode: TableLine): TableLines {
    val scheme = MaterialTheme.colorScheme
    val color = scheme.onSurfaceVariant.copy(alpha = 0.34f)
    return when (mode) {
        TableLine.GRID -> TableLines(headerLine = true, rowLine = true, columnLine = true, color = color)
        TableLine.ROWS -> TableLines(headerLine = true, rowLine = true, columnLine = false, color = color)
        TableLine.HEADER -> TableLines(headerLine = true, rowLine = false, columnLine = false, color = color)
        TableLine.NONE -> TableLines(headerLine = false, rowLine = false, columnLine = false, color = Color.Transparent)
    }
}

/** 一档底线的小样：3 列 × 3 行（表头 + 两行数据）的小表格，只画线、不铺底色。 */
@Composable
private fun TableLinePreview(mode: TableLine, active: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val lineColor = if (active) scheme.primary.copy(alpha = 0.70f) else scheme.onSurfaceVariant.copy(alpha = 0.45f)
    val textColor = scheme.onSurfaceVariant.copy(alpha = 0.55f)
    val headerText = scheme.onSurface.copy(alpha = 0.75f)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // 只画一个淡淡的表格外框，表示“表格区域”，不是底色
        drawRoundRect(
            color = scheme.outlineVariant.copy(alpha = 0.75f),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
        )
        val padX = 8.dp.toPx()
        val left = padX
        val right = w - padX
        val tableW = right - left
        val colW = tableW / 3f
        val headerLineY = h * 0.34f
        val rowLine1Y = h * 0.57f
        val rowLine2Y = h * 0.80f
        val stroke = 1.1.dp.toPx()
        // 文字占位小条
        fun bar(cx: Float, cy: Float, frac: Float, isHeader: Boolean) {
            val bw = colW * frac
            drawRoundRect(
                color = if (isHeader) headerText else textColor,
                topLeft = Offset(cx - bw / 2f, cy - 1.4.dp.toPx()),
                size = Size(bw, 2.8.dp.toPx()),
                cornerRadius = CornerRadius(1.4.dp.toPx()),
            )
        }
        for (c in 0 until 3) {
            val cx = left + colW * (c + 0.5f)
            bar(cx, h * 0.17f, 0.52f, isHeader = true)
            bar(cx, h * 0.45f, 0.66f, isHeader = false)
            bar(cx, h * 0.69f, 0.46f, isHeader = false)
        }
        // 表头底线
        if (mode == TableLine.GRID || mode == TableLine.ROWS || mode == TableLine.HEADER) {
            drawLine(lineColor, Offset(left, headerLineY), Offset(right, headerLineY), strokeWidth = stroke)
        }
        // 行底线
        if (mode == TableLine.GRID || mode == TableLine.ROWS) {
            drawLine(lineColor, Offset(left, rowLine1Y), Offset(right, rowLine1Y), strokeWidth = stroke)
            drawLine(lineColor, Offset(left, rowLine2Y), Offset(right, rowLine2Y), strokeWidth = stroke)
        }
        // 列分隔竖线（只在完整网格里出现）
        if (mode == TableLine.GRID) {
            val top = h * 0.09f
            val bottom = h * 0.90f
            for (c in 1 until 3) {
                val x = left + colW * c
                drawLine(lineColor, Offset(x, top), Offset(x, bottom), strokeWidth = stroke)
            }
        }
    }
}

/**
 * 表格底线四选一（2×2 卡片）：每档画一张小表格，只展示线怎么画，不含任何底色。
 * 布局约定：两列等宽、间距 10，卡片内上方小样、下方名字与一句说明。
 */
@Composable
fun TableLinePicker(
    current: TableLine,
    onSelect: (TableLine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val minimal = LocalAppStyle.current == AppStyle.MINIMAL
    Column(modifier.fillMaxWidth()) {
        TableLine.entries.chunked(2).forEachIndexed { rowIndex, row ->
            if (rowIndex > 0) Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { mode ->
                    val active = mode == current
                    val shape = RoundedCornerShape(if (minimal) 10.dp else 16.dp)
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (active) scheme.primary.copy(alpha = 0.08f) else Color.Transparent)
                            .then(
                                if (active) {
                                    Modifier.border(1.5.dp, scheme.primary, shape)
                                } else {
                                    Modifier.border(1.dp, scheme.outlineVariant, shape)
                                },
                            )
                            .clickable { onSelect(mode) }
                            .padding(10.dp),
                    ) {
                        TableLinePreview(
                            mode = mode,
                            active = active,
                            modifier = Modifier.fillMaxWidth().height(58.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                mode.label,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (active) scheme.primary else scheme.onSurface,
                            )
                            Spacer(Modifier.weight(1f))
                            if (active) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "当前底线",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        Text(
                            mode.hint,
                            fontSize = 10.sp,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}