package com.dafeiyu.toolsapp.feature.tools.finance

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

@Composable
fun FinanceCalculatorScreen() {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(FinanceKit.MODE_LOAN) }
    var amount by remember { mutableStateOf("100") }
    var rate by remember { mutableStateOf("3.6") }
    var duration by remember { mutableStateOf("30") }
    var frequencyIndex by remember { mutableStateOf(0) }
    var equalPrincipal by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun switchMode(newMode: Int) {
        mode = newMode
        results = emptyList()
        error = null
        when (newMode) {
            FinanceKit.MODE_LOAN -> {
                amount = "100"; rate = "3.6"; duration = "30"; frequencyIndex = 0
            }
            FinanceKit.MODE_COMPOUND -> {
                amount = "10000"; rate = "5"; duration = "10"; frequencyIndex = 0
            }
            FinanceKit.MODE_DCA -> {
                amount = "1000"; rate = "8"; duration = "10"; frequencyIndex = 3
            }
            else -> {
                amount = "10000"; rate = "1200"; duration = "180"
            }
        }
    }

    fun calculate() {
        val amountValue = amount.trim().toDoubleOrNull()
        val rateValue = rate.trim().toDoubleOrNull()
        val durationValue = duration.trim().toDoubleOrNull()
        if (amountValue == null || rateValue == null || durationValue == null) {
            error = "请输入有效数字"
            results = emptyList()
            return
        }
        try {
            results = FinanceKit.compute(
                mode = mode,
                principal = amountValue,
                rate = rateValue,
                duration = durationValue,
                frequency = FinanceKit.frequencies[frequencyIndex].perYear,
                equalPrincipal = equalPrincipal,
            )
            error = null
        } catch (e: IllegalArgumentException) {
            error = e.message
            results = emptyList()
        }
    }

    val amountLabel = when (mode) {
        FinanceKit.MODE_LOAN -> "贷款金额（万元）"
        FinanceKit.MODE_DCA -> "每期投入（元）"
        else -> "本金（元）"
    }
    val rateLabel = if (mode == FinanceKit.MODE_ANNUALIZED) "收益金额（元）" else "年利率（%）"
    val durationLabel = if (mode == FinanceKit.MODE_ANNUALIZED) "持有天数（天）" else "期限（年）"
    val showFrequency = mode == FinanceKit.MODE_COMPOUND || mode == FinanceKit.MODE_DCA

    Scaffold(topBar = { TopAppBar(title = { Text("金融计算") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TabRow(selectedTabIndex = mode) {
                FinanceKit.tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = mode == index,
                        onClick = { switchMode(index) },
                        text = { Text(title) },
                    )
                }
            }
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text(amountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = rate,
                onValueChange = { rate = it },
                label = { Text(rateLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = duration,
                onValueChange = { duration = it },
                label = { Text(durationLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (showFrequency) {
                Text("频率", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FinanceKit.frequencies.forEachIndexed { index, frequency ->
                        FilterChip(
                            selected = frequencyIndex == index,
                            onClick = { frequencyIndex = index },
                            label = { Text(frequency.label) },
                        )
                    }
                }
            }
            if (mode == FinanceKit.MODE_LOAN) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("等额本金", modifier = Modifier.weight(1f))
                    Switch(checked = equalPrincipal, onCheckedChange = { equalPrincipal = it })
                }
            }
            Button(onClick = { calculate() }, modifier = Modifier.fillMaxWidth()) { Text("计算") }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (results.isNotEmpty()) {
                Text("结果", style = MaterialTheme.typography.titleSmall)
                results.forEach { (label, value) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, modifier = Modifier.weight(1f))
                        Text(FinanceKit.format(value), style = MaterialTheme.typography.titleMedium)
                    }
                }
                Button(onClick = {
                    val text = results.joinToString("\n") { (label, value) -> "$label: ${FinanceKit.format(value)}" }
                    writeClipboardText(context, text)
                    toast(context, "已复制")
                }) { Text("复制结果") }
            }
            Text(
                FinanceKit.hints[mode],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
