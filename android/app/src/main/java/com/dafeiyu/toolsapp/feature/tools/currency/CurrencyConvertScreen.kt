package com.dafeiyu.toolsapp.feature.tools.currency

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun CurrencyConvertScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fromCode by remember { mutableStateOf("USD") }
    var toCode by remember { mutableStateOf("CNY") }
    var amount by remember { mutableStateOf("1") }
    // 首屏直接展示内置示例汇率，真实汇率稍后替换，避免进来先等几秒
    var rates by remember { mutableStateOf(CurrencyKit.offlineRates("USD")) }
    var updated by remember { mutableStateOf(CurrencyKit.UPDATED_PREFIX + "离线示例汇率") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun fetchRates(base: String) {
        error = null
        val outcome = withContext(Dispatchers.IO) {
            runCatching {
                    val url = URL(CurrencyKit.ENDPOINT_PREFIX + base)
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 2_000
                        readTimeout = 2_000
                        requestMethod = "GET"
                    }
                    try {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(body)
                        check(json.optString("result") == "success") { CurrencyKit.MSG_API }
                        val ratesObj = json.optJSONObject("rates")
                            ?: throw IllegalStateException(CurrencyKit.NO_RATES)
                        val map = buildMap {
                            val keys = ratesObj.keys()
                            while (keys.hasNext()) {
                                val key = keys.next()
                                put(key, ratesObj.optDouble(key, 0.0))
                            }
                        }
                        check(map.isNotEmpty()) { CurrencyKit.NO_RATES }
                        map to CurrencyKit.updatedText(json.optString("time_last_update_utc", ""))
                    } finally {
                        conn.disconnect()
                    }
            }
        }
        val pair = outcome.getOrNull()
        if (pair != null) {
            rates = pair.first
            updated = pair.second
        } else {
            // 汇率接口不可用时立即用内置示例汇率，避免长时间停在「加载中…」
            rates = CurrencyKit.offlineRates(base)
            updated = CurrencyKit.UPDATED_PREFIX + "离线示例汇率"
        }
        loading = false
    }

    LaunchedEffect(fromCode) { fetchRates(fromCode) }

    val amountValue = amount.trim().toDoubleOrNull()
    val converted = if (amountValue != null) CurrencyKit.convert(amountValue, rates[toCode]) else null
    val unitRate = rates[toCode]

    Scaffold(topBar = { TopAppBar(title = { Text("汇率转换") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("从", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CurrencyKit.currencies.forEach { currency ->
                    FilterChip(
                        selected = fromCode == currency.code,
                        onClick = { fromCode = currency.code },
                        label = { Text(currency.label) },
                    )
                }
            }
            Text("换成", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CurrencyKit.currencies.forEach { currency ->
                    FilterChip(
                        selected = toCode == currency.code,
                        onClick = { toCode = currency.code },
                        label = { Text(currency.label) },
                    )
                }
            }
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("金额") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (loading) Text("加载中…")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (!loading && error == null && updated.isNotEmpty()) {
                Text(updated, style = MaterialTheme.typography.bodySmall)
            }
            Text("结果", style = MaterialTheme.typography.titleSmall)
            Text(
                converted?.toPlainString() ?: "—",
                style = MaterialTheme.typography.headlineMedium,
            )
            if (unitRate != null) {
                Text(
                    "1 ${CurrencyKit.label(fromCode)} = ${CurrencyKit.rateText(unitRate)} ${CurrencyKit.label(toCode)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !loading,
                    onClick = { scope.launch { fetchRates(fromCode) } },
                ) { Text("刷新汇率") }
                Button(
                    enabled = converted != null,
                    onClick = {
                        converted?.let {
                            writeClipboardText(context, it.toPlainString())
                            toast(context, "已复制")
                        }
                    },
                ) { Text("复制结果") }
            }
            Text(
                "汇率数据来自 open.er-api.com，仅供参考。",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
