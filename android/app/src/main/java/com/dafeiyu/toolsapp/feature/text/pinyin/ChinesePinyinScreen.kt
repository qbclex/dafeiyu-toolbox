package com.dafeiyu.toolsapp.feature.text.pinyin

import android.icu.text.Transliterator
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

/** 汉字转拼音屏 —— `b82` / `oh5`：输入汉字，调用 ICU Han-Latin 转写。 */
@Composable
fun ChinesePinyinScreen() {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun convert() {
        val text = input.trim()
        if (text.isEmpty()) {
            error = "请输入需要转换的汉字"
            result = ""
            return
        }
        error = null
        result = runCatching {
            val transliterator = Transliterator.getInstance("Han-Latin")
            transliterator.transliterate(text).replace("'", "")
        }.getOrElse { "转换失败: ${it.message}" }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("汉字转拼音") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("支持单个或多个汉字", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("请输入汉字") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { convert() }) { Text("转换拼音") }
                OutlinedButton(onClick = {
                    val clip = readClipboardText(context)
                    if (clip.isNullOrEmpty()) toast(context, "剪贴板为空") else {
                        input = clip
                        toast(context, "已粘贴")
                    }
                }) { Text("粘贴") }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (result.isNotEmpty()) {
                OutlinedTextField(
                    value = result,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("拼音") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
                OutlinedButton(onClick = {
                    writeClipboardText(context, result)
                    toast(context, "已复制")
                }) { Text("复制") }
            }
        }
    }
}
