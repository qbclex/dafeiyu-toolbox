package com.dafeiyu.toolsapp.feature.files.cipher

import android.content.ContentValues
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 图片加密 —— 对齐 `by5.d` / `q48`：图片/文件两模式、密码强度、TWLTENC1 认证加解密与预览。 */
@Composable
fun ImageCipherScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(ImageCipherKit.MODE_IMAGE) }
    var sourceName by remember { mutableStateOf("") }
    var sourceBytes by remember { mutableStateOf<ByteArray?>(null) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(ImageCipherKit.NO_FILE) }
    var result by remember { mutableStateOf<ByteArray?>(null) }
    var resultName by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val decryptMode = sourceBytes?.let(ImageCipherKit::isCipherFile) == true

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("无法读取文件")
                    displayName(uri, context) to bytes
                }
            }
            loaded.onSuccess { (name, bytes) ->
                sourceName = name
                sourceBytes = bytes
                result = null
                preview = null
                status = ImageCipherKit.READY
            }.onFailure { status = it.message ?: "读取失败" }
        }
    }

    fun runAction() {
        val bytes = sourceBytes ?: return
        if (!decryptMode) {
            if (!ImageCipherKit.isAcceptable(password, confirm)) {
                status = if (password.length < 8) "长度不足 (<8位)" else ImageCipherKit.PASSWORD_MISMATCH
                return
            }
        }
        busy = true
        status = ImageCipherKit.WORKING
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    if (decryptMode) {
                        val plain = ImageCipherKit.decrypt(bytes, password.toCharArray())
                        Triple(ImageCipherKit.restoredName(sourceName), plain, plain)
                    } else {
                        val encrypted = ImageCipherKit.encrypt(bytes, password.toCharArray())
                        Triple(ImageCipherKit.encryptedName(sourceName), encrypted, null)
                    }
                }
            }
            busy = false
            outcome.onSuccess { (name, data, previewBytes) ->
                result = data
                resultName = name
                status = if (decryptMode) "认证通过，已恢复原始字节" else "加密完成，请保存副本"
                preview = previewBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            }.onFailure {
                status = if (decryptMode) ImageCipherKit.WRONG_PASSWORD else (it.message ?: "处理失败")
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ImageCipherKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == ImageCipherKit.MODE_IMAGE, onClick = { mode = ImageCipherKit.MODE_IMAGE }, label = { Text(ImageCipherKit.MODE_IMAGE) })
                FilterChip(selected = mode == ImageCipherKit.MODE_FILE, onClick = { mode = ImageCipherKit.MODE_FILE }, label = { Text(ImageCipherKit.MODE_FILE) })
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (decryptMode) ImageCipherKit.DECRYPT_FILE else if (mode == ImageCipherKit.MODE_IMAGE) ImageCipherKit.ENCRYPT_IMAGE else ImageCipherKit.ENCRYPT_FILE,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = { picker.launch(if (mode == ImageCipherKit.MODE_IMAGE) "image/*" else "*/*") }) {
                        Text(if (sourceName.isBlank()) ImageCipherKit.SELECT else ImageCipherKit.SELECTED)
                    }
                    if (sourceName.isNotBlank()) {
                        val size = sourceBytes?.size ?: 0
                        Text("$sourceName · ${size / 1024} KiB", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(ImageCipherKit.PASSWORD) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Text(ImageCipherKit.strength(password), style = MaterialTheme.typography.bodySmall)
            if (!decryptMode) {
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text(ImageCipherKit.CONFIRM) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            FilledTonalButton(onClick = ::runAction, enabled = sourceBytes != null && !busy && password.isNotEmpty()) {
                Text(if (decryptMode) ImageCipherKit.DECRYPT else ImageCipherKit.ENCRYPT)
            }
            Text(status, style = MaterialTheme.typography.bodyMedium)

            result?.let { data ->
                FilledTonalButton(onClick = {
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            saveBytes(context, resultName, guessMime(resultName), data)
                        }
                        toast(context, saved)
                    }
                }) {
                    Text(if (decryptMode) ImageCipherKit.SAVE_RESTORED else ImageCipherKit.SAVE_COPY)
                }
                Text(resultName, style = MaterialTheme.typography.bodySmall)
            }

            preview?.let { bitmap ->
                Card(Modifier.fillMaxWidth()) {
                    Image(bitmap.asImageBitmap(), contentDescription = "解密预览", modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                }
            }

            Text(if (decryptMode) ImageCipherKit.DECRYPT_NOTE else ImageCipherKit.IMAGE_NOTE, style = MaterialTheme.typography.bodySmall)
            Text(ImageCipherKit.SPEC, style = MaterialTheme.typography.bodySmall)
            Text(ImageCipherKit.FORMAT_NOTE, style = MaterialTheme.typography.bodySmall)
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

private fun guessMime(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    else -> "application/octet-stream"
}

private fun saveBytes(context: android.content.Context, name: String, mime: String, bytes: ByteArray): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "导出失败: 当前系统版本不支持"
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("无法创建文件")
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, name, "图片加密")
        "已保存到 Download/大肥鱼"
    }.getOrElse { "保存失败：${it.message}" }
}
