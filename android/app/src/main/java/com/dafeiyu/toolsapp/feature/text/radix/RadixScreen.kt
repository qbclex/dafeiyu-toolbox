package com.dafeiyu.toolsapp.feature.text.radix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import com.dafeiyu.toolsapp.feature.text.TextOptionPicker
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 进制转换屏 —— `l99.a`：输入 + 源进制选择 + 四进制结果。 */
@Composable
fun RadixScreen() {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var from by remember { mutableStateOf(Radix.DEC) }
    val result = remember(input, from) { RadixConvert.convert(input, from) }

    Scaffold(topBar = { TopAppBar(title = { Text("进制转换") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextOptionPicker(
                label = "输入进制",
                options = Radix.entries.map { it.label },
                selected = from.label,
                onSelect = { label -> Radix.entries.firstOrNull { it.label == label }?.let { from = it } },
            )
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("${from.label}数值") },
                modifier = Modifier.fillMaxWidth(),
            )
            when (result) {
                is RadixResult.Error -> Text(
                    result.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                is RadixResult.Ok -> {
                    Radix.entries.forEach { radix ->
                        HorizontalDivider()
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(radix.label, style = MaterialTheme.typography.labelMedium)
                                Text(result.values[radix].orEmpty(), style = MaterialTheme.typography.bodyLarge)
                            }
                            TextButton(onClick = {
                                writeClipboardText(context, result.values[radix].orEmpty())
                                toast(context, "已复制")
                            }) { Text("复制") }
                        }
                    }
                }
            }
        }
    }
}
