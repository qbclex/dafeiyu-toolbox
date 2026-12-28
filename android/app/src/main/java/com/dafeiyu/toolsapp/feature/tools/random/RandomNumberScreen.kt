package com.dafeiyu.toolsapp.feature.tools.random

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import androidx.compose.ui.platform.LocalContext

/** 随机数生成屏 —— `lx5.g`。 */
@Composable
fun RandomNumberScreen() {
    val context = LocalContext.current
    var presetIndex by remember { mutableStateOf(0) }
    var min by remember { mutableStateOf("1") }
    var max by remember { mutableStateOf("6") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun applyPreset(index: Int) {
        presetIndex = index
        val preset = RandomKit.presets[index]
        min = preset.min.toString()
        max = preset.max.toString()
        result = null
        error = null
    }

    fun roll() {
        val low = min.trim().toIntOrNull()
        val high = max.trim().toIntOrNull()
        if (low == null || high == null) {
            error = RandomKit.INVALID_RANGE
            return
        }
        val value = RandomKit.roll(low, high)
        if (value == null) {
            error = RandomKit.INVALID_RANGE
            return
        }
        error = null
        result = RandomKit.display(RandomKit.presets[presetIndex], value)
    }

    Scaffold(topBar = { TopAppBar(title = { Text("随机数生成") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(RandomKit.PRESET_TITLE, style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RandomKit.presets.forEachIndexed { index, preset ->
                    FilterChip(
                        selected = presetIndex == index,
                        onClick = { applyPreset(index) },
                        label = { Text(preset.label) },
                    )
                }
            }
            Text(RandomKit.RANGE_TITLE, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = min,
                    onValueChange = { min = it },
                    label = { Text(RandomKit.START_LABEL) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = max,
                    onValueChange = { max = it },
                    label = { Text("终点") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { roll() }, modifier = Modifier.fillMaxWidth()) { Text("生成随机数") }
            Text(RandomKit.RESULT_TITLE, style = MaterialTheme.typography.titleSmall)
            Text(
                result ?: "—",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.fillMaxWidth(),
            )
            if (result != null) {
                Button(onClick = {
                    writeClipboardText(context, result!!)
                    toast(context, "已复制")
                }) { Text("复制结果") }
            }
        }
    }
}
