package com.dafeiyu.toolsapp.feature.media.metro

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetronomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bpm by remember { mutableIntStateOf(120) }
    var beats by remember { mutableIntStateOf(4) }
    var playing by remember { mutableStateOf(false) }
    var beat by remember { mutableIntStateOf(0) }
    var soundOn by remember { mutableStateOf(true) }
    var vibrateOn by remember { mutableStateOf(false) }

    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    LaunchedEffect(playing, bpm, beats) {
        if (!playing) return@LaunchedEffect
        beat = 0
        while (true) {
            val accent = MetronomeKit.isAccent(beat)
            if (soundOn) {
                val samples = tickSamples(accent)
                scope.launch(Dispatchers.Default) { playTick(samples) }
            }
            if (vibrateOn) {
                if (Build.VERSION.SDK_INT >= 26) {
                    vibrator.vibrate(VibrationEffect.createOneShot(if (accent) 40 else 20, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(20)
                }
            }
            beat = (beat + 1) % beats
            delay(MetronomeKit.intervalMs(bpm))
        }
    }

    val angle by animateFloatAsState(
        targetValue = if (beat % 2 == 0) -28f else 28f,
        animationSpec = tween(durationMillis = (MetronomeKit.intervalMs(bpm) * 0.8).toInt().coerceIn(80, 800)),
        label = "needle",
    )

    Scaffold(topBar = { TopAppBar(title = { Text(MetronomeKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.size(220.dp)) {
                val center = Offset(size.width / 2, size.height * 0.82f)
                drawCircle(Color(0xFF263238), radius = size.width * 0.46f, center = Offset(size.width / 2, size.height * 0.42f))
                drawCircle(Color(0xFF37474F), radius = size.width * 0.05f, center = center)
                val radians = (angle - 90f) * PI.toFloat() / 180f
                val length = size.height * 0.62f
                val end = Offset(
                    center.x + cos(radians) * length,
                    center.y + sin(radians) * length,
                )
                drawLine(Color(0xFFFFD54F), center, end, strokeWidth = 6f, cap = StrokeCap.Round)
            }
            Text(MetronomeKit.tempoText(bpm, beats), style = MaterialTheme.typography.headlineSmall)
            Text(
                "第 ${beat + 1} / $beats 拍",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = { playing = !playing }) {
                Text(if (playing) MetronomeKit.STOP else MetronomeKit.PLAY)
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(MetronomeKit.SETTINGS_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text("${MetronomeKit.TEMPO}：$bpm", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = bpm.toFloat(),
                        onValueChange = { bpm = MetronomeKit.clampBpm(it.toInt()) },
                        valueRange = MetronomeKit.MIN_BPM.toFloat()..MetronomeKit.MAX_BPM.toFloat(),
                    )
                    Text(MetronomeKit.BEATS, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetronomeKit.BEAT_OPTIONS.forEach { option ->
                            FilterChip(selected = option == beats, onClick = { beats = option }, label = { Text("$option/4") })
                        }
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(MetronomeKit.FEEDBACK, style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(MetronomeKit.SOUND, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = soundOn, onCheckedChange = { soundOn = it })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(MetronomeKit.VIBRATE, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = vibrateOn, onCheckedChange = { vibrateOn = it })
                    }
                }
            }
        }
    }
}

private fun tickSamples(accent: Boolean): ShortArray {
    val sampleRate = 44100
    val durationMs = 60
    val freq = if (accent) 1500.0 else 1000.0
    val count = sampleRate * durationMs / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
        val t = i.toDouble() / sampleRate
        val progress = i.toDouble() / count
        val envelope = (1 - progress) * (1 - progress)
        out[i] = (sin(2 * PI * freq * t) * envelope * 0.5 * Short.MAX_VALUE).toInt().toShort()
    }
    return out
}

private fun playTick(samples: ShortArray) {
    val track = runCatching {
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(44100)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
    }.getOrNull() ?: return
    runCatching {
        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep(120)
    }
    runCatching { track.stop() }
    track.release()
}
