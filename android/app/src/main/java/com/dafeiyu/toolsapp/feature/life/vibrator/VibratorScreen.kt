package com.dafeiyu.toolsapp.feature.life.vibrator

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibratorScreen() {
    val context = LocalContext.current
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
    val hasVibrator = remember { vibrator.hasVibrator() }
    val hasAmplitude = remember { Build.VERSION.SDK_INT >= 26 && vibrator.hasAmplitudeControl() }
    var intensity by remember { mutableFloatStateOf(0.7f) }
    var active by remember { mutableStateOf("") }
    var timedSeconds by remember { mutableIntStateOf(5) }
    var frequency by remember { mutableIntStateOf(3) }
    var duty by remember { mutableIntStateOf(30) }

    fun amplitude(): Int =
        if (hasAmplitude) (intensity * 255).toInt().coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE

    fun vibrate(timings: LongArray, repeat: Int, label: String) {
        if (Build.VERSION.SDK_INT < 26) {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, repeat)
            active = label
            return
        }
        val amps = if (hasAmplitude) IntArray(timings.size) { i ->
            if (i % 2 == 1) amplitude() else 0
        } else null
        val effect = if (hasAmplitude && amps != null) {
            VibrationEffect.createWaveform(timings, amps, repeat)
        } else {
            VibrationEffect.createWaveform(timings, repeat)
        }
        vibrator.vibrate(effect)
        active = label
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { vibrator.cancel() }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(VibratorKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!hasVibrator) {
                Card(Modifier.fillMaxWidth()) {
                    Text(VibratorKit.UNSUPPORTED, Modifier.padding(16.dp))
                }
                return@Column
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(VibratorKit.INTENSITY, style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0.1f..1f,
                        enabled = hasAmplitude,
                    )
                    Text(
                        VibratorKit.CURRENT + (if (hasAmplitude) "${(intensity * 100).toInt()}%" else VibratorKit.NO_AMPLITUDE),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (active.isNotBlank()) {
                        Text(active, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(VibratorKit.ENDLESS_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(VibratorKit.ENDLESS_DESC, style = MaterialTheme.typography.bodySmall)
                    Text(VibratorKit.ENDLESS_NOTE, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = {
                        val timings = longArrayOf(0, 2000)
                        vibrate(timings, 0, VibratorKit.ENDLESS_ACTIVE)
                    }) { Text(VibratorKit.START_ENDLESS) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(VibratorKit.RHYTHM_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(VibratorKit.RHYTHM_DESC, style = MaterialTheme.typography.bodySmall)
                    VibratorKit.PATTERNS.forEach { pattern ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = active == pattern.name,
                                onClick = {
                                    vibrate(
                                        pattern.timings,
                                        if (pattern.repeat) 0 else -1,
                                        pattern.name,
                                    )
                                },
                                label = { Text(pattern.name) },
                            )
                            Text(
                                pattern.desc,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(VibratorKit.TIMED_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(VibratorKit.TIMED_DESC, style = MaterialTheme.typography.bodySmall)
                    Text("$timedSeconds s", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = timedSeconds.toFloat(),
                        onValueChange = { timedSeconds = it.toInt().coerceAtLeast(1) },
                        valueRange = 1f..30f,
                    )
                    Button(onClick = {
                        vibrate(VibratorKit.timedPattern(timedSeconds), -1, "$timedSeconds s")
                    }) { Text(VibratorKit.START_TIMED) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(VibratorKit.FREQ_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(VibratorKit.FREQ_DESC, style = MaterialTheme.typography.bodySmall)
                    Text("频率 $frequency Hz · 占空比 $duty%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = frequency.toFloat(),
                        onValueChange = { frequency = it.toInt().coerceIn(1, 10) },
                        valueRange = 1f..10f,
                    )
                    Slider(
                        value = duty.toFloat(),
                        onValueChange = { duty = it.toInt().coerceIn(10, 90) },
                        valueRange = 10f..90f,
                    )
                    Button(onClick = {
                        vibrate(VibratorKit.frequencyPattern(frequency, duty), 0, "频率 $frequency Hz")
                    }) { Text(VibratorKit.START_FREQ) }
                }
            }
            OutlinedButton(
                onClick = {
                    runCatching { vibrator.cancel() }
                    active = ""
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(VibratorKit.STOP) }
        }
    }
}
