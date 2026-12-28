package com.dafeiyu.toolsapp.feature.text.codec

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.TextOptionPicker
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 编解码屏 —— `pp3`：六种转换 + 编码/解码开关。 */
@Composable
fun EncodeScreen() {
    val context = LocalContext.current
    var kind by remember { mutableStateOf(EncodeKind.BASE64) }
    var encodeMode by remember { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun run() {
        error = null
        output = try {
            if (encodeMode) EncodeCodec.encode(kind, input) else EncodeCodec.decode(kind, input)
        } catch (t: Throwable) {
            error = "错误: ${t.message}"
            ""
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("编解码") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextOptionPicker(
                label = "转换类型",
                options = EncodeKind.entries.map { it.label },
                selected = kind.label,
                onSelect = { label -> EncodeKind.entries.firstOrNull { it.label == label }?.let { kind = it } },
            )
            Text(kind.summary, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = encodeMode, onClick = { encodeMode = true }, label = { Text("编码") })
                FilterChip(selected = !encodeMode, onClick = { encodeMode = false }, label = { Text("解码") })
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(if (encodeMode) "原文" else "编码内容") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = ::run) { Text("转换") }
                OutlinedButton(onClick = {
                    val text = readClipboardText(context)
                    if (text.isNullOrEmpty()) toast(context, "剪贴板为空")
                    else {
                        input = text.trim()
                        toast(context, "已粘贴")
                    }
                }) { Text("粘贴") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, output)
                    toast(context, "已复制")
                }, enabled = output.isNotEmpty()) { Text("复制") }
            }
            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
            Text("结果", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = output,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
            )
        }
    }
}
