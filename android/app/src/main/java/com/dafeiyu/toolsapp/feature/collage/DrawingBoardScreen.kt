package com.dafeiyu.toolsapp.feature.collage

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DrawStroke(
    val points: MutableList<Offset> = mutableListOf(),
    val color: Color = Color.Black,
    val width: Float = 6f,
    val eraser: Boolean = false,
)

/** 画板 —— `xj3.c`：画笔/马克笔/橡皮 · 对称绘画 · 撤销导出。 */
@Composable
fun DrawingBoardScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var strokes by remember { mutableStateOf(listOf<DrawStroke>()) }
    var color by remember { mutableStateOf(Color.Black) }
    var width by remember { mutableStateOf(6f) }
    var eraser by remember { mutableStateOf(false) }
    var mirror by remember { mutableStateOf(false) }

    fun export() {
        scope.launch {
            val bmp = withContext(Dispatchers.Default) { renderBoard(strokes, mirror, 1080, 1440) }
            val bytes = ImageIo.encode(bmp, Bitmap.CompressFormat.PNG, 100)
            val saved = ImageIo.saveImage(context, "drawing_${System.currentTimeMillis()}.png", "image/png", bytes)
            toast(context, if (saved != null) "已保存到相册/大肥鱼" else "保存失败")
            bmp.recycle()
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("画板") }, actions = {
            TextButton(onClick = { if (strokes.isNotEmpty()) strokes = strokes.dropLast(1) }) { Text("撤销") }
            TextButton(onClick = { strokes = emptyList() }) { Text("清空") }
            TextButton(onClick = { export() }) { Text("导出") }
        })
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CollageKit.BRUSH_COLORS.forEach { argb ->
                    Box(
                        Modifier.padding(2.dp).size(26.dp).clip(CircleShape)
                            .background(Color(argb))
                            .clickable {
                                color = Color(argb)
                                eraser = false
                            },
                    )
                }
            }
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = eraser, onClick = { eraser = !eraser }, label = { Text("橡皮") })
                FilterChip(selected = mirror, onClick = { mirror = !mirror }, label = { Text("对称") })
                Text("粗细 ${width.toInt()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 12.dp))
            }
            Slider(
                value = width,
                onValueChange = { width = it },
                valueRange = CollageKit.BRUSH_MIN..CollageKit.BRUSH_MAX,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Box(Modifier.fillMaxWidth().aspectRatio(0.75f).padding(12.dp).background(Color.White)) {
                Canvas(
                    Modifier.fillMaxSize().pointerInput(eraser, color, width) {
                        detectDragGestures(
                            onDragStart = { start ->
                                strokes = strokes + DrawStroke(
                                    points = mutableListOf(start),
                                    color = color,
                                    width = width,
                                    eraser = eraser,
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val last = strokes.lastOrNull() ?: return@detectDragGestures
                                val updated = last.copy(points = (last.points + change.position).toMutableList())
                                strokes = strokes.dropLast(1) + updated
                            },
                        )
                    },
                ) {
                    strokes.forEach { stroke ->
                        val paintColor = if (stroke.eraser) Color.White else stroke.color
                        if (stroke.points.size > 1) {
                            for (i in 1 until stroke.points.size) {
                                drawLine(
                                    color = paintColor,
                                    start = stroke.points[i - 1],
                                    end = stroke.points[i],
                                    strokeWidth = stroke.width * 2,
                                    cap = StrokeCap.Round,
                                )
                                if (mirror) {
                                    val w = size.width
                                    drawLine(
                                        color = paintColor,
                                        start = Offset(w - stroke.points[i - 1].x, stroke.points[i - 1].y),
                                        end = Offset(w - stroke.points[i].x, stroke.points[i].y),
                                        strokeWidth = stroke.width * 2,
                                        cap = StrokeCap.Round,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Text(
                CollageKit.EXPORT_NOTICE,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

private fun renderBoard(strokes: List<DrawStroke>, mirror: Boolean, width: Int, height: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val scaleX = width / 900f
    val scaleY = height / 1200f
    for (stroke in strokes) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (stroke.eraser) android.graphics.Color.WHITE else stroke.color.toArgb()
            strokeWidth = stroke.width * 2 * scaleX
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        for (i in 1 until stroke.points.size) {
            val a = stroke.points[i - 1]
            val b = stroke.points[i]
            canvas.drawLine(a.x * scaleX, a.y * scaleY, b.x * scaleX, b.y * scaleY, paint)
            if (mirror) {
                canvas.drawLine(
                    width - a.x * scaleX, a.y * scaleY,
                    width - b.x * scaleX, b.y * scaleY, paint,
                )
            }
        }
    }
    return bitmap
}
