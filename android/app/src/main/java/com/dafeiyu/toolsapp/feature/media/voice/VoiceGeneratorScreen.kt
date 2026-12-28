package com.dafeiyu.toolsapp.feature.media.voice

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceGeneratorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }

    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context) { code ->
            if (code == TextToSpeech.SUCCESS) {
                tts?.language = Locale.SIMPLIFIED_CHINESE
                ready = true
            }
        }
        engine = tts
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }
    LaunchedEffect(Unit) {
        delay(500)
        engine?.language = Locale.SIMPLIFIED_CHINESE
    }

    fun speak() {
        val value = text.trim()
        if (value.isEmpty()) return
        if (VoiceKit.overflow(value)) {
            status = VoiceKit.LIMIT_TEXT
            return
        }
        engine?.speak(VoiceKit.clamp(value), TextToSpeech.QUEUE_FLUSH, null, "manbo")
        status = ""
    }

    fun download() {
        val value = text.trim()
        if (value.isEmpty()) return
        if (VoiceKit.overflow(value)) {
            status = VoiceKit.LIMIT_TEXT
            return
        }
        val tts = engine ?: return
        saving = true
        status = ""
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(context.cacheDir, "manbo_${System.currentTimeMillis()}.wav")
                    val latch = CountDownLatch(1)
                    var ok = true
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            latch.countDown()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            ok = false
                            latch.countDown()
                        }
                    })
                    tts.synthesizeToFile(VoiceKit.clamp(value), null, file, "manbo_save")
                    latch.await(20, TimeUnit.SECONDS)
                    if (!ok || !file.exists() || file.length() == 0L) error("合成失败")
                    val bytes = file.readBytes()
                    file.delete()
                    val name = VoiceKit.fileName((System.currentTimeMillis() / 1000).toInt())
                    ImageIo.saveImage(context, name, "audio/wav", bytes) ?: error("保存失败")
                    name
                }
            }
            saving = false
            status = result.getOrElse { VoiceKit.FAIL_PREFIX + (it.message ?: "") }
        }
    }

    LaunchedEffect(tab) {
        if (text.isEmpty()) text = VoiceKit.DAILY.first()
    }

    Scaffold(topBar = { TopAppBar(title = { Text(VoiceKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(VoiceKit.SAMPLE_TITLE, style = MaterialTheme.typography.titleMedium)
                    Text(VoiceKit.SAMPLE_SUB, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceKit.TABS.forEachIndexed { i, label ->
                            FilterChip(selected = i == tab, onClick = { tab = i }, label = { Text(label) })
                        }
                    }
                    val phrases = if (tab == 0) VoiceKit.DAILY else VoiceKit.FUN
                    phrases.forEach { phrase ->
                        OutlinedButton(onClick = { text = phrase; status = "" }, modifier = Modifier.fillMaxWidth()) {
                            Text(phrase, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it; status = "" },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                placeholder = { Text(VoiceKit.INPUT_HINT) },
            )
            Text("${text.length}/${VoiceKit.MAX_LENGTH}", style = MaterialTheme.typography.labelSmall)
            if (VoiceKit.overflow(text)) {
                Text(VoiceKit.LIMIT_TEXT, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { speak() }, enabled = ready && text.isNotBlank()) { Text(VoiceKit.PLAY) }
                OutlinedButton(onClick = { download() }, enabled = ready && text.isNotBlank() && !saving) {
                    Text(VoiceKit.SAVE)
                }
            }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
