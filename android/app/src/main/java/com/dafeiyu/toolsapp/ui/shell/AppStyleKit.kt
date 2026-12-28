package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 全应用页面背景：极简 / 标准直接用主题底色，液态玻璃在底色上画几团柔和的彩色光斑，
 * 让叠在上面的半透明玻璃卡片有东西可以「透」出来。
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val scheme = MaterialTheme.colorScheme
    val dark = LocalAppDark.current
    val accent = FishColors.Accent
    val pattern = BackdropPatternState.current
    val patternInk = scheme.onSurface.copy(alpha = if (dark) 0.065f else 0.05f)
    if (style == AppStyle.MINIMAL) {
        Box(modifier.drawBehind {
            drawRect(scheme.background)
            drawBackdropPattern(pattern, patternInk)
        })
        return
    }
    if (style == AppStyle.STANDARD) {
        // 标准风格：奶油底色上叠两团极淡的主题色 / 海青柔光，给纯色底一点空气感（静态绘制，不耗电）
        Canvas(modifier) {
            drawRect(scheme.background)
            val w = size.width
            val h = size.height
            fun glow(color: Color, cx: Float, cy: Float, radiusFraction: Float, alpha: Float) {
                val r = w * radiusFraction
                val c = Offset(cx * w, cy * h)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent),
                        center = c,
                        radius = r,
                    ),
                    radius = r,
                    center = c,
                )
            }
            glow(accent, 0.04f, 0.02f, 0.72f, if (dark) 0.13f else 0.09f)
            glow(FishColors.SeaLight, 0.98f, 0.10f, 0.58f, if (dark) 0.08f else 0.22f)
            glow(FishColors.Orange, 0.0f, 0.96f, 0.55f, if (dark) 0.05f else 0.08f)
            drawBackdropPattern(pattern, patternInk)
        }
        return
    }
    Canvas(modifier) {
        drawRect(scheme.background)
        val w = size.width
        val h = size.height
        fun blob(color: Color, cx: Float, cy: Float, radiusFraction: Float, alpha: Float) {
            val r = w * radiusFraction
            val c = Offset(cx * w, cy * h)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.42f), Color.Transparent),
                    center = c,
                    radius = r,
                ),
                radius = r,
                center = c,
            )
        }
        // 主色光斑：左上
        blob(accent, 0.10f, 0.16f, 0.88f, if (dark) 0.52f else 0.50f)
        // 海青：右上
        blob(if (dark) Color(0xFF2A8FA8) else Color(0xFF7FD8EA), 0.96f, 0.08f, 0.72f, if (dark) 0.40f else 0.55f)
        // 暖橙：左下
        blob(if (dark) Color(0xFFB36A3A) else Color(0xFFFFC9A3), -0.06f, 0.80f, 0.78f, if (dark) 0.28f else 0.55f)
        // 紫调：右下
        blob(lerp(accent, Color(0xFF9C6BE8), 0.55f), 0.92f, 0.94f, 0.74f, if (dark) 0.38f else 0.46f)
        // 中间一层薄白雾，增加玻璃后的层次
        blob(Color.White, 0.46f, 0.46f, 0.58f, if (dark) 0.05f else 0.30f)
        drawBackdropPattern(pattern, patternInk)
    }
}

/**
 * 液态玻璃卡片：半透明底 + 主色微染 + 顶部镜面高光 + 底部折射反光 + 渐变亮边，
 * 外面再压一层柔和的主色投影，做出 iOS 26 / Haze 那类「悬浮玻璃」的观感。
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    content: @Composable () -> Unit,
) {
    val dark = LocalAppDark.current
    val accent = FishColors.Accent
    val base = if (dark) Color(0xFF17243A) else Color.White
    val topAlpha = if (dark) 0.24f else 0.74f
    val bottomAlpha = if (dark) 0.10f else 0.42f
    val sheenAlpha = if (dark) 0.26f else 0.66f
    val edgeTop = if (dark) 0.42f else 0.92f
    val edgeBottom = if (dark) 0.08f else 0.20f
    Box(
        modifier
            .shadow(
                elevation = if (dark) 12.dp else 16.dp,
                shape = shape,
                clip = false,
                ambientColor = accent.copy(alpha = 0.30f),
                spotColor = accent.copy(alpha = 0.34f),
            )
            .clip(shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                // 1. 半透明玻璃底：上亮下深
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(base.copy(alpha = topAlpha), base.copy(alpha = bottomAlpha)),
                        startY = 0f,
                        endY = h,
                    ),
                )
                // 2. 主色薄薄染一层，和页面主题互通
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(accent.copy(alpha = if (dark) 0.12f else 0.08f), Color.Transparent),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                )
                // 3. 左上镜面高光
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = sheenAlpha), Color.Transparent),
                        center = Offset(w * 0.16f, 0f),
                        radius = w * 0.98f,
                    ),
                )
                // 4. 底部折射反光
                drawRect(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = if (dark) 0.07f else 0.20f)),
                        startY = h * 0.62f,
                        endY = h,
                    ),
                )
                // 5. 渐变亮边：上沿亮白、下沿淡出
                val outline = shape.createOutline(size, layoutDirection, this)
                val outlinePath = Path().apply { addOutline(outline) }
                drawPath(
                    path = outlinePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = edgeTop),
                            Color.White.copy(alpha = edgeBottom),
                            accent.copy(alpha = if (dark) 0.22f else 0.16f),
                        ),
                        startY = 0f,
                        endY = h,
                    ),
                    style = Stroke(width = 1.dp.toPx()),
                )
            },
    ) {
        content()
    }
}

/** 按界面风格铺一张表面：极简=白底细边、标准=实色圆角卡、液态玻璃=玻璃面板。 */
@Composable
fun AppSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    when (LocalAppStyle.current) {
        AppStyle.MINIMAL -> Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            content = content,
        )
        AppStyle.STANDARD -> Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = border,
            shadowElevation = shadowElevation,
            content = content,
        )
        AppStyle.LIQUID -> GlassPanel(modifier = modifier, shape = shape, content = content)
    }
}

/** 卡片容器：设置分组、工具网格卡、分类右栏都用它，自动跟随三种界面风格。 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = RoundedCornerShape(
        when (style) {
            AppStyle.MINIMAL -> if (corner > 14.dp) 14.dp else corner
            AppStyle.STANDARD -> corner
            AppStyle.LIQUID -> corner + 2.dp
        },
    )
    AppSurface(modifier = modifier, shape = shape, shadowElevation = if (style == AppStyle.STANDARD) 1.dp else 0.dp) {
        Column(content = content)
    }
}

/**
 * 界面风格小样：三种画法各画一张迷你「手机屏」。
 * - 极简：近白底 + 细边框小卡片 + 黑色细线；
 * - 标准：奶油底 + 白色圆角卡片 + 彩色小图标；
 * - 液态玻璃：彩色流光背景 + 半透明毛玻璃卡片 + 白色亮边和高光。
 */
@Composable
fun AppStylePreview(style: AppStyle, modifier: Modifier = Modifier) {
    val dark = LocalAppDark.current
    val shape = RoundedCornerShape(13.dp)
    Box(modifier.clip(shape)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = 13.dp.toPx()
            fun clipRound(block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
                val path = Path().apply {
                    addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(r)))
                }
                clipPath(path) { block() }
            }
            when (style) {
                AppStyle.MINIMAL -> {
                    drawRect(if (dark) Color(0xFF0C0C0D) else Color(0xFFF7F7F8))
                    val card = if (dark) Color(0xFF17171A) else Color.White
                    val line = if (dark) Color(0xFF3D3E42) else Color(0xFFD9DADD)
                    val ink = if (dark) Color(0xFFEDEDED) else Color(0xFF1B1C1F)
                    val top = h * 0.16f
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.08f, top),
                        size = Size(w * 0.84f, h * 0.66f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    drawRoundRect(color = line, topLeft = Offset(w * 0.08f, top), size = Size(w * 0.84f, h * 0.66f), cornerRadius = CornerRadius(3.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
                    drawRoundRect(color = ink, topLeft = Offset(w * 0.16f, top + h * 0.11f), size = Size(w * 0.30f, h * 0.085f), cornerRadius = CornerRadius(2.dp.toPx()))
                    for (i in 0 until 3) {
                        drawRoundRect(color = line, topLeft = Offset(w * 0.16f, top + h * (0.29f + i * 0.10f)), size = Size(w * 0.66f, 1.dp.toPx()), cornerRadius = CornerRadius(1.dp.toPx()))
                    }
                    drawCircle(color = ink, radius = w * 0.045f, center = Offset(w * 0.80f, top + h * 0.14f))
                }
                AppStyle.STANDARD -> {
                    drawRect(if (dark) Color(0xFF14110E) else Color(0xFFF5EFE4))
                    val card = if (dark) Color(0xFF23201C) else Color.White
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.08f, h * 0.14f),
                        size = Size(w * 0.84f, h * 0.70f),
                        cornerRadius = CornerRadius(11.dp.toPx()),
                    )
                    val dots = listOf(Color(0xFF4D6BFE), Color(0xFFF08A3C), Color(0xFF6BA368), Color(0xFFE4695E))
                    for (i in 0 until 4) {
                        val cx = w * (0.21f + i * 0.195f)
                        drawCircle(color = dots[i].copy(alpha = if (dark) 0.34f else 0.18f), radius = w * 0.075f, center = Offset(cx, h * 0.40f))
                        drawCircle(color = dots[i], radius = w * 0.032f, center = Offset(cx, h * 0.40f))
                    }
                    val line = if (dark) Color(0xFF4A443C) else Color(0xFFE3DACB)
                    drawRoundRect(color = line, topLeft = Offset(w * 0.18f, h * 0.62f), size = Size(w * 0.64f, 2.dp.toPx()), cornerRadius = CornerRadius(1.dp.toPx()))
                    drawRoundRect(color = line.copy(alpha = 0.7f), topLeft = Offset(w * 0.24f, h * 0.72f), size = Size(w * 0.52f, 2.dp.toPx()), cornerRadius = CornerRadius(1.dp.toPx()))
                }
                AppStyle.LIQUID -> {
                    clipRound {
                        // 流光背景
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color(0xFF8FB6FF), Color(0xFFB89CFF), Color(0xFFFFC9A3), Color(0xFF7FE0E8)),
                                start = Offset(0f, 0f),
                                end = Offset(w, h),
                            ),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), center = Offset(w * 0.2f, h * 0.1f), radius = w * 0.8f),
                            radius = w * 0.8f,
                            center = Offset(w * 0.2f, h * 0.1f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xFFFF9BC4).copy(alpha = 0.55f), Color.Transparent), center = Offset(w * 0.95f, h * 0.9f), radius = w * 0.7f),
                            radius = w * 0.7f,
                            center = Offset(w * 0.95f, h * 0.9f),
                        )
                    }
                    // 玻璃卡片
                    val cardTopLeft = Offset(w * 0.08f, h * 0.14f)
                    val cardSize = Size(w * 0.84f, h * 0.70f)
                    val cardRadius = CornerRadius(11.dp.toPx())
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.26f)),
                            startY = cardTopLeft.y,
                            endY = cardTopLeft.y + cardSize.height,
                        ),
                        topLeft = cardTopLeft,
                        size = cardSize,
                        cornerRadius = cardRadius,
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.15f), Color(0xFF9FC4FF).copy(alpha = 0.45f)),
                            startY = cardTopLeft.y,
                            endY = cardTopLeft.y + cardSize.height,
                        ),
                        topLeft = cardTopLeft,
                        size = cardSize,
                        cornerRadius = cardRadius,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    // 卡内小元素
                    val dots = listOf(Color(0xFF4D6BFE), Color(0xFF20A4B8), Color(0xFFF08A3C))
                    for (i in 0 until 3) {
                        val cx = w * (0.24f + i * 0.26f)
                        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = w * 0.075f, center = Offset(cx, h * 0.40f))
                        drawCircle(color = dots[i], radius = w * 0.032f, center = Offset(cx, h * 0.40f))
                    }
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.75f),
                        topLeft = Offset(w * 0.18f, h * 0.62f),
                        size = Size(w * 0.64f, 2.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx()),
                    )
                }
            }
        }
    }
}

/** 界面风格三选一：三张带小样的卡片，选中描主色边 + 右上角对勾。 */
@Composable
fun AppStylePicker(
    current: AppStyle,
    onSelect: (AppStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shortHint = mapOf(
        AppStyle.MINIMAL to "细线平面",
        AppStyle.STANDARD to "大肥鱼暖风",
        AppStyle.LIQUID to "通透玻璃",
    )
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            AppStyle.entries.forEachIndexed { index, style ->
                if (index > 0) Spacer(Modifier.width(10.dp))
                val active = style == current
                val cardShape = RoundedCornerShape(17.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onSelect(style) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(cardShape)
                            .then(
                                if (active) {
                                    Modifier.drawBehind {
                                        drawRoundRect(
                                            color = scheme.primary,
                                            cornerRadius = CornerRadius(17.dp.toPx()),
                                            style = Stroke(width = 2.dp.toPx()),
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(3.dp),
                    ) {
                        AppStylePreview(style, Modifier.fillMaxSize())
                        if (active) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .drawBehind { drawCircle(scheme.primary) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "当前风格",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        style.label,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) scheme.primary else scheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Text(
                        shortHint[style] ?: "",
                        fontSize = 10.sp,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}