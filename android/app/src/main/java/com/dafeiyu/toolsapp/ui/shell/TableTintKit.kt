package com.dafeiyu.toolsapp.ui.shell

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 背景纹理的全局响应式状态：设置页一改，根部背景立即重绘。 */
object BackdropPatternState {
    var current by mutableStateOf(BackdropPattern.GRID)
        private set

    fun load(context: Context) {
        current = ShellPrefs.backdropPattern(context)
    }

    fun set(context: Context, value: BackdropPattern) {
        current = value
        ShellPrefs.setBackdropPattern(context, value)
    }
}

/**
 * 在页面底层平铺纹理，参照 dsh-go 的 24dp 方格 / 点阵、28dp 横线与低透明度 hairline。
 * 只由根背景调用，卡片和正文位于纹理之上。
 */
fun DrawScope.drawBackdropPattern(pattern: BackdropPattern, color: Color) {
    if (pattern == BackdropPattern.NONE || size.width <= 0f || size.height <= 0f) return
    val pitch = when (pattern) {
        BackdropPattern.LINES -> 28.dp.toPx()
        else -> 24.dp.toPx()
    }
    val hairline = 0.5.dp.toPx().coerceAtLeast(1f)
    when (pattern) {
        BackdropPattern.GRID -> {
            var x = 0f
            while (x <= size.width) {
                drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = hairline)
                x += pitch
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = hairline)
                y += pitch
            }
        }
        BackdropPattern.LINES -> {
            var y = pitch
            while (y <= size.height) {
                drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = hairline)
                y += pitch
            }
        }
        BackdropPattern.DOTS -> {
            val radius = 0.85.dp.toPx()
            var y = pitch / 2f
            while (y < size.height) {
                var x = pitch / 2f
                while (x < size.width) {
                    drawCircle(color, radius = radius, center = Offset(x, y))
                    x += pitch
                }
                y += pitch
            }
        }
        BackdropPattern.NONE -> Unit
    }
}

/** 设置页里的全局背景纹理选择：直接预览纹理本身，不再画一张假表格。 */
@Composable
fun BackdropPatternPicker(
    value: BackdropPattern,
    onSelect: (BackdropPattern) -> Unit,
) {
    val modes = listOf(
        BackdropPattern.GRID to ("方格网格" to "24dp 细线方格"),
        BackdropPattern.LINES to ("横向底线" to "28dp 笔记本横线"),
        BackdropPattern.DOTS to ("点阵" to "更轻的点状纹理"),
        BackdropPattern.NONE to ("无纹理" to "只保留风格背景"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        modes.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (mode, text) ->
                    val (label, hint) = text
                    val active = mode == value
                    val accent = MaterialTheme.colorScheme.primary
                    val patternInk = (if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        .copy(alpha = if (active) 0.58f else 0.28f)
                    val borderColor = if (active) accent else MaterialTheme.colorScheme.outlineVariant
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { onSelect(mode) }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Canvas(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.9f)
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
                        ) {
                            drawBackdropPattern(mode, patternInk)
                            drawRoundRect(
                                color = borderColor,
                                style = Stroke(width = (if (active) 1.6f else 0.8f).dp.toPx()),
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(hint, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
