package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * 无缝循环的相位（0..1）。所有小动效都用同一条时间轴，
 * 一个周期结束回到起点，观感上不会「跳一下」。
 */
@Composable
private fun mascotPhase(periodMs: Int): Float {
    val transition = rememberInfiniteTransition(label = "mascot")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mascotPhase",
    )
    return phase
}

private fun wave(phase: Float, offset: Float = 0f): Float =
    sin((phase + offset) * 2f * PI.toFloat())

/** 鲸鱼娘头像：呼吸起伏 + 轻微上下浮动 + 水面上浮的气泡。 */
@Composable
fun AnimatedWhaleGirlFace(
    size: Dp,
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    bubbles: Boolean = true,
) {
    val phase = mascotPhase(5200)
    val s = wave(phase)
    val breathe = 1f + 0.018f * s
    val lift = -3f * s

    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner)),
    ) {
        if (bubbles) BubbleField(phase, FishColors.SeaLight, 3)
        Image(
            painter = painterResource(R.drawable.dafeiyu_girl_face),
            contentDescription = "大肥鱼鲸鱼娘",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                    translationY = lift.dp.toPx()
                },
        )
        // 一层很淡的「水光」横扫，强化“活的”感觉
        Canvas(Modifier.fillMaxSize()) {
            val p = (phase * 2f) % 1f
            val side = this.size.width
            val bandX = side * (p * 1.6f - 0.3f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                    start = Offset(bandX - side * 0.35f, 0f),
                    end = Offset(bandX + side * 0.35f, side * 0.6f),
                ),
            )
        }
    }
}

/** 胖鲸：上下游动 + 尾巴轻摆（整体小幅旋转）+ 吐泡泡。 */
@Composable
fun AnimatedWhale(
    size: Dp,
    modifier: Modifier = Modifier,
    phasePeriod: Int = 4200,
) {
    val phase = mascotPhase(phasePeriod)
    val s = wave(phase)
    val bob = -5f * s
    val tilt = 3.2f * s
    Box(modifier.size(size)) {
        BubbleField(phase, FishColors.SeaDeep, 4)
        Image(
            painter = painterResource(R.drawable.dafeiyu_mascot),
            contentDescription = "大肥鱼",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = bob.dp.toPx()
                    rotationZ = tilt
                    scaleX = 1f + 0.012f * s
                    scaleY = 1f - 0.012f * s
                },
        )
    }
}

/** 上浮气泡：每颗气泡用相位错开，循环无缝。 */
@Composable
private fun BubbleField(phase: Float, tint: Color, count: Int) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        for (i in 0 until count) {
            val p = ((phase + i / count.toFloat()) % 1f)
            val x = w * (0.24f + 0.19f * i) + wave(phase, i * 0.21f) * w * 0.05f
            val y = h * (0.96f - p * 0.78f)
            val alpha = (1f - p).coerceIn(0f, 1f) * 0.55f
            val r = w * (0.022f + 0.012f * i)
            drawCircle(color = tint.copy(alpha = alpha), radius = r, center = Offset(x, y))
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.7f),
                radius = r * 0.42f,
                center = Offset(x - r * 0.3f, y - r * 0.3f),
            )
        }
    }
}
