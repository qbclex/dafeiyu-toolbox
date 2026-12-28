package com.dafeiyu.toolsapp.feature.tools.unit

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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import java.math.BigDecimal

/** 单位换算屏 —— `bk0.T` 共享计算器式界面，由 `sp6` 三张表驱动。 */
@Composable
fun UnitConverterScreen(system: UnitBoard) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("1") }
    var fromId by remember { mutableStateOf(system.defaultFromId) }
    var toId by remember { mutableStateOf(system.defaultToId) }
    val from = system.unit(fromId)
    val to = system.unit(toId)

    val value = input.trim().toBigDecimalOrNull()
    val result = value?.let { UnitConverter.convert(it, from, to) }

    fun label(unit: UnitDef): String {
        val duplicate = system.units.count { it.label == unit.label } > 1
        return if (duplicate) "${unit.label} (${unit.symbol} · ${unit.category})" else "${unit.label} (${unit.symbol})"
    }

    val unitOptions = remember(system) { system.units.map { label(it) } }
    val unitByLabel = remember(system) { system.units.associateBy { label(it) } }

    Scaffold(topBar = { TopAppBar(title = { Text(system.title) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(UnitConverter.FROM_LABEL) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Text("单位：${from.label} (${from.symbol})", style = MaterialTheme.typography.bodySmall)
            Text(UnitConverter.TO_LABEL, style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = result?.let { UnitConverter.format(it) } ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text("结果：${to.label} (${to.symbol})") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    fromId = toId.also { toId = fromId }
                }) { Text("互换 A⇄B") }
                TextButton(onClick = {
                    result ?: return@TextButton
                    writeClipboardText(context, UnitConverter.format(result))
                    toast(context, UnitConverter.COPIED_RESULT)
                }) { Text("复制结果") }
                TextButton(onClick = {
                    result ?: return@TextButton
                    writeClipboardText(context, UnitConverter.expression(input.trim(), from, to))
                    toast(context, UnitConverter.COPIED_EXPRESSION)
                }) { Text("复制算式") }
            }
            if (value == null && input.isNotBlank()) {
                Text("请输入有效数值", color = MaterialTheme.colorScheme.error)
            }
            Text("常用单位", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                system.pinned().forEach { unit ->
                    AssistChip(
                        onClick = { toId = unit.id },
                        label = { Text(unit.label) },
                    )
                }
            }
            Text("全部单位", style = MaterialTheme.typography.titleSmall)
            UnitPicker("从", unitOptions, label(from), { picked ->
                unitByLabel[picked]?.let { fromId = it.id }
            })
            UnitPicker("换成", unitOptions, label(to), { picked ->
                unitByLabel[picked]?.let { toId = it.id }
            })
            Text(
                system.units.groupBy { it.category }.entries.joinToString("\n") { (category, units) ->
                    "$category：默认共 ${units.size} 项"
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun UnitPicker(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        androidx.compose.foundation.layout.Box {
            OutlinedButton(onClick = { expanded = true }) { Text(selected) }
            androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun LengthConvertScreen() = UnitConverterScreen(UnitConverter.length)

@Composable
fun WeightConvertScreen() = UnitConverterScreen(UnitConverter.mass)

@Composable
fun VolumeConvertScreen() = UnitConverterScreen(UnitConverter.volume)
