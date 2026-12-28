package com.dafeiyu.toolsapp.feature.media.piano

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PianoScreen() {
    val context = LocalContext.current
    val keys = remember { PianoKit.layout() }
    val whiteKeys = PianoKit.whiteCount()
    var timbre by remember { mutableIntStateOf(0) }
    var sustain by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(emptySet<Int>()) }
    val engine = remember { PianoEngine() }
    val activePointers = remember { HashMap<Long, Int>() }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) { onDispose { engine.stopAll() } }

    fun startNote(midi: Int, pointerId: Long) {
        if (activePointers[pointerId] == midi) return
        activePointers[pointerId]?.let { engine.stop(it) }
        activePointers[pointerId] = midi
        engine.start(midi, timbre == 1)
        pressed = pressed + midi
    }

    fun stopNote(pointerId: Long) {
        val midi = activePointers.remove(pointerId) ?: return
        pressed = pressed - midi
        val stillHeld = activePointers.containsValue(midi)
        if (stillHeld) return
        if (sustain) {
            scope.launch {
                delay(2_000)
                if (!activePointers.containsValue(midi)) engine.stop(midi)
            }
        } else {
            engine.stop(midi)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(PianoKit.TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PianoKit.TIMBRES.forEachIndexed { i, label ->
                    FilterChip(selected = i == timbre, onClick = { timbre = i }, label = { Text(label) })
                }
                FilterChip(selected = sustain, onClick = { sustain = !sustain }, label = { Text(PianoKit.SUSTAIN) })
            }
            Text(
                "A0 – C8 · 88 键 · 当前音色：${PianoKit.TIMBRES[timbre]}",
                style = MaterialTheme.typography.bodySmall,
            )
            val scroll = rememberScrollState()
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scroll)
                    .height(200.dp)
                    .pointerInput(timbre, sustain) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val unit = size.width / whiteKeys.toFloat()
                                val blackZone = size.height * 0.62f
                                for (change in event.changes) {
                                    val id = change.id.value
                                    if (change.pressed) {
                                        val position = change.position
                                        val xUnit = position.x / unit
                                        val hit = if (position.y < blackZone) {
                                            keys.filter { it.black && xUnit >= it.x && xUnit <= it.x + it.width }
                                                .minByOrNull { kotlin.math.abs(xUnit - (it.x + it.width / 2)) }?.midi
                                        } else {
                                            null
                                        } ?: keys.firstOrNull { !it.black && xUnit >= it.x && xUnit < it.x + it.width }?.midi
                                        if (hit != null) startNote(hit, id)
                                    } else {
                                        stopNote(id)
                                    }
                                }
                            }
                        }
                    },
            ) {
                val unit = size.width / whiteKeys.toFloat()
                val blackHeight = size.height * 0.62f
                for (key in keys.filter { !it.black }) {
                    drawRect(
                        color = if (pressed.contains(key.midi)) Color(0xFFBDE3FF) else Color.White,
                        topLeft = Offset(key.x * unit, 0f),
                        size = Size(unit - 1f, size.height),
                    )
                    drawRect(Color(0xFF444444), Offset(key.x * unit, 0f), Size(1f, size.height))
                }
                for (key in keys.filter { it.black }) {
                    drawRect(
                        color = if (pressed.contains(key.midi)) Color(0xFF3D6E9E) else Color(0xFF111111),
                        topLeft = Offset(key.x * unit, 0f),
                        size = Size(key.width * unit, blackHeight),
                    )
                }
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.GRAY
                        textSize = 10.sp.toPx()
                        isAntiAlias = true
                    }
                    for (key in keys.filter { !it.black && it.name.startsWith("C") }) {
                        canvas.nativeCanvas.drawText(key.name, key.x * unit + 4f, size.height - 8f, paint)
                    }
                }
            }
        }
    }
}

private class PianoEngine {
    private val active = HashMap<Int, AudioTrack>()

    fun start(midi: Int, electric: Boolean) {
        stop(midi)
        val samples = render(midi, electric)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return
        track.write(samples, 0, samples.size)
        track.play()
        active[midi] = track
    }

    fun stop(midi: Int) {
        active.remove(midi)?.let {
            runCatching { it.stop() }
            it.release()
        }
    }

    fun stopAll() {
        active.keys.toList().forEach { stop(it) }
    }

    private fun render(midi: Int, electric: Boolean): ShortArray {
        val freq = PianoKit.frequency(midi)
        val seconds = 1.5
        val count = (SAMPLE_RATE * seconds).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val attack = (t / 0.008).coerceIn(0.0, 1.0)
            val decay = exp(-2.2 * progress)
            val tone = if (electric) {
                sin(2 * PI * freq * t) * 0.8 + sin(2 * PI * freq * 2 * t) * 0.1
            } else {
                sin(2 * PI * freq * t) + sin(2 * PI * freq * 2 * t) * 0.45 + sin(2 * PI * freq * 3 * t) * 0.2
            }
            out[i] = (tone * attack * decay * 0.28 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    companion object {
        const val SAMPLE_RATE = 44100
    }
}
