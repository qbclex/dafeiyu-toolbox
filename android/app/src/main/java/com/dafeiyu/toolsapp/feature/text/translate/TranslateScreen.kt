package com.dafeiyu.toolsapp.feature.text.translate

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.TextOptionPicker
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object TranslateSecrets {
    var secretId: String = ""
    var secretKey: String = ""
}

/** 翻译屏 —— `kgc`：源/目标语言、多行文本、腾讯云 TMT 翻译。 */
@Composable
fun TranslateScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf(TranslateLanguages.SOURCE[0]) }
    var target by remember { mutableStateOf(TranslateLanguages.TARGET.first { it.code == "en" }) }
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun translate() {
        if (input.isBlank()) {
            status = TranslateLanguages.MESSAGE_EMPTY
            return
        }
        if (source.code == target.code) {
            status = TranslateLanguages.MESSAGE_SAME
            return
        }
        if (TranslateSecrets.secretId.isEmpty() || TranslateSecrets.secretKey.isEmpty()) {
            status = TranslateLanguages.MESSAGE_NO_SECRET
            return
        }
        loading = true
        status = "翻译中…"
        val text = input
        val from = source.code
        val to = target.code
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { runCatching { request(text, from, to) } }
            loading = false
            outcome.onSuccess {
                result = it
                status = null
            }.onFailure {
                result = ""
                status = TranslateLanguages.MESSAGE_FAILED
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("翻译") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextOptionPicker("源语言", TranslateLanguages.SOURCE.map { it.label }, source.label, { label ->
                source = TranslateLanguages.SOURCE.first { it.label == label }
            })
            TextOptionPicker("目标语言", TranslateLanguages.TARGET.map { it.label }, target.label, { label ->
                target = TranslateLanguages.TARGET.first { it.label == label }
            })
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("需要翻译的内容") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 5,
            )
            Text(TranslateLanguages.HINT, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { translate() }, enabled = !loading) { Text("开始翻译") }
                OutlinedButton(onClick = {
                    val clip = readClipboardText(context)
                    if (clip.isNullOrEmpty()) toast(context, "剪贴板为空") else {
                        input = clip
                        toast(context, "已粘贴")
                    }
                }) { Text("粘贴") }
            }
            status?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (result.isNotEmpty()) {
                OutlinedTextField(
                    value = result,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("结果") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                )
                OutlinedButton(onClick = {
                    writeClipboardText(context, result)
                    toast(context, "已复制")
                }) { Text("复制译文") }
            }
        }
    }
}

private fun request(text: String, source: String, target: String): String {
    val timestamp = System.currentTimeMillis() / 1000
    val payload = Tc3Signer.payload(text, source, target)
    val authorization = Tc3Signer.authorization(TranslateSecrets.secretId, TranslateSecrets.secretKey, timestamp, payload)
    val connection = URL("https://${Tc3Signer.HOST}").openConnection() as HttpURLConnection
    connection.requestMethod = "POST"
    connection.connectTimeout = 15_000
    connection.readTimeout = 20_000
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", Tc3Signer.CONTENT_TYPE)
    connection.setRequestProperty("Host", Tc3Signer.HOST)
    connection.setRequestProperty("X-TC-Action", Tc3Signer.ACTION)
    connection.setRequestProperty("X-TC-Timestamp", timestamp.toString())
    connection.setRequestProperty("X-TC-Version", Tc3Signer.VERSION)
    connection.setRequestProperty("X-TC-Region", Tc3Signer.REGION)
    connection.setRequestProperty("Authorization", authorization)
    connection.outputStream.use { it.write(payload.toByteArray()) }

    val code = connection.responseCode
    if (code !in 200..299) throw IllegalStateException("HTTP $code")
    val body = connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
    val response = JSONObject(body).optJSONObject("Response")
        ?: throw IllegalStateException("响应格式异常")
    response.optJSONObject("Error")?.let { error ->
        throw IllegalStateException(error.optString("Message", "翻译请求失败"))
    }
    return response.optString("TargetText").takeIf { it.isNotEmpty() }
        ?: throw IllegalStateException("未返回译文")
}
