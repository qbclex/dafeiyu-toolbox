package com.dafeiyu.toolsapp.feature.life.slope

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlopeGaugeScreen() {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var pitch by remember { mutableFloatStateOf(0f) }
    var roll by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        if (sensor == null) return@DisposableEffect onDispose { }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                pitch = pitch * 0.8f + SlopeKit.pitchDegrees(x, y, z) * 0.2f
                roll = roll * 0.8f + SlopeKit.rollDegrees(x, y, z) * 0.2f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val level = SlopeKit.isLevel(pitch, roll)

    Scaffold(topBar = { TopAppBar(title = { Text(SlopeKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sensor == null) {
                Card(Modifier.fillMaxWidth()) { Text(SlopeKit.NO_SENSOR, Modifier.padding(16.dp)) }
                return@Column
            }
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        if (level) SlopeKit.LEVELED else "${SlopeKit.format(pitch)} / ${SlopeKit.format(roll)}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (level) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "俯仰 " + SlopeKit.format(pitch) + " · 横滚 " + SlopeKit.format(roll),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    SlopeBubble(pitch, roll)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(SlopeKit.FUNC_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(SlopeKit.FUNC_TEXT, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SlopeBubble(pitch: Float, roll: Float) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val radius = size.minDimension / 2f * 0.8f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFFE8F5E9), radius, center)
        drawCircle(Color(0xFF81C784), radius, center, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
        drawCircle(Color(0xFFC8E6C9), radius * 0.35f, center)
        drawCircle(Color(0xFF66BB6A), radius * 0.35f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
        drawLine(Color(0xFFA5D6A7), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1.5f)
        drawLine(Color(0xFFA5D6A7), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1.5f)
        val maxDeg = 30f
        val px = (roll / maxDeg).coerceIn(-1f, 1f) * radius * 0.9f
        val py = (pitch / maxDeg).coerceIn(-1f, 1f) * radius * 0.9f
        val bubble = Offset(center.x + px, center.y + py)
        drawCircle(Color(0x332E7D32), radius * 0.18f, bubble)
        drawCircle(Color(0xFF2E7D32), radius * 0.12f, bubble)
        val angle = Math.toRadians(roll.toDouble() * -1.0)
        drawLine(
            Color(0xFF1B5E20),
            Offset(center.x - cos(angle).toFloat() * radius, center.y - sin(angle).toFloat() * radius),
            Offset(center.x + cos(angle).toFloat() * radius, center.y + sin(angle).toFloat() * radius),
            2f,
        )
    }
}
