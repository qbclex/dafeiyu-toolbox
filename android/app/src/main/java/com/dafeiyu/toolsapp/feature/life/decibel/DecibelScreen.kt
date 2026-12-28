package com.dafeiyu.toolsapp.feature.life.decibel

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecibelScreen() {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var running by remember { mutableStateOf(false) }
    var db by remember { mutableStateOf(DecibelKit.FLOOR_DB) }
    var peak by remember { mutableStateOf(DecibelKit.FLOOR_DB) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }

    LaunchedEffect(running, granted) {
        if (!running || !granted) return@LaunchedEffect
        val sampleRate = 44100
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)
        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuffer * 2,
            )
        }.getOrNull() ?: return@LaunchedEffect
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            running = false
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val buffer = ShortArray(minBuffer)
            record.startRecording()
            try {
                while (isActive && running) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        val current = DecibelKit.rmsToDb(DecibelKit.rms(buffer, read))
                        db = DecibelKit.smooth(db, current)
                        if (db > peak) peak = db
                    }
                }
            } finally {
                runCatching { record.stop() }
                record.release()
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(DecibelKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!granted) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(DecibelKit.PERMISSION_TITLE, style = MaterialTheme.typography.titleMedium)
                        Text(DecibelKit.PERMISSION_TEXT, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { launcher.launch(Manifest.permission.RECORD_AUDIO) }) {
                            Text(DecibelKit.GRANT)
                        }
                    }
                }
                return@Column
            }
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        DecibelKit.format(db) + DecibelKit.UNIT,
                        style = MaterialTheme.typography.displayMedium,
                    )
                    Text(DecibelKit.levelText(db), style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { ((db - 30) / 100).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                    Text(DecibelKit.MAX_LABEL + DecibelKit.format(peak) + DecibelKit.UNIT)
                }
            }
            Button(
                onClick = {
                    if (!running) peak = DecibelKit.FLOOR_DB
                    running = !running
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (running) DecibelKit.STOP else DecibelKit.START) }
            Text(DecibelKit.FUNC_TEXT, style = MaterialTheme.typography.bodySmall)
        }
    }
}
