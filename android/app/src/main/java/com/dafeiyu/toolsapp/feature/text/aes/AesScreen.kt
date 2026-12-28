package com.dafeiyu.toolsapp.feature.text.aes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.TextOptionPicker
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlin.random.Random

/** AES 加解密屏 —— `gc`：操作/模式/填充/编码选项 + 密钥 IV + 结果。 */
@Composable
fun AesScreen() {
    val context = LocalContext.current
    var operation by remember { mutableStateOf(AesOperation.ENCRYPT) }
    var mode by remember { mutableStateOf(AesMode.CBC) }
    var padding by remember { mutableStateOf(AesPadding.PKCS7) }
    var keyCharset by remember { mutableStateOf(AesCharset.UTF8) }
    var textCharset by remember { mutableStateOf(AesCharset.UTF8) }
    var cipherCharset by remember { mutableStateOf(AesOutput.BASE64) }
    var key by remember { mutableStateOf("") }
    var iv by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    fun execute() {
        val outcome = AesEngine.run(
            AesConfig(
                operation = operation,
                input = input,
                mode = mode,
                padding = padding,
                key = key,
                keyCharset = keyCharset,
                iv = iv,
                textCharset = textCharset,
                cipherCharset = cipherCharset,
            ),
        )
        result = when (outcome) {
            is AesOutcome.Ok -> outcome.value
            is AesOutcome.Error -> "错误: ${outcome.message}"
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("AES 加解密") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AesOperation.entries.forEach { op ->
                    FilterChip(selected = operation == op, onClick = { operation = op }, label = { Text(op.label) })
                }
            }
            TextOptionPicker("模式", AesMode.entries.map { it.code }, mode.code, { code ->
                mode = AesMode.entries.first { it.code == code }
            })
            TextOptionPicker("填充", AesPadding.entries.map { it.label }, padding.label, { label ->
                padding = AesPadding.entries.first { it.label == label }
            })
            TextOptionPicker("密钥编码", AesCharset.entries.map { it.label }, keyCharset.label, { label ->
                keyCharset = AesCharset.entries.first { it.label == label }
            })
            TextOptionPicker("明文编码", AesCharset.entries.map { it.label }, textCharset.label, { label ->
                textCharset = AesCharset.entries.first { it.label == label }
            })
            TextOptionPicker("密文格式", AesOutput.entries.map { it.label }, cipherCharset.label, { label ->
                cipherCharset = AesOutput.entries.first { it.label == label }
            })

            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("密钥（16/24/32 字节）") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { key = randomString(16) }) { Text("随机 16") }
                OutlinedButton(onClick = { key = randomString(24) }) { Text("随机 24") }
                OutlinedButton(onClick = { key = randomString(32) }) { Text("随机 32") }
            }

            OutlinedTextField(
                value = iv,
                onValueChange = { iv = it },
                label = { Text(if (mode == AesMode.GCM) "Nonce" else "IV（16 字节）") },
                enabled = mode != AesMode.ECB,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { iv = randomString(if (mode == AesMode.GCM) 12 else 16) }, enabled = mode != AesMode.ECB) {
                    Text("随机 IV")
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(if (operation == AesOperation.ENCRYPT) "明文" else "密文") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
            Button(onClick = { execute() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (operation == AesOperation.ENCRYPT) "加密" else "解密")
            }
            if (result.isNotEmpty()) {
                OutlinedTextField(
                    value = result,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("结果") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                OutlinedButton(onClick = {
                    writeClipboardText(context, result)
                    toast(context, "已复制")
                }) { Text("复制结果") }
            }
            Text(
                "提示：PKCS7 映射为 PKCS5Padding；零填充会在加密前补 0、解密后去掉尾部 0。GCM 模式 Nonce 推荐 12 字节。",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun randomString(length: Int): String {
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    val random = Random.Default
    return buildString(length) { repeat(length) { append(alphabet[random.nextInt(alphabet.length)]) } }
}
