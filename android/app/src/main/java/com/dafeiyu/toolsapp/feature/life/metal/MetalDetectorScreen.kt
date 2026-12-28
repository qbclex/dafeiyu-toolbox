package com.dafeiyu.toolsapp.feature.life.metal

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetalDetectorScreen() {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }
    var magnitude by remember { mutableFloatStateOf(0f) }
    var baseline by remember { mutableFloatStateOf(-1f) }
    var threshold by remember { mutableFloatStateOf(15f) }
    var samples by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        if (sensor == null) return@DisposableEffect onDispose { }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val m = MetalKit.magnitude(event.values[0], event.values[1], event.values[2])
                magnitude = m
                if (baseline < 0f || samples < 10) {
                    baseline = if (baseline < 0f) m else (baseline * 0.9f + m * 0.1f)
                }
                samples++
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(MetalKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sensor == null) {
                Card(Modifier.fillMaxWidth()) { Text(MetalKit.NO_SENSOR, Modifier.padding(16.dp)) }
                return@Column
            }
            val alert = baseline >= 0f && MetalKit.isAlert(magnitude, baseline, threshold)
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        MetalKit.format(magnitude) + MetalKit.UNIT,
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(
                        if (alert) MetalKit.ALERT else MetalKit.NORMAL,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFE0E0E0)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(
                                    if (baseline < 0f) 0f
                                    else MetalKit.progress(magnitude, baseline, threshold),
                                )
                                .height(14.dp)
                                .background(if (alert) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)),
                        )
                    }
                    if (baseline >= 0f) {
                        Text(
                            MetalKit.BASELINE + " " + MetalKit.format(baseline) + MetalKit.UNIT +
                                " · " + MetalKit.CURRENT + " " + MetalKit.format(MetalKit.delta(magnitude, baseline)) + MetalKit.UNIT,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            Column {
                Text(MetalKit.THRESHOLD + " · " + MetalKit.format(threshold) + MetalKit.UNIT)
                Slider(
                    value = threshold,
                    onValueChange = {
                        threshold = it
                        samples = 0
                        baseline = magnitude
                    },
                    valueRange = 5f..50f,
                )
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(MetalKit.FUNC_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(MetalKit.FUNC_TEXT, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
