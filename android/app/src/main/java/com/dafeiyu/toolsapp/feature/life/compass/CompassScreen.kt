package com.dafeiyu.toolsapp.feature.life.compass

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassScreen() {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val hasSensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }
    var azimuth by remember { mutableFloatStateOf(0f) }
    var lowAccuracy by remember { mutableStateOf(false) }
    var lat by remember { mutableDoubleStateOf(Double.NaN) }
    var lon by remember { mutableDoubleStateOf(Double.NaN) }

    DisposableEffect(hasSensor) {
        if (!hasSensor) return@DisposableEffect onDispose { }
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotation = FloatArray(9)
        val orientation = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotation, event.values)
                        SensorManager.getOrientation(rotation, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        azimuth = CompassKit.smooth(azimuth, deg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> System.arraycopy(event.values, 0, gravity, 0, 3)
                    Sensor.TYPE_MAGNETIC_FIELD -> System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                }
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) {
                    if (SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)) {
                        SensorManager.getOrientation(rotation, orientation)
                        azimuth = CompassKit.smooth(azimuth, Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    lowAccuracy = accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW ||
                        accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE
                }
            }
        }
        listOf(
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_MAGNETIC_FIELD,
        ).forEach { type ->
            sensorManager.getDefaultSensor(type)?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            runCatching {
                val last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (last != null) {
                    lat = last.latitude
                    lon = last.longitude
                }
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(CompassKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!hasSensor) {
                Card(Modifier.fillMaxWidth()) {
                    Text(CompassKit.NO_SENSOR, Modifier.padding(16.dp))
                }
                return@Column
            }
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(CompassKit.format(azimuth), style = MaterialTheme.typography.displaySmall)
                    Text(CompassKit.cardinal(azimuth), style = MaterialTheme.typography.titleLarge)
                    CompassDial(azimuth)
                }
            }
            if (lowAccuracy) {
                Text(CompassKit.ACCURACY_LOW, color = MaterialTheme.colorScheme.error)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(CompassKit.coordinateText(if (lat.isNaN()) null else lat, if (lon.isNaN()) null else lon))
                if (lat.isNaN()) {
                    TextButton(onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                            runCatching {
                                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let {
                                    lat = it.latitude
                                    lon = it.longitude
                                }
                            }
                        } else {
                            locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    }) { Text(CompassKit.LOCATION_PERMISSION) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(CompassKit.FUNC_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(CompassKit.HINT, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun CompassDial(azimuth: Float) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val radius = size.minDimension / 2f * 0.9f
        val center = Offset(size.width / 2f, size.height / 2f)
        rotate(-azimuth, center) {
            drawCircle(Color(0xFFE0E0E0), radius, center)
            drawCircle(Color(0xFF9E9E9E), radius, center, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
            for (i in 0 until 36) {
                val angle = Math.toRadians(i * 10.0)
                val long = i % 9 == 0
                val inner = if (long) radius * 0.8f else radius * 0.9f
                drawLine(
                    if (long) Color(0xFF616161) else Color(0xFFBDBDBD),
                    Offset(center.x + sin(angle).toFloat() * inner, center.y - cos(angle).toFloat() * inner),
                    Offset(center.x + sin(angle).toFloat() * radius, center.y - cos(angle).toFloat() * radius),
                    strokeWidth = if (long) 4f else 2f,
                )
            }
            drawLine(
                Color(0xFFD32F2F),
                Offset(center.x, center.y - radius * 0.7f),
                Offset(center.x, center.y - radius * 0.95f),
                strokeWidth = 6f,
            )
        }
        drawLine(
            Color(0xFF1976D2),
            Offset(center.x, center.y - radius - 8f),
            Offset(center.x, center.y - radius + 14f),
            strokeWidth = 6f,
        )
    }
}
