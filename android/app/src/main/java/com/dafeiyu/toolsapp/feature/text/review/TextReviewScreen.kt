package com.dafeiyu.toolsapp.feature.text.review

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
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

@Composable
fun TextReviewScreen() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var find by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    val summary = remember(text) { TextReviewOps.summarize(text) }

    Scaffold(topBar = { TopAppBar(title = { Text("文案审查") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("输入您要审查的文本") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
            )
            Text(
                "审查结果：${summary.chars} 字符 · ${summary.lines} 行 · ${summary.spaces} 个空格 · ${summary.emptyLines} 个空行",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { text = TextReviewOps.deleteSpaces(text) }) { Text("删除空格") }
                OutlinedButton(onClick = { text = TextReviewOps.deleteEmptyLines(text) }) { Text("删除空行") }
            }
            OutlinedTextField(
                value = find,
                onValueChange = { find = it },
                label = { Text("查找文本") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = replacement,
                onValueChange = { replacement = it },
                label = { Text("替换为") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { text = TextReviewOps.replace(text, find, replacement) }, enabled = find.isNotEmpty()) {
                    Text("替换文本")
                }
                OutlinedButton(onClick = {
                    val clip = readClipboardText(context)
                    if (clip.isNullOrEmpty()) toast(context, "剪贴板为空") else {
                        text = clip
                        toast(context, "已粘贴")
                    }
                }) { Text("粘贴") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, text)
                    toast(context, "已复制")
                }, enabled = text.isNotEmpty()) { Text("复制全部") }
            }
        }
    }
}
