package com.dafeiyu.toolsapp.feature.text.numberscript

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 数字转上下标屏 —— `qld.i0`（下标）与上标表。 */
@Composable
fun NumberScriptScreen() {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    val superscript = remember(input) { NumberScript.superscript(input) }
    val subscript = remember(input) { NumberScript.subscript(input) }

    @Composable
    fun ResultRow(label: String, value: String) {
        Column {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(value.ifEmpty { "—" }, style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = {
                    writeClipboardText(context, value)
                    toast(context, "已复制")
                }, enabled = value.isNotEmpty()) { Text("复制") }
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("数字转上下标") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("输入文本") },
                modifier = Modifier.fillMaxWidth(),
            )
            ResultRow("上标", superscript)
            ResultRow("下标", subscript)
        }
    }
}
