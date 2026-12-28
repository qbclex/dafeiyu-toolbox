package com.dafeiyu.toolsapp.feature.tools.time

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** 秒表 —— `vp5.m` 主界面：60 刻度环 + 分针进度弧 + 计次列表。 */
@Composable
fun StopwatchScreen() {
    var state by remember { mutableStateOf(StopwatchState()) }
    var lastTick by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(state.running) {
        if (state.running) {
            lastTick = System.currentTimeMillis()
            while (true) {
                delay(16)
                val now = System.currentTimeMillis()
                state = state.copy(elapsedMillis = state.elapsedMillis + (now - lastTick))
                lastTick = now
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("秒表") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                val accent = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.surfaceVariant
                val fraction = StopwatchCore.minuteFraction(state.elapsedMillis, state.running)
                Canvas(Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val inner = radius * 0.82f
                    for (i in 0 until StopwatchCore.TICKS) {
                        val angle = Math.toRadians(i * 6.0 - 90.0)
                        val major = StopwatchCore.isMajorTick(i)
                        val outer = Offset(
                            center.x + (radius * cos(angle)).toFloat(),
                            center.y + (radius * sin(angle)).toFloat(),
                        )
                        val innerPoint = Offset(
                            center.x + ((radius - if (major) 16.dp.toPx() else 8.dp.toPx()) * cos(angle)).toFloat(),
                            center.y + ((radius - if (major) 16.dp.toPx() else 8.dp.toPx()) * sin(angle)).toFloat(),
                        )
                        drawLine(
                            color = if (major) accent else track,
                            start = innerPoint,
                            end = outer,
                            strokeWidth = if (major) 3.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(color = track, radius = inner - 18.dp.toPx(), style = Stroke(6.dp.toPx()))
                    if (fraction > 0f) {
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = fraction * 360f,
                            useCenter = false,
                            topLeft = Offset(center.x - (inner - 18.dp.toPx()), center.y - (inner - 18.dp.toPx())),
                            size = androidx.compose.ui.geometry.Size((inner - 18.dp.toPx()) * 2f, (inner - 18.dp.toPx()) * 2f),
                            style = Stroke(6.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        StopwatchCore.display(state.elapsedMillis),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp,
                    )
                    Text(state.statusText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { state = state.copy(elapsedMillis = 0L, running = false, laps = emptyList()) },
                ) { Text("重置") }
                Button(
                    onClick = { state = state.copy(running = !state.running) },
                ) { Text(if (state.running) StopwatchCore.PAUSE else StopwatchCore.START) }
                OutlinedButton(
                    onClick = { state = StopwatchCore.withLap(state) },
                    enabled = state.elapsedMillis > 0L,
                ) { Text("计次") }
            }

            HorizontalDivider()
            Text(StopwatchCore.LAP_SECTION_TITLE, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            if (state.laps.isEmpty()) {
                Text(
                    StopwatchCore.LAP_EMPTY,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth()) {
                    itemsIndexed(state.laps.asReversed()) { index, lapMillis ->
                        val title = StopwatchCore.lapTitle(state.laps.size, index)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(title, style = MaterialTheme.typography.bodyMedium)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    StopwatchCore.lapMillis(lapMillis),
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    StopwatchCore.lapDeltaText(lapMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
