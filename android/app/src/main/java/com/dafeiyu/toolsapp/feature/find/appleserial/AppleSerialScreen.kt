package com.dafeiyu.toolsapp.feature.find.appleserial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 苹果序列号查询 —— `l22`/`t72` 屏；离线解析格式，不联网。 */
@Composable
fun AppleSerialScreen() {
    var input by remember { mutableStateOf("") }
    var info by remember { mutableStateOf<SerialInfo?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text(AppleSerialKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(AppleSerialKit.INPUT_HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { info = AppleSerialKit.analyze(input) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("查询") }
            val result = info
            if (result == null) {
                Card(Modifier.fillMaxWidth()) {
                    Text(AppleSerialKit.EMPTY_RESULT, Modifier.padding(16.dp))
                }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(result.format.label, fontWeight = FontWeight.Bold)
                        Text(result.raw, style = MaterialTheme.typography.bodySmall)
                        if (result.factoryCode.isNotBlank()) Text("工厂代码：${result.factoryCode}")
                        if (result.weekText.isNotBlank()) Text("生产周次：${result.weekText}")
                        Text(result.note, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(
                "提示：序列号可在「设置 → 通用 → 关于本机」中长按复制。",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
