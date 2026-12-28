package com.dafeiyu.toolsapp.feature.media.cover

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.dafeiyu.toolsapp.feature.tools.media.PreviewImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioCoverExtractorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var baseName by remember { mutableStateOf("") }
    var cover by remember { mutableStateOf<Bitmap?>(null) }
    var tags by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var status by remember { mutableStateOf("") }

    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val display = context.contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
        } ?: "audio"
        baseName = display.substringBeforeLast('.')
        cover = null
        tags = emptyList()
        status = ""
        scope.launch {
            val data = withContext(Dispatchers.IO) { read(context, uri) }
            data.onSuccess { result ->
                cover = result.first
                tags = result.second
                if (result.first == null) status = CoverKit.EMPTY_COVER
            }.onFailure { status = it.message ?: "读取失败" }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(CoverKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(onClick = { pickAudio.launch(arrayOf("audio/*")) }) { Text(CoverKit.PICK_AUDIO) }
            PreviewImage(cover, CoverKit.EMPTY_COVER)
            if (cover != null) {
                Button(onClick = {
                    val bitmap = cover ?: return@Button
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            ImageIo.saveImage(
                                context,
                                CoverKit.coverFileName(baseName.ifBlank { "audio" }),
                                "image/jpeg",
                                ImageIo.encode(bitmap, Bitmap.CompressFormat.JPEG),
                            )
                        }
                        status = if (saved != null) "已保存封面" else CoverKit.EXPORT_PERMISSION
                    }
                }) { Text(CoverKit.SAVE) }
            }
            if (tags.isNotEmpty()) {
                Card {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(CoverKit.RESULT_TITLE, style = MaterialTheme.typography.titleSmall)
                        tags.forEach { (label, value) ->
                            Text("$label：$value", style = MaterialTheme.typography.bodySmall)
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

private fun read(context: android.content.Context, uri: Uri): Result<Pair<Bitmap?, List<Pair<String, String>>>> = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        val coverBytes = retriever.embeddedPicture
        val bitmap = coverBytes?.let { bytes ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 1024 || bounds.outHeight / (sample * 2) >= 1024) sample *= 2
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        val values = mapOf(
            "title" to MediaMetadataRetriever.METADATA_KEY_TITLE,
            "artist" to MediaMetadataRetriever.METADATA_KEY_ARTIST,
            "album" to MediaMetadataRetriever.METADATA_KEY_ALBUM,
            "albumartist" to MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST,
            "year" to MediaMetadataRetriever.METADATA_KEY_YEAR,
            "genre" to MediaMetadataRetriever.METADATA_KEY_GENRE,
        )
        val tags = ArrayList<Pair<String, String>>()
        for ((label, key) in CoverKit.TAG_LABELS) {
            val value = when (label) {
                "时长" -> CoverKit.durationText(
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                )
                "比特率" -> CoverKit.bitrateText(
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0,
                )
                else -> values[label]?.let { retriever.extractMetadata(it) } ?: ""
            }
            if (value.isNotBlank()) tags.add(label to value)
        }
        bitmap to tags
    } finally {
        retriever.release()
    }
}
