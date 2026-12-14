package com.dafeiyu.toolsapp.feature.tools.generate.bead

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo

@Composable
fun BeadScreen() {
    val context = LocalContext.current
    var grid by remember { mutableIntStateOf(32) }
    var error by remember { mutableStateOf<String?>(null) }
    var source by remember { mutableStateOf<Pair<IntArray, Pair<Int, Int>>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        try {
            val bitmap = ImageIo.loadBitmap(context, uri)
            if (bitmap == null) {
                error = BeadKit.DECODE_FAIL
            } else {
                source = ImageIo.toPixels(bitmap) to (bitmap.width to bitmap.height)
            }
        } catch (t: Throwable) {
            error = BeadKit.READ_FAIL
        }
    }

    val pattern = remember(source, grid) {
        source?.let { (pixels, size) ->
            val (w, h) = size
            BeadKit.quantize(pixels, w, h, grid)
        }
    }
    val bitmap = remember(pattern) { pattern?.let { renderPattern(it) } }

    GenScaffold(BeadKit.TITLE) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(BeadKit.PICK)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (source == null && error == null) {
                Text(BeadKit.EMPTY, style = MaterialTheme.typography.bodyMedium)
            }
            Text("${BeadKit.GRID}：$grid", style = MaterialTheme.typography.bodyMedium)
            Slider(value = grid.toFloat(), onValueChange = { grid = it.toInt() }, valueRange = 16f..64f, steps = 47)
            Text(BeadKit.NOTE, style = MaterialTheme.typography.bodySmall)
            if (bitmap != null && pattern != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = BeadKit.TITLE,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("用量清单（共 ${pattern.grid * pattern.grid} 格）", style = MaterialTheme.typography.titleSmall)
                pattern.usage.forEach { (color, count) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(20.dp)
                                .background(ComposeColor(0xFF000000.toInt() or color.rgb), CircleShape),
                        )
                        Text(
                            "  ${color.code} ${color.name}  ${BeadKit.hex(color)}  ×$count 格",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                TextButton(onClick = {
                    ImageIo.saveImage(
                        context,
                        "bead_pattern_${grid}.png",
                        "image/png",
                        ImageIo.encode(bitmap, Bitmap.CompressFormat.PNG, 100),
                    )
                }) {
                    Text(BeadKit.EXPORT)
                }
            }
        }
    }
}

private fun renderPattern(pattern: BeadKit.Pattern): Bitmap {
    val n = pattern.grid
    val cell = (720 / n).coerceAtLeast(8)
    val pad = 20
    val size = n * cell + pad * 2
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)
    val fill = Paint()
    val line = Paint().apply {
        color = Color.parseColor("#33000000")
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
    for (y in 0 until n) {
        for (x in 0 until n) {
            val color = pattern.cells[y * n + x].color
            fill.color = 0xFF000000.toInt() or color.rgb
            val left = (pad + x * cell).toFloat()
            val top = (pad + y * cell).toFloat()
            canvas.drawRect(left, top, left + cell, top + cell, fill)
            canvas.drawRect(left, top, left + cell, top + cell, line)
        }
    }
    return bitmap
}
