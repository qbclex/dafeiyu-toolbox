package com.dafeiyu.toolsapp.feature.text.json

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import org.json.JSONArray
import org.json.JSONObject

/** JSON 工具屏 —— `uw.n`：校验、格式化、压缩与快速骨架。 */
@Composable
fun JsonEditorScreen() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var formatted by remember { mutableStateOf("") }

    fun parse(): Any? {
        val raw = text.trim()
        if (raw.isEmpty()) return null
        return try {
            when {
                raw.startsWith("[") -> JSONArray(raw)
                else -> JSONObject(raw)
            }
        } catch (t: Throwable) {
            throw IllegalArgumentException("解析失败: ${t.message}")
        }
    }

    fun format(indent: Int) {
        error = null
        try {
            val data = parse() ?: run {
                error = "JSON 格式错误"
                return
            }
            formatted = when (data) {
                is JSONArray -> data.toString(if (indent > 0) indent else 0)
                is JSONObject -> data.toString(if (indent > 0) indent else 0)
                else -> "{\n  \"value\": $data\n}"
            }
            if (indent > 0 && text.isNotBlank()) text = formatted
        } catch (t: Throwable) {
            error = t.message ?: "JSON 格式错误"
            formatted = ""
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("JSON 工具") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("JSON 可视化编辑器", style = MaterialTheme.typography.titleMedium)
            Text(
                "从一个 JSON 开始：新建对象、粘贴、获取网络 JSON，或直接输入文本。",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    error = null
                },
                label = { Text("JSON 文本") },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                minLines = 8,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { text = "{\n  \n}" }) { Text("新建对象") }
                OutlinedButton(onClick = { text = "[\n  \n]" }) { Text("新建数组") }
                OutlinedButton(onClick = {
                    val clip = readClipboardText(context)
                    if (clip.isNullOrEmpty()) toast(context, "剪贴板为空") else {
                        text = clip
                        error = null
                        toast(context, "已粘贴")
                    }
                }) { Text("粘贴 JSON") }
                OutlinedButton(onClick = {
                    text = ""
                    formatted = ""
                    error = null
                }) { Text("清空") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { format(2) }) { Text("格式化") }
                OutlinedButton(onClick = { format(0) }) { Text("压缩") }
                OutlinedButton(onClick = {
                    val content = text
                    writeClipboardText(context, content)
                    toast(context, "JSON 已复制到剪贴板")
                }, enabled = text.isNotEmpty()) { Text("复制 JSON") }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (formatted.isNotEmpty() && error == null) {
                Text("输出", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = formatted,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    minLines = 4,
                )
            }
        }
    }
}
