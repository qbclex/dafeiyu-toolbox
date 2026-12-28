package com.dafeiyu.toolsapp.feature.media.retro

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RetroSfxScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }

    Scaffold(topBar = { TopAppBar(title = { Text(RetroKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(RetroKit.DESC, style = MaterialTheme.typography.bodySmall)
            RetroKit.PRESETS.forEach { sfx ->
                Card {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(sfx.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${sfx.wave.name.lowercase()} · ${sfx.durationMs}ms · ${sfx.startHz.toInt()}→${sfx.endHz.toInt()}Hz",
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                val samples = RetroKit.render(sfx)
                                scope.launch(Dispatchers.IO) { play(samples, RetroKit.SAMPLE_RATE, sfx.durationMs) }
                            }) { Text(RetroKit.PLAY) }
                            Button(onClick = {
                                val samples = RetroKit.render(sfx)
                                val bytes = RetroKit.wav(samples)
                                scope.launch {
                                    val saved = withContext(Dispatchers.IO) {
                                        ImageIo.saveImage(context, RetroKit.fileName(sfx.name), "audio/wav", bytes)
                                    }
                                    status = if (saved != null) "已保存：${RetroKit.fileName(sfx.name)}" else "保存失败"
                                }
                            }) { Text(RetroKit.SAVE) }
                        }
                    }
                }
            }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun play(samples: ShortArray, sampleRate: Int, durationMs: Int) {
    val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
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
    runCatching {
        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep(durationMs.toLong() + 60)
    }
    runCatching { track.stop() }
    track.release()
}
