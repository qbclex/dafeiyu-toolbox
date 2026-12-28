package com.dafeiyu.toolsapp.feature.media.imghost

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import com.dafeiyu.toolsapp.feature.tools.media.PreviewImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageHostScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val prefs = remember { context.getSharedPreferences("imghost", android.content.Context.MODE_PRIVATE) }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "").orEmpty()) }
    var token by remember { mutableStateOf(prefs.getString("token", "").orEmpty()) }
    var field by remember { mutableStateOf(prefs.getString("field", ImgHostKit.DEFAULT_FIELD).orEmpty()) }
    var format by remember { mutableIntStateOf(prefs.getInt("format", 0)) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sourceMime by remember { mutableStateOf("image/jpeg") }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        sourceMime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        result = ""
        status = ""
    }

    fun persist() {
        prefs.edit().putString("endpoint", endpoint).putString("token", token)
            .putString("field", field).putInt("format", format).apply()
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ImgHostKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(ImgHostKit.ABOUT, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "第三方聚合图床 · 多 CDN · 多格式。上传接口与令牌由用户自行填写，本页仅负责转码与上传。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ImgHostKit.CONFIG, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = endpoint,
                        onValueChange = { endpoint = it; persist() },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(ImgHostKit.ENDPOINT_HINT) },
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it; persist() },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(ImgHostKit.TOKEN_HINT) },
                    )
                    OutlinedTextField(
                        value = field,
                        onValueChange = { field = it; persist() },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(ImgHostKit.FIELD_HINT) },
                    )
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ImgHostKit.FORMATS.forEachIndexed { i, value ->
                            FilterChip(
                                selected = i == format,
                                onClick = { format = i; persist() },
                                label = { Text(ImgHostKit.FORMAT_LABELS[i]) },
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { pickImage.launch(arrayOf("image/*")) }) { Text(ImgHostKit.PICK_IMAGE) }
                Button(
                    enabled = !busy && bitmap != null,
                    onClick = {
                        val image = bitmap ?: return@Button
                        if (endpoint.isBlank()) {
                            status = ImgHostKit.NEED_ENDPOINT
                            return@Button
                        }
                        busy = true
                        status = ""
                        result = ""
                        val fmt = ImgHostKit.FORMATS[format]
                        val mime = ImgHostKit.mimeOf(fmt, sourceMime)
                        val ext = ImgHostKit.extensionOf(fmt, sourceMime)
                        scope.launch {
                            val outcome = withContext(Dispatchers.IO) {
                                runCatching {
                                    val compress = when (mime) {
                                        "image/png" -> Bitmap.CompressFormat.PNG
                                        "image/webp" -> Bitmap.CompressFormat.WEBP
                                        else -> Bitmap.CompressFormat.JPEG
                                    }
                                    val bytes = ImageIo.encode(image, compress, 92)
                                    val name = "dafeiyu_${System.currentTimeMillis()}.$ext"
                                    val headers = if (token.isNotBlank()) mapOf("Authorization" to "Bearer $token") else emptyMap()
                                    MediaNet.postMultipart(endpoint.trim(), field.ifBlank { ImgHostKit.DEFAULT_FIELD }, name, mime, bytes, headers)
                                        .getOrThrow()
                                }
                            }
                            busy = false
                            outcome.onSuccess { result = it }.onFailure { status = "上传失败：" + (it.message ?: "") }
                        }
                    },
                ) { Text(ImgHostKit.UPLOAD) }
            }
            PreviewImage(bitmap, "选择图片后上传")
            if (result.isNotBlank()) {
                Card {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ImgHostKit.RESULT, style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = { clipboard.setText(AnnotatedString(result)) }) { Text(ImgHostKit.COPY) }
                        }
                        Text(result, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (status.isBlank()) {
                Text(ImgHostKit.EMPTY_RESULT, style = MaterialTheme.typography.bodySmall)
            }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
