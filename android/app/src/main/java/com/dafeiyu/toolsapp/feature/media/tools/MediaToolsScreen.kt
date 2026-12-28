package com.dafeiyu.toolsapp.feature.media.tools

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaToolsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoName by remember { mutableStateOf("") }
    var durationMs by remember { mutableStateOf(0L) }
    var frameSec by remember { mutableFloatStateOf(0f) }
    var frameBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var splitUri by remember { mutableStateOf<Uri?>(null) }
    var splitName by remember { mutableStateOf("") }
    var splitInfo by remember { mutableStateOf("") }

    var mergeVideoUri by remember { mutableStateOf<Uri?>(null) }
    var mergeAudioUri by remember { mutableStateOf<Uri?>(null) }
    var mergeVideoName by remember { mutableStateOf("") }
    var mergeAudioName by remember { mutableStateOf("") }

    fun pick(uri: Uri?): Pair<Uri?, String> {
        if (uri == null) return null to ""
        val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
        } ?: "media"
        return uri to name
    }

    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val (u, name) = pick(uri)
        if (uri == null) return@rememberLauncherForActivityResult
        videoUri = u
        videoName = name.substringBeforeLast('.')
        frameBitmap = null
        val retriever = MediaMetadataRetriever()
        durationMs = try {
            retriever.setDataSource(context, uri!!)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            0L
        } finally {
            retriever.release()
        }
        frameSec = 0f
    }

    val pickSplit = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val (u, name) = pick(uri)
        if (uri == null) return@rememberLauncherForActivityResult
        splitUri = u
        splitName = name.substringBeforeLast('.')
        splitInfo = with(MediaExtractor()) {
            try {
                setDataSource(context, uri!!, null)
                (0 until trackCount).joinToString(" · ") { i ->
                    getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: "track"
                }
            } catch (e: Exception) {
                "读取轨道失败"
            } finally {
                release()
            }
        }
    }

    val pickMergeVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val (u, name) = pick(uri)
        if (uri == null) return@rememberLauncherForActivityResult
        mergeVideoUri = u
        mergeVideoName = name.substringBeforeLast('.')
    }

    val pickMergeAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val (u, name) = pick(uri)
        if (uri == null) return@rememberLauncherForActivityResult
        mergeAudioUri = u
        mergeAudioName = name.substringBeforeLast('.')
    }

    Scaffold(topBar = { TopAppBar(title = { Text(MediaToolsKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaToolsKit.TABS.forEachIndexed { i, text ->
                    FilterChip(selected = i == tab, onClick = { tab = i }, label = { Text(text) })
                }
            }

            when (tab) {
                0 -> {
                    OutlinedButton(onClick = { pickVideo.launch(arrayOf("video/*")) }) { Text(MediaToolsKit.PICK_VIDEO) }
                    if (videoUri != null) {
                        Text("$videoName · ${MediaToolsKit.timeLabel(durationMs)}", style = MaterialTheme.typography.bodySmall)
                        Text("提取位置 ${MediaToolsKit.timeLabel((frameSec * 1000).toLong())}", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = frameSec,
                            onValueChange = { frameSec = it },
                            valueRange = 0f..((durationMs / 1000.0).toFloat().coerceAtLeast(1f)),
                        )
                        Button(
                            enabled = !busy,
                            onClick = {
                                val uri = videoUri ?: return@Button
                                val ms = (frameSec * 1000).toLong()
                                busy = true
                                status = ""
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) { extractFrame(context, uri, ms, videoName) }
                                    busy = false
                                    result.onSuccess { (bitmap, saved) ->
                                        frameBitmap = bitmap
                                        status = saved
                                    }.onFailure { status = it.message ?: MediaToolsKit.FRAME_FAIL }
                                }
                            },
                        ) { Text("提取帧") }
                    }
                    PreviewImage(frameBitmap, "未选择文件")
                }
                1 -> {
                    OutlinedButton(onClick = { pickSplit.launch(arrayOf("video/*", "audio/*")) }) { Text(MediaToolsKit.PICK_SOURCE) }
                    if (splitUri != null) {
                        Text(splitName, style = MaterialTheme.typography.bodySmall)
                        Text(splitInfo, style = MaterialTheme.typography.bodySmall)
                        Button(
                            enabled = !busy,
                            onClick = {
                                val uri = splitUri ?: return@Button
                                busy = true
                                status = ""
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) { splitMedia(context, uri, splitName) }
                                    busy = false
                                    status = result.getOrElse { it.message ?: MediaToolsKit.FAIL }
                                }
                            },
                        ) { Text("拆分音视频") }
                    }
                }
                else -> {
                    OutlinedButton(onClick = { pickMergeVideo.launch(arrayOf("video/*")) }) {
                        Text(MediaToolsKit.PICK_AS_VIDEO)
                    }
                    if (mergeVideoUri != null) Text(mergeVideoName, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { pickMergeAudio.launch(arrayOf("audio/*")) }) {
                        Text(MediaToolsKit.PICK_AS_AUDIO)
                    }
                    if (mergeAudioUri != null) Text(mergeAudioName, style = MaterialTheme.typography.bodySmall)
                    Button(
                        enabled = !busy && mergeVideoUri != null && mergeAudioUri != null,
                        onClick = {
                            val v = mergeVideoUri ?: return@Button
                            val a = mergeAudioUri ?: return@Button
                            busy = true
                            status = ""
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    mergeMedia(context, v, a, mergeVideoName.ifBlank { "video" }) { step -> status = step }
                                }
                                busy = false
                                status = result.getOrElse { it.message ?: MediaToolsKit.FAIL }
                            }
                        },
                    ) { Text("合成视频") }
                }
            }
            if (status.isNotBlank()) {
                Card { Text(status, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

private fun extractFrame(context: Context, uri: Uri, timeMs: Long, base: String): Result<Pair<Bitmap, String>> = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        val frame = retriever.getFrameAtTime(timeMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
            ?: error(MediaToolsKit.FRAME_FAIL)
        val bytes = ImageIo.encode(frame, Bitmap.CompressFormat.JPEG)
        val saved = ImageIo.saveImage(context, MediaToolsKit.frameFileName(base, timeMs), "image/jpeg", bytes)
            ?: error("保存失败")
        frame to MediaToolsKit.DONE + " · $saved"
    } finally {
        retriever.release()
    }
}

private fun splitMedia(context: Context, uri: Uri, base: String): Result<String> = runCatching {
    val videoTemp = File(context.cacheDir, "split_video.mp4")
    val audioTemp = File(context.cacheDir, "split_audio.m4a")
    val hasVideo = remuxTrack(context, uri, videoTemp, "video/")
    val hasAudio = remuxTrack(context, uri, audioTemp, "audio/")
    if (!hasVideo && !hasAudio) error(MediaToolsKit.NO_VIDEO_TRACK)
    val outputs = ArrayList<String>()
    if (hasVideo) {
        val ok = saveFile(context, MediaToolsKit.splitVideoName(base), "video/mp4", videoTemp)
        if (ok) outputs.add(MediaToolsKit.splitVideoName(base))
    }
    if (hasAudio) {
        val ok = saveFile(context, MediaToolsKit.splitAudioName(base), "audio/mp4", audioTemp)
        if (ok) outputs.add(MediaToolsKit.splitAudioName(base))
    }
    videoTemp.delete()
    audioTemp.delete()
    if (outputs.isEmpty()) error("保存失败")
    MediaToolsKit.DONE + "：" + outputs.joinToString("、")
}

private fun remuxTrack(context: Context, uri: Uri, output: File, mimePrefix: String): Boolean {
    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    return try {
        extractor.setDataSource(context, uri, null)
        val index = (0 until extractor.trackCount).firstOrNull { i ->
            extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith(mimePrefix) == true
        } ?: return false
        val format = extractor.getTrackFormat(index)
        muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val track = muxer.addTrack(format)
        muxer.start()
        extractor.selectTrack(index)
        val buffer = java.nio.ByteBuffer.allocateDirect(1 shl 20)
        while (true) {
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val info = android.media.MediaCodec.BufferInfo()
            info.offset = 0
            info.size = size
            info.presentationTimeUs = extractor.sampleTime
            info.flags = extractor.sampleFlags
            muxer.writeSampleData(track, buffer, info)
            extractor.advance()
        }
        muxer.stop()
        true
    } finally {
        runCatching { muxer?.release() }
        extractor.release()
    }
}

private fun mergeMedia(
    context: Context,
    videoUri: Uri,
    audioUri: Uri,
    base: String,
    onStep: (String) -> Unit,
): Result<String> = runCatching {
    val videoExtractor = MediaExtractor()
    val audioExtractor = MediaExtractor()
    val temp = File(context.cacheDir, "merged.mp4")
    var muxer: MediaMuxer? = null
    try {
        videoExtractor.setDataSource(context, videoUri, null)
        audioExtractor.setDataSource(context, audioUri, null)
        val videoIndex = (0 until videoExtractor.trackCount).firstOrNull { i ->
            videoExtractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
        } ?: error(MediaToolsKit.NO_VIDEO_TRACK)
        val audioIndex = (0 until audioExtractor.trackCount).firstOrNull { i ->
            audioExtractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: error(MediaToolsKit.NO_AUDIO_TRACK)
        muxer = MediaMuxer(temp.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val videoTrack = muxer.addTrack(videoExtractor.getTrackFormat(videoIndex))
        val audioTrack = muxer.addTrack(audioExtractor.getTrackFormat(audioIndex))
        muxer.start()
        val buffer = java.nio.ByteBuffer.allocateDirect(1 shl 20)
        onStep(MediaToolsKit.MUX_VIDEO_TRACK)
        videoExtractor.selectTrack(videoIndex)
        while (true) {
            val size = videoExtractor.readSampleData(buffer, 0)
            if (size < 0) break
            val info = android.media.MediaCodec.BufferInfo()
            info.offset = 0
            info.size = size
            info.presentationTimeUs = videoExtractor.sampleTime
            info.flags = videoExtractor.sampleFlags
            muxer.writeSampleData(videoTrack, buffer, info)
            videoExtractor.advance()
        }
        onStep(MediaToolsKit.MUX_AUDIO_TRACK)
        audioExtractor.selectTrack(audioIndex)
        while (true) {
            val size = audioExtractor.readSampleData(buffer, 0)
            if (size < 0) break
            val info = android.media.MediaCodec.BufferInfo()
            info.offset = 0
            info.size = size
            info.presentationTimeUs = audioExtractor.sampleTime
            info.flags = audioExtractor.sampleFlags
            muxer.writeSampleData(audioTrack, buffer, info)
            audioExtractor.advance()
        }
        muxer.stop()
        val name = MediaToolsKit.mergedName(base)
        if (!saveFile(context, name, "video/mp4", temp)) error("保存失败")
        MediaToolsKit.DONE + "：$name"
    } finally {
        runCatching { muxer?.release() }
        videoExtractor.release()
        audioExtractor.release()
        temp.delete()
    }
}

private fun saveFile(context: Context, name: String, mime: String, file: File): Boolean {
    if (Build.VERSION.SDK_INT >= 29) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } } ?: return false
        com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, name, "音视频工具")
        return true
    }
    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "大肥鱼")
    if (!dir.exists() && !dir.mkdirs()) return false
    return runCatching { file.copyTo(File(dir, name), overwrite = true); true }.getOrDefault(false)
}
