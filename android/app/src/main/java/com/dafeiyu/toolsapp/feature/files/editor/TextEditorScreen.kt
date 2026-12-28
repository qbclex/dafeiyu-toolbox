package com.dafeiyu.toolsapp.feature.files.editor

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TextEditorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(TextEditorKit.colors.first()) }

    Scaffold(topBar = {
        TopAppBar(title = { Text(TextEditorKit.TITLE) }, actions = {
            TextButton(onClick = {
                if (text.isEmpty()) {
                    toast(context, TextEditorKit.EMPTY_TEXT)
                } else {
                    scope.launch {
                        val name = TextEditorKit.exportFileName(System.currentTimeMillis())
                        val message = withContext(Dispatchers.IO) { exportText(context, name, text) }
                        toast(context, message)
                    }
                }
            }) { Text(TextEditorKit.EXPORT) }
            TextButton(onClick = {
                text = ""
                toast(context, TextEditorKit.CLEARED)
            }) { Text(TextEditorKit.CLEAR) }
        })
    }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TextEditorKit.colors) { candidate ->
                    FilterChip(
                        selected = color.label == candidate.label,
                        onClick = { color = candidate },
                        label = { Text(candidate.label) },
                    )
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().weight(1f),
                placeholder = { Text(TextEditorKit.HINT) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = color.argb?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurface,
                ),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(TextEditorKit.statsText(text), style = MaterialTheme.typography.labelMedium)
                Text(TextEditorKit.COLOR_LABEL + "：" + color.label, style = MaterialTheme.typography.labelMedium)
            }
            Text(TextEditorKit.EXPORT_PERMISSION, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun exportText(context: Context, name: String, text: String): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "当前系统版本不支持"
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("无法创建文件")
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, name, "文本编辑器")
        TextEditorKit.EXPORT_OK
    }.getOrElse { TextEditorKit.EXPORT_FAIL + (it.message ?: "") }
}
