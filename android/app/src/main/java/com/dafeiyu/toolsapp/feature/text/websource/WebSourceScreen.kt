package com.dafeiyu.toolsapp.feature.text.websource

import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

/** 网页源码获取屏 —— `obd`：URL 规范化、抓取 HTML、复制与导出。 */
@Composable
fun WebSourceScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun fetch() {
        val normalized = UrlNormalizer.normalize(url)
        if (!UrlNormalizer.isValid(normalized)) {
            status = "请输入有效域名或 HTTP/HTTPS 网址"
            return
        }
        url = normalized
        loading = true
        status = "正在处理…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val connection = URL(normalized).openConnection()
                    connection.connectTimeout = 15_000
                    connection.readTimeout = 20_000
                    (connection.getInputStream() ?: return@runCatching "").use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    }
                }
            }
            loading = false
            result.onSuccess {
                source = it
                status = "获取成功，共 ${it.length} 字符"
            }.onFailure {
                source = ""
                status = "获取失败：请检查网址是否正确，网络是否可用"
            }
        }
    }

    fun export() {
        if (source.isEmpty()) return
        scope.launch {
            val message = withContext(Dispatchers.IO) { exportHtml(context, source) }
            toast(context, message)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("网页源码获取") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("网址") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { fetch() }, enabled = !loading) { Text("获取源码") }
                OutlinedButton(onClick = {
                    val clip = readClipboardText(context)
                    if (clip.isNullOrEmpty()) toast(context, "剪贴板为空") else {
                        url = clip
                        toast(context, "已粘贴")
                    }
                }) { Text("粘贴") }
            }
            status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (source.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        writeClipboardText(context, source)
                        toast(context, "已复制源码")
                    }) { Text("复制源码") }
                    OutlinedButton(onClick = { export() }) { Text("导出 HTML") }
                }
                OutlinedTextField(
                    value = source,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("网页源码") },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    minLines = 10,
                )
            }
            Text(
                "导出网页源码会保存为 HTML 到 Download/大肥鱼 文件夹，便于用浏览器或编辑器打开。",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun exportHtml(context: android.content.Context, html: String): String = runCatching {
    val fileName = "source_${System.currentTimeMillis()}.html"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/html")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return "导出失败: 无法创建文件"
        context.contentResolver.openOutputStream(uri)?.use { it.write(html.toByteArray()) }
        com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, fileName, "网页源码")
        "已导出到 Download/大肥鱼"
    } else {
        "导出失败: 当前系统版本不支持"
    }
}.getOrElse { "导出失败: ${it.message}" }
