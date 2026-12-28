package com.dafeiyu.toolsapp.feature.life.ruler

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulerScreen() {
    var scale by remember { mutableFloatStateOf(1f) }
    var scaleIndex by remember { mutableIntStateOf(0) }
    val densityDpi = LocalContext.current.resources.displayMetrics.densityDpi
    val inches = scaleIndex == 1

    Scaffold(topBar = { TopAppBar(title = { Text(RulerKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RulerKit.SCALES.forEachIndexed { index, label ->
                    FilterChip(
                        selected = scaleIndex == index,
                        onClick = { scaleIndex = index },
                        label = { Text(label) },
                    )
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(RulerKit.MEASURE_HINT, style = MaterialTheme.typography.bodySmall)
                    RulerCanvas(
                        densityDpi = densityDpi,
                        scale = scale,
                        inches = inches,
                    )
                }
            }
            Column {
                Text(RulerKit.CALIBRATION + " · " + RulerKit.calibrateText(scale))
                Slider(
                    value = scale,
                    onValueChange = { scale = it },
                    valueRange = 0.5f..1.5f,
                )
                TextButton(onClick = { scale = 1f }) { Text(RulerKit.RESET) }
            }
            Text(RulerKit.HINT, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RulerCanvas(densityDpi: Int, scale: Float, inches: Boolean) {
    val perUnit = RulerKit.pixelsPerUnit(densityDpi, scale, inches)
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.DKGRAY
        textSize = 26f
        isAntiAlias = true
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(Color(0xFFFFF8E1)),
    ) {
        val unit = perUnit
        val total = RulerKit.totalUnits(size.width, unit)
        for (i in 0..total) {
            val x = i * unit
            drawLine(Color(0xFF5D4037), Offset(x, 0f), Offset(x, size.height * 0.55f), 3f)
            val half = x + unit / 2f
            if (half < size.width) {
                drawLine(Color(0xFF8D6E63), Offset(half, 0f), Offset(half, size.height * 0.28f), 2f)
            }
            for (m in 1 until 10) {
                val mx = x + unit * m / 10f
                if (mx < size.width) {
                    drawLine(Color(0xFFBCAAA4), Offset(mx, 0f), Offset(mx, size.height * 0.12f), 1f)
                }
            }
            if (x + 60f < size.width) {
                drawContext.canvas.nativeCanvas.drawText(
                    RulerKit.label(i, inches),
                    x + 6f,
                    size.height * 0.75f,
                    paint,
                )
            }
        }
        drawLine(Color(0xFF5D4037), Offset(0f, 2f), Offset(size.width, 2f), 4f)
    }
}
