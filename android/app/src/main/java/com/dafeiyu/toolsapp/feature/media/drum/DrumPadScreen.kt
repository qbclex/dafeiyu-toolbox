package com.dafeiyu.toolsapp.feature.media.drum

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrumPadScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var soundOn by remember { mutableStateOf(true) }
    var vibrateOn by remember { mutableStateOf(true) }
    var volume by remember { mutableFloatStateOf(0.8f) }
    var showSettings by remember { mutableStateOf(false) }
    var glow by remember { mutableStateOf(emptySet<Int>()) }

    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    fun tap(index: Int) {
        glow = glow + index
        scope.launch {
            delay(180)
            glow = glow - index
        }
        if (vibrateOn) {
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(24, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(24)
            }
        }
        if (!soundOn) return
        val kind = DrumKit.kindOf(index)
        val vol = volume
        scope.launch(Dispatchers.Default) {
            val samples = DrumKit.render(kind, volume = vol)
            playPad(samples, DrumKit.SAMPLE_RATE)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(DrumKit.TITLE) },
                actions = { TextButton(onClick = { showSettings = true }) { Text(DrumKit.SETTINGS_TITLE) } },
            )
        },
    ) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (row in 0 until DrumKit.GRID) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0 until DrumKit.GRID) {
                        val index = row * DrumKit.GRID + col
                        val lit = glow.contains(index)
                        val base = padColor(index)
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(if (lit) base.copy(alpha = 0.45f) else base, RoundedCornerShape(6.dp))
                                .clickable { tap(index) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                DrumKit.nameOf(index),
                                color = Color.White,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
            Text(
                "8×8 · ${DrumKit.PAD_COUNT} 垫 · 点击垫片合成发声",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }

    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(DrumKit.SETTINGS_TITLE, style = MaterialTheme.typography.titleMedium)
                Text(DrumKit.SETTINGS_SUB, style = MaterialTheme.typography.bodySmall)
                SettingSwitch(
                    title = DrumKit.SOUND,
                    subtitle = if (soundOn) DrumKit.SOUND_SUB else DrumKit.MUTE_SUB,
                    checked = soundOn,
                    onChange = { soundOn = it },
                )
                SettingSwitch(
                    title = DrumKit.VIBRATE,
                    subtitle = if (vibrateOn) DrumKit.VIBRATE_SUB else DrumKit.VIBRATE_OFF,
                    checked = vibrateOn,
                    onChange = { vibrateOn = it },
                )
                Text("${DrumKit.VOLUME} ${(volume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                Slider(value = volume, onValueChange = { volume = it })
                Button(onClick = { showSettings = false }, modifier = Modifier.fillMaxWidth()) { Text("完成") }
            }
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

private fun padColor(index: Int): Color {
    val palette = listOf(
        Color(0xFF37474F), Color(0xFF455A64), Color(0xFF5D4037), Color(0xFF4E342E),
        Color(0xFF33691E), Color(0xFF1B5E20), Color(0xFF0D47A1), Color(0xFF1A237E),
        Color(0xFF880E4F), Color(0xFF4A148C),
    )
    return palette[index % palette.size]
}

private fun playPad(samples: ShortArray, sampleRate: Int) {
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
                    .setSampleRate(sampleRate)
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
        Thread.sleep(samples.size * 1000L / sampleRate + 80)
    }
    runCatching { track.stop() }
    track.release()
}
