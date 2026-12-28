package com.dafeiyu.toolsapp.feature.life.focus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class FocusPhase { SETUP, MEMORIZE, MOVING, PICK, DONE }

private data class Ball(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val target: Boolean,
    val selected: Boolean = false,
)

@Composable
fun FocusScreen() {
    var ballCount by remember { mutableStateOf(12) }
    var targetCount by remember { mutableStateOf(4) }
    var phase by remember { mutableStateOf(FocusPhase.SETUP) }
    var balls by remember { mutableStateOf<List<Ball>>(emptyList()) }
    var hits by remember { mutableStateOf(0) }
    var best by remember { mutableStateOf(0) }
    val random = remember { Random(System.currentTimeMillis()) }

    fun start() {
        val n = FocusKit.clampBalls(ballCount)
        val k = FocusKit.clampTargets(targetCount, n)
        val targets = (0 until n).shuffled(random).take(k).toSet()
        balls = List(n) { i ->
            Ball(
                x = random.nextFloat() * 0.8f + 0.1f,
                y = random.nextFloat() * 0.8f + 0.1f,
                vx = (random.nextFloat() - 0.5f) * 0.5f,
                vy = (random.nextFloat() - 0.5f) * 0.5f,
                target = i in targets,
            )
        }
        hits = 0
        phase = FocusPhase.MEMORIZE
    }

    LaunchedEffect(phase) {
        when (phase) {
            FocusPhase.MEMORIZE -> {
                delay(2000)
                phase = FocusPhase.MOVING
            }
            FocusPhase.MOVING -> {
                val end = System.currentTimeMillis() + 6000
                var last = withFrameNanos { it }
                while (System.currentTimeMillis() < end) {
                    val now = withFrameNanos { it }
                    val dt = ((now - last) / 1_000_000_000.0).toFloat().coerceAtMost(0.05f)
                    last = now
                    balls = balls.map { b ->
                        var x = b.x + b.vx * dt
                        var y = b.y + b.vy * dt
                        var vx = b.vx
                        var vy = b.vy
                        if (x < 0.06f || x > 0.94f) {
                            vx = -vx
                            x = x.coerceIn(0.06f, 0.94f)
                        }
                        if (y < 0.06f || y > 0.94f) {
                            vy = -vy
                            y = y.coerceIn(0.06f, 0.94f)
                        }
                        b.copy(x = x, y = y, vx = vx, vy = vy)
                    }
                }
                phase = FocusPhase.PICK
            }
            else -> Unit
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(FocusKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (phase == FocusPhase.SETUP) {
                Text(FocusKit.HOW, style = MaterialTheme.typography.bodySmall)
                Text(FocusKit.BALLS + "：" + ballCount, style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = ballCount.toFloat(),
                    onValueChange = {
                        ballCount = it.toInt()
                        targetCount = FocusKit.clampTargets(targetCount, ballCount)
                    },
                    valueRange = FocusKit.MIN_BALLS.toFloat()..FocusKit.MAX_BALLS.toFloat(),
                    steps = FocusKit.MAX_BALLS - FocusKit.MIN_BALLS - 1,
                )
                Text(FocusKit.TARGETS + "：" + targetCount, style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = targetCount.toFloat(),
                    onValueChange = { targetCount = FocusKit.clampTargets(it.toInt(), ballCount) },
                    valueRange = FocusKit.MIN_TARGETS.toFloat()..(ballCount - 1).coerceAtLeast(FocusKit.MIN_TARGETS).toFloat(),
                    steps = 0,
                )
                Text(FocusKit.BEST + "：" + best, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { start() }) { Text(FocusKit.START) }
                return@Column
            }

            Text(
                when (phase) {
                    FocusPhase.MEMORIZE -> FocusKit.MEMORIZE
                    FocusPhase.MOVING -> FocusKit.MOVING
                    FocusPhase.PICK -> FocusKit.PICK
                    else -> ""
                },
                style = MaterialTheme.typography.titleSmall,
            )

            Canvas(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .pointerInput(phase, balls) {
                        detectTapGestures { offset ->
                            if (phase != FocusPhase.PICK) return@detectTapGestures
                            val nx = offset.x / size.width
                            val ny = offset.y / size.height
                            val idx = balls.indices.minByOrNull { i ->
                                val b = balls[i]
                                (b.x - nx) * (b.x - nx) + (b.y - ny) * (b.y - ny)
                            } ?: return@detectTapGestures
                            val b = balls[idx]
                            val dist = (b.x - nx) * (b.x - nx) + (b.y - ny) * (b.y - ny)
                            if (dist < 0.008f) {
                                balls = balls.toMutableList().also { list ->
                                    list[idx] = b.copy(selected = !b.selected)
                                }
                            }
                        }
                    },
            ) {
                val radius = size.minDimension * 0.045f
                for (b in balls) {
                    val isTargetVisible = b.target && phase == FocusPhase.MEMORIZE
                    val color = when {
                        isTargetVisible -> Color(0xFFE74C3C)
                        b.selected -> Color(0xFFF1C40F)
                        phase == FocusPhase.PICK || phase == FocusPhase.DONE -> Color(0xFF3498DB)
                        else -> Color(0xFF3498DB)
                    }
                    drawCircle(color, radius, Offset(b.x * size.width, b.y * size.height))
                }
            }

            if (phase == FocusPhase.PICK) {
                Button(onClick = {
                    hits = balls.count { it.target && it.selected }
                    best = maxOf(best, hits)
                    phase = FocusPhase.DONE
                }) { Text(FocusKit.CONFIRM) }
            }
            if (phase == FocusPhase.DONE) {
                Text(FocusKit.hitText(hits, balls.count { it.target }), style = MaterialTheme.typography.titleMedium)
                Text(FocusKit.BEST + "：" + best, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { phase = FocusPhase.SETUP }) { Text(FocusKit.AGAIN) }
            }
        }
    }
}
