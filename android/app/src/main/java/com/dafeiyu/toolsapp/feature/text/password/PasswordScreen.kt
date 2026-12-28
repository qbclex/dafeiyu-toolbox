package com.dafeiyu.toolsapp.feature.text.password

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 随机密码屏 —— `cx5.c`：长度滑杆 + 四类字符开关 + 生成/复制。 */
@Composable
fun PasswordScreen() {
    val context = LocalContext.current
    var length by remember { mutableFloatStateOf(PasswordGenerator.DEFAULT_LENGTH.toFloat()) }
    var digits by remember { mutableStateOf(true) }
    var upper by remember { mutableStateOf(true) }
    var lower by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }

    fun regenerate() {
        val value = PasswordGenerator.generate(
            length = length.toInt(),
            digits = digits,
            upper = upper,
            lower = lower,
            symbols = symbols,
        )
        if (value.isEmpty()) {
            toast(context, PasswordGenerator.NO_TYPE_SELECTED)
        } else {
            password = value
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("随机密码") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("生成的密码", style = MaterialTheme.typography.titleSmall)
            Text(
                password.ifEmpty { "—" },
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FontFamily.Monospace,
                fontSize = 20.sp,
            )
            Text("长度：${length.toInt()}", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = length,
                onValueChange = { length = it },
                valueRange = PasswordGenerator.MIN_LENGTH.toFloat()..PasswordGenerator.MAX_LENGTH.toFloat(),
                steps = PasswordGenerator.MAX_LENGTH - PasswordGenerator.MIN_LENGTH - 1,
            )
            ToggleRow("数字 0-9", digits) { digits = it }
            ToggleRow("大写 A-Z", upper) { upper = it }
            ToggleRow("小写 a-z", lower) { lower = it }
            ToggleRow("符号 !@#", symbols) { symbols = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = ::regenerate) { Text("生成密码") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, password)
                    toast(context, "已复制")
                }, enabled = password.isNotEmpty()) { Text("复制密码") }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
