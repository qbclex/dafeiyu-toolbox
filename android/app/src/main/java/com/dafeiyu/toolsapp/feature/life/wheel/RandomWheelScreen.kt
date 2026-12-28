package com.dafeiyu.toolsapp.feature.life.wheel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.random.Random

@Composable
fun RandomWheelScreen() {
    val options = remember { mutableStateListOf<String>() }
    var draft by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var spinning by remember { mutableStateOf(false) }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    fun spin() {
        if (options.isEmpty() || spinning) return
        spinning = true
        result = null
        val index = Random.nextInt(options.size)
        val target = WheelKit.targetAngle(index, options.size)
        scope.launch {
            rotation.animateTo(target, tween(3200))
            result = options[WheelKit.angleIndex(rotation.value, options.size)]
            spinning = false
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(WheelKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = minOf(cx, cy) * 0.92f
                rotate(rotation.value, Offset(cx, cy)) {
                    if (options.isEmpty()) {
                        drawCircle(Color(0xFFE0E0E0), radius, Offset(cx, cy))
                    } else {
                        val sweep = 360f / options.size
                        options.forEachIndexed { index, label ->
                            val color = Color.hsv((index * 360f / options.size) % 360f, 0.55f, 0.92f)
                            drawArc(
                                color = color,
                                startAngle = -90f + index * sweep,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(cx - radius, cy - radius),
                                size = Size(radius * 2, radius * 2),
                            )
                            val angle = (-90f + (index + 0.5f) * sweep) * PI.toFloat() / 180f
                            val tx = cx + radius * 0.62f * kotlin.math.cos(angle)
                            val ty = cy + radius * 0.62f * kotlin.math.sin(angle)
                            drawContext.canvas.nativeCanvas.apply {
                                save()
                                rotate(angle * 180f / PI.toFloat() + 90f, tx, ty)
                                val paint = android.graphics.Paint().apply {
                                    setColor(android.graphics.Color.rgb(40, 40, 40))
                                    textSize = with(density) { 13.dp.toPx() }
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    isAntiAlias = true
                                }
                                drawText(label.take(8), tx, ty + paint.textSize / 3f, paint)
                                restore()
                            }
                        }
                    }
                }
                drawCircle(Color.White, radius * 0.10f, Offset(cx, cy))
                val pointer = android.graphics.Paint().apply {
                    color = android.graphics.Color.rgb(220, 60, 60)
                    isAntiAlias = true
                }
                drawContext.canvas.nativeCanvas.apply {
                    val path = android.graphics.Path().apply {
                        moveTo(cx, cy - radius - 8f)
                        lineTo(cx - radius * 0.06f, cy - radius + radius * 0.09f)
                        lineTo(cx + radius * 0.06f, cy - radius + radius * 0.09f)
                        close()
                    }
                    drawPath(path, pointer)
                }
            }
            Text(
                result ?: WheelKit.RESULT,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Button(onClick = { spin() }, enabled = options.isNotEmpty() && !spinning) {
                Text(WheelKit.SPIN)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(20) },
                    label = { Text(WheelKit.ADD) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            if (options.size >= WheelKit.MAX) {
                                result = WheelKit.MAX_HINT
                            } else {
                                options.add(draft.trim())
                                draft = ""
                            }
                        }
                    },
                    enabled = !spinning,
                ) { Text("添加") }
            }
            if (options.isEmpty()) {
                Text(WheelKit.EMPTY, style = MaterialTheme.typography.bodySmall)
            }
            options.forEachIndexed { index, label ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(label)
                    TextButton(onClick = { if (!spinning) options.removeAt(index) }) { Text("删除") }
                }
            }
        }
    }
}
