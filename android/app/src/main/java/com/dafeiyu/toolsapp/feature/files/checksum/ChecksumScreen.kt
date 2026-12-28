package com.dafeiyu.toolsapp.feature.files.checksum

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun displayName(context: android.content.Context, uri: android.net.Uri): String {
    val projection = arrayOf(android.provider.OpenableColumns.DISPLAY_NAME)
    return runCatching {
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment.orEmpty()
}

/** 文件哈希校验 —— 对齐 `vv1.c` / `u34`：五算法结果、长度识别、粘贴比对、大小写切换。 */
@Composable
fun ChecksumScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fileName by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<ChecksumRow>>(emptyList()) }
    var expected by remember { mutableStateOf("") }
    var upper by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("无法读取文件")
                    displayName(context, uri) to ChecksumKit.compute(bytes)
                }
            }
            busy = false
            result.onSuccess { (name, computed) ->
                fileName = name
                rows = computed
            }.onFailure { toast(context, it.message ?: "读取失败") }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ChecksumKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("选择任意文件，流式计算 CRC32 / MD5 / SHA-1 / SHA-256 / SHA-512。", style = MaterialTheme.typography.bodySmall)
                    FilledTonalButton(onClick = { picker.launch("*/*") }) { Text("选择文件") }
                    Text(
                        when {
                            busy -> ChecksumKit.READING
                            fileName.isNotBlank() -> "已选择：$fileName"
                            else -> ChecksumKit.NO_FILE
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Text(ChecksumKit.RESULT, style = MaterialTheme.typography.titleMedium)
            if (rows.isEmpty()) {
                Text(ChecksumKit.NO_FILE, style = MaterialTheme.typography.bodyMedium)
            } else {
                rows.forEach { row ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${row.algorithm.label} (${row.algorithm.hexLength}位)", style = MaterialTheme.typography.labelLarge)
                                TextButton(onClick = {
                                    val text = ChecksumKit.format(row.hex, upper)
                                    writeClipboardText(context, text)
                                    toast(context, "已复制 ${row.algorithm.label}")
                                }) { Text("复制") }
                            }
                            Text(
                                ChecksumKit.format(row.hex, upper),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            )
                        }
                    }
                }
            }

            Text(ChecksumKit.COMPARE_TITLE, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !upper, onClick = { upper = false }, label = { Text(ChecksumKit.LOWER_LABEL) })
                FilterChip(selected = upper, onClick = { upper = true }, label = { Text(ChecksumKit.UPPER_LABEL) })
            }
            OutlinedTextField(
                value = expected,
                onValueChange = { expected = it },
                label = { Text(ChecksumKit.PASTE_COMPARE) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            )
            Text(ChecksumKit.detectedKind(expected), style = MaterialTheme.typography.bodySmall)
            if (rows.isNotEmpty() && expected.isNotBlank()) {
                Text(ChecksumKit.verdict(expected, rows), style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    enabled = rows.isNotEmpty(),
                    onClick = {
                        writeClipboardText(context, ChecksumKit.report(rows, upper))
                        toast(context, "已复制全套报告")
                    },
                ) { Text(ChecksumKit.COPY_ALL) }
                TextButton(onClick = {
                    val text = readClipboardText(context).orEmpty()
                    if (text.isBlank()) toast(context, "剪贴板为空") else expected = text
                }) { Text(ChecksumKit.PASTE_COMPARE) }
            }
        }
    }
}
