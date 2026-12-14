package com.dafeiyu.toolsapp.feature.minigames

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 小游戏共用美术层。
 *
 * 原来每个游戏都是「Box + 纯色底 + Text」，看着像设置页而不是游戏。
 * 这里统一给一套：深色舞台背景、带高光的立体方块/棋子、得分胶囊、粒子爆发。
 * 不引贴图资源，全部用 Canvas 画，包体不涨、深浅色主题下都不糊。
 */
object GamePalette {
    val Ink = Color(0xFF0B1220)
    val InkMid = Color(0xFF101A2C)
    val InkSoft = Color(0xFF16223A)
    val Panel = Color(0xFF1B2740)
    val PanelEdge = Color(0xFF2C3D5C)
    val Text = Color(0xFFE8EEF9)
    val TextDim = Color(0xFF93A2BC)
    val Gold = Color(0xFFE9B949)
    val Mint = Color(0xFF4FD1A5)
    val Coral = Color(0xFFEF6F6C)
    val Sky = Color(0xFF5AB0FF)
    val Violet = Color(0xFF9A8CF0)
}

/** 深色舞台：竖向渐变 + 两团柔光 + 极淡网格，给所有游戏垫底。 */
@Composable
fun GameBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(
            Brush.verticalGradient(
                listOf(GamePalette.Ink, GamePalette.InkMid, GamePalette.InkSoft),
            ),
        )
        val r = size.minDimension
        drawCircle(
            Brush.radialGradient(
                listOf(GamePalette.Sky.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.10f),
                radius = r * 0.85f,
            ),
            radius = r * 0.85f,
            center = Offset(size.width * 0.22f, size.height * 0.10f),
        )
        drawCircle(
            Brush.radialGradient(
                listOf(GamePalette.Violet.copy(alpha = 0.13f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.82f),
                radius = r * 0.75f,
            ),
            radius = r * 0.75f,
            center = Offset(size.width * 0.88f, size.height * 0.82f),
        )
        val step = size.minDimension / 22f
        var x = 0f
        while (x < size.width) {
            drawLine(Color.White.copy(alpha = 0.022f), Offset(x, 0f), Offset(x, size.height), 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(Color.White.copy(alpha = 0.018f), Offset(0f, y), Offset(size.width, y), 1f)
            y += step
        }
    }
}

/** 游戏面板底板：圆角、渐变、内描边，像一块真的台面。 */
@Composable
fun GamePanel(
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF22314F), Color(0xFF172137)),
                ),
            )
            .padding(1.dp)
            .clip(RoundedCornerShape(corner - 1.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF202D49), Color(0xFF141D30)),
                ),
            ),
    ) { content() }
}

/** 得分胶囊：一枚小标签 + 一个等宽数字，安静但清楚。 */
@Composable
fun ScorePill(
    label: String,
    value: String,
    accent: Color = GamePalette.Gold,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = accent.copy(alpha = 0.85f), fontSize = 10.sp, letterSpacing = 0.5.sp)
        Spacer(Modifier.width(7.dp))
        Text(
            value,
            color = GamePalette.Text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
        )
    }
}

/** 标题行：一行亮色小标题 + 副标题，替代系统 TopAppBar 的白底黑字。 */
@Composable
fun GameHeader(
    title: String,
    subtitle: String,
    accent: Color = GamePalette.Sky,
    trailing: @Composable (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 4.dp, height = 20.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent),
            )
            Spacer(Modifier.width(9.dp))
            Text(title, color = GamePalette.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        Text(
            subtitle,
            color = GamePalette.TextDim,
            fontSize = 11.sp,
            modifier = Modifier.padding(start = 13.dp, top = 2.dp),
        )
    }
}

/** 方向键：圆角深底 + 高亮字，四个游戏共用一套手感。 */
@Composable
fun PadKey(
    label: String,
    onClick: () -> Unit,
    accent: Color = GamePalette.Sky,
    size: Dp = 58.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 20.sp,
) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF26344F), Color(0xFF1A2439))))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = accent, fontSize = fontSize, fontWeight = FontWeight.Bold)
    }
}

/** 深色舞台容器：背景 + 内容，内容用 Column 摆。 */
@Composable
fun GameStage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        GameBackdrop(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize(), content = content)
    }
}

// ---------------------------------------------------------------- 绘制工具

/** 立体方块：竖向渐变 + 顶部高光带 + 底部暗边 + 圆角描边。 */
fun DrawScope.glazeTile(
    topLeft: Offset,
    size: Size,
    color: Color,
    corner: Float = size.minDimension * 0.16f,
    highlight: Float = 0.26f,
) {
    val radius = CornerRadius(corner, corner)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(lerp(color, Color.White, 0.16f), color, lerp(color, Color.Black, 0.12f)),
            startY = topLeft.y,
            endY = topLeft.y + size.height,
        ),
        topLeft = topLeft,
        size = size,
        cornerRadius = radius,
    )
    // 顶部一道弧形高光
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = highlight), Color.Transparent),
            startY = topLeft.y,
            endY = topLeft.y + size.height * 0.5f,
        ),
        topLeft = Offset(topLeft.x + size.width * 0.08f, topLeft.y + size.height * 0.05f),
        size = Size(size.width * 0.84f, size.height * 0.40f),
        cornerRadius = CornerRadius(corner * 0.85f, corner * 0.85f),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.14f),
        topLeft = topLeft,
        size = size,
        cornerRadius = radius,
        style = Stroke(width = 1.2f),
    )
}

/** 立体棋子：径向渐变 + 内圈 + 左上高光点，像一颗压扁的玻璃弹珠。 */
fun DrawScope.disc(
    center: Offset,
    radius: Float,
    color: Color,
    dark: Boolean = false,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                lerp(color, Color.White, if (dark) 0.32f else 0.42f),
                color,
                lerp(color, Color.Black, 0.28f),
            ),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.34f),
            radius = radius * 1.35f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = lerp(color, Color.Black, 0.30f).copy(alpha = 0.55f),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.06f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.34f),
        radius = radius * 0.26f,
        center = Offset(center.x - radius * 0.32f, center.y - radius * 0.36f),
    )
}

/** 发光文本：先描一层同色低透明底，再叠主字，深色背景上更“亮”。 */
fun DrawScope.glowText(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    center: Offset,
    fontSize: Float,
    color: Color,
    weight: FontWeight = FontWeight.Bold,
) {
    val style = TextStyle(
        color = color,
        fontSize = fontSize.toSp(),
        fontWeight = weight,
    )
    val layout = textMeasurer.measure(text, style)
    val pos = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f)
    drawText(
        textMeasurer.measure(text, style.copy(color = color.copy(alpha = 0.35f))),
        topLeft = Offset(pos.x - 1.2f, pos.y - 1.2f),
    )
    drawText(layout, topLeft = pos)
}

/**
 * 粒子爆发：给一次「合并 / 消除 / 得分」配上碎屑。
 *
 * [trigger] 每次变化就重新放一轮；没有触发时什么都不画。
 */
@Composable
fun Burst(
    trigger: Int,
    origin: Offset,
    color: Color,
    modifier: Modifier = Modifier,
    count: Int = 14,
) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val seeds = remember(trigger) {
        List(count) {
            val angle = (it.toFloat() / count) * 6.2832f + Random.nextFloat() * 0.5f
            Triple(angle, 0.55f + Random.nextFloat() * 0.8f, 0.6f + Random.nextFloat() * 0.7f)
        }
    }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(620))
    }
    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val alpha = (1f - t) * (1f - t)
        val base = size.minDimension * 0.16f
        // origin 传 (0,0) 时默认从画布中心炸开
        val o = if (origin == Offset.Zero) Offset(size.width / 2f, size.height / 2f) else origin
        seeds.forEach { (angle, speed, scale) ->
            val d = base * speed * t
            val p = Offset(o.x + cos(angle) * d, o.y + sin(angle) * d - base * 0.25f * t)
            drawCircle(
                color = color.copy(alpha = 0.85f * alpha),
                radius = base * 0.10f * scale * (1f - t * 0.5f),
                center = p,
            )
        }
    }
}

/** 轻量「飘分」：+N 往上飘并淡出，用于合并/得分反馈。 */
@Composable
fun FloatingScore(
    trigger: Int,
    text: String,
    origin: Offset,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(720))
    }
    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val alpha = if (t < 0.2f) t / 0.2f else (1f - (t - 0.2f) / 0.8f)
        val style = TextStyle(
            color = color.copy(alpha = alpha.coerceIn(0f, 1f)),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        val layout = measurer.measure(text, style)
        val o = if (origin == Offset.Zero) Offset(size.width / 2f, size.height / 2f) else origin
        drawText(
            layout,
            topLeft = Offset(
                o.x - layout.size.width / 2f,
                o.y - 28.dp.toPx() * t - layout.size.height / 2f,
            ),
        )
    }
}
