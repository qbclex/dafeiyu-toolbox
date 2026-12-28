package com.dafeiyu.toolsapp.feature.text.morse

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
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 摩斯电码屏 —— `t97.a` 布局 + 编解码动作。 */
@Composable
fun MorseScreen() {
    val context = LocalContext.current
    var encodeMode by remember { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }

    Scaffold(topBar = { TopAppBar(title = { Text("摩斯电码") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = encodeMode, onClick = { encodeMode = true }, label = { Text("字母转电码") })
                FilterChip(selected = !encodeMode, onClick = { encodeMode = false }, label = { Text("电码转字母") })
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(if (encodeMode) "文本" else "摩斯电码") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    output = if (encodeMode) MorseCodec.encode(input) else MorseCodec.decode(input)
                }) { Text("转换") }
                OutlinedButton(onClick = {
                    val text = readClipboardText(context)
                    if (text.isNullOrEmpty()) {
                        toast(context, MorseCodec.CLIP_EMPTY)
                    } else {
                        input = text.trim()
                        toast(context, MorseCodec.PASTED)
                    }
                }) { Text("粘贴") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, output)
                    toast(context, "已复制")
                }, enabled = output.isNotEmpty()) { Text("复制") }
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
