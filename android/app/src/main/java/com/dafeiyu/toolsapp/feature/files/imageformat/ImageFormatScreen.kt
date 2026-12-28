package com.dafeiyu.toolsapp.feature.files.imageformat

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 格式与 ICO —— 对齐 `kj8` / `si2` / `ay5`：六种目标格式、质量 90、多帧 ico、Telegram 512、Base64。 */
@Composable
fun ImageFormatScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourceName by remember { mutableStateOf("") }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var format by remember { mutableStateOf(TargetFormat.PNG) }
    var quality by remember { mutableStateOf(ImageFormatKit.QUALITY_DEFAULT.toFloat()) }
    var icoSizes by remember { mutableStateOf(ImageFormatKit.ICO_SIZES.take(4).toSet()) }
    var outputInfo by remember { mutableStateOf("") }
    var base64Text by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val loaded = runCatching {
            val name = displayName(uri, context)
            val map = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: error("无法解码图片")
            name to map
        }
        loaded.onSuccess { (name, map) ->
            if (ImageFormatKit.overPixelLimit(map.width, map.height)) {
                toast(context, "原图超过 1600 万像素，已拒绝")
                return@onSuccess
            }
            sourceName = name
            bitmap = map
            outputInfo = ""
            base64Text = ""
        }.onFailure { toast(context, it.message ?: "读取失败") }
    }

    fun convertAndSave() {
        val source = bitmap ?: return
        val sizes = if (format == TargetFormat.ICO_MULTI) {
            icoSizes.ifEmpty { setOf(32) }.sorted()
        } else {
            listOf(minOf(source.width, source.height))
        }
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = encode(source, format, quality.toInt(), sizes)
                    val name = ImageFormatKit.outputName(sourceName, format)
                    val saved = saveImage(context, name, format.mime, payload)
                    ConvertSummary(name, format.mime, payload.size, sizes.size) to saved
                }
            }
            outcome.onSuccess { (summary, saved) ->
                outputInfo = "${summary.outputName} · ${summary.byteCount / 1024} KiB · ${summary.frameCount} 帧 · $saved"
            }.onFailure { outputInfo = "转换失败：${it.message}" }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ImageFormatKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ImageFormatKit.PICK_HINT, style = MaterialTheme.typography.bodyMedium)
                    FilledTonalButton(onClick = { picker.launch("image/*") }) { Text(ImageFormatKit.PICK) }
                    bitmap?.let { map ->
                        Text("$sourceName · ${map.width} × ${map.height}", style = MaterialTheme.typography.bodySmall)
                        Image(
                            map.asImageBitmap(),
                            contentDescription = ImageFormatKit.PREVIEW,
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } ?: Text(ImageFormatKit.SUPPORT, style = MaterialTheme.typography.bodySmall)
                }
            }

            Text(ImageFormatKit.FORMAT_SECTION, style = MaterialTheme.typography.titleMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TargetFormat.entries) { candidate ->
                    FilterChip(
                        selected = format == candidate,
                        onClick = { format = candidate },
                        label = { Text(candidate.label) },
                    )
                }
            }

            if (format.lossy) {
                Text("${ImageFormatKit.QUALITY}：${quality.toInt()}", style = MaterialTheme.typography.bodyMedium)
                Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f, steps = 17)
            }

            if (format == TargetFormat.ICO_MULTI) {
                Text(ImageFormatKit.ICO_SECTION, style = MaterialTheme.typography.bodySmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ImageFormatKit.ICO_SIZES) { size ->
                        FilterChip(
                            selected = size in icoSizes,
                            onClick = {
                                icoSizes = if (size in icoSizes) icoSizes - size else icoSizes + size
                            },
                            label = { Text("$size px") },
                        )
                    }
                }
            }
            if (format == TargetFormat.STICKER_512) {
                Text(ImageFormatKit.STICKER_INFO, style = MaterialTheme.typography.bodySmall)
            }

            FilledTonalButton(onClick = ::convertAndSave, enabled = bitmap != null) { Text("转换并保存") }
            if (outputInfo.isNotBlank()) Text(outputInfo, style = MaterialTheme.typography.bodySmall)
            Text(ImageFormatKit.ORIGINAL_INFO, style = MaterialTheme.typography.bodySmall)

            Text(ImageFormatKit.BASE64_SECTION, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    val map = bitmap ?: return@TextButton
                    scope.launch {
                        val text = withContext(Dispatchers.IO) {
                            ImageFormatKit.base64Encode(encode(map, TargetFormat.PNG, 100, listOf(minOf(map.width, map.height))))
                        }
                        base64Text = text
                        writeClipboardText(context, text)
                        toast(context, "已编码并复制")
                    }
                }) { Text(ImageFormatKit.BASE64_ENCODE) }
                TextButton(onClick = {
                    val raw = ImageFormatKit.decodePayload(base64Text)
                    if (raw == null) {
                        toast(context, ImageFormatKit.BASE64_INVALID)
                    } else {
                        bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size)
                        sourceName = "base64.png"
                        toast(context, "已解码为图片")
                    }
                }) { Text(ImageFormatKit.BASE64_DECODE) }
            }
            OutlinedTextField(
                value = base64Text,
                onValueChange = { base64Text = it },
                label = { Text(ImageFormatKit.BASE64_INPUT) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
        }
    }
}

private fun displayName(uri: android.net.Uri, context: android.content.Context): String {
    val projection = arrayOf(android.provider.OpenableColumns.DISPLAY_NAME)
    return runCatching {
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment.orEmpty()
}

private fun encode(source: Bitmap, format: TargetFormat, quality: Int, sizes: List<Int>): ByteArray {
    fun compress(bitmap: Bitmap, target: TargetFormat): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val ok = when (target) {
            TargetFormat.JPEG -> bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            TargetFormat.WEBP_LOSSY -> bitmap.compress(Bitmap.CompressFormat.WEBP, quality, out)
            TargetFormat.WEBP_LOSSLESS ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, out)
                else bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            else -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        check(ok) { "编码失败" }
        return out.toByteArray()
    }
    return when (format) {
        TargetFormat.ICO_MULTI -> {
            val frames = sizes.map { size ->
                val scaled = Bitmap.createScaledBitmap(source, size, size, true)
                compress(scaled, TargetFormat.PNG)
            }
            ImageFormatKit.buildIco(frames, sizes)
        }
        TargetFormat.STICKER_512 -> {
            val scaled = Bitmap.createScaledBitmap(source, 512, 512, true)
            compress(scaled, TargetFormat.PNG)
        }
        else -> compress(source, format)
    }
}

private fun saveImage(context: android.content.Context, name: String, mime: String, bytes: ByteArray): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "当前系统版本不支持"
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("无法创建文件")
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, name, "图片格式转换")
        ImageFormatKit.SAVE_OK
    }.getOrElse { "保存失败：${it.message}" }
}
