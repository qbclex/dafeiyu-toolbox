package com.dafeiyu.toolsapp.feature.text.ping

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
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

/** 网站测速屏 —— `ncd`：解析主机并测量 HTTP 往返延迟。 */
@Composable
fun WebsitePingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var ip by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf<PingEngine.Stats?>(null) }
    var status by remember { mutableStateOf("测速结果将显示在这里") }
    var loading by remember { mutableStateOf(false) }

    fun start() {
        val host = PingEngine.hostOf(url)
        if (host == null) {
            status = "请输入有效域名或 HTTP/HTTPS 网址"
            return
        }
        loading = true
        stats = null
        status = "测速中…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val address = InetAddress.getByName(host)
                    val target = PingEngine.normalize(url)
                    val samples = buildList {
                        repeat(3) {
                            val started = System.nanoTime()
                            val connection = URL(target).openConnection() as HttpURLConnection
                            connection.connectTimeout = 8_000
                            connection.readTimeout = 8_000
                            connection.requestMethod = "HEAD"
                            try {
                                connection.responseCode
                            } finally {
                                connection.disconnect()
                            }
                            add((System.nanoTime() - started) / 1_000_000)
                        }
                    }
                    address.hostAddress to samples
                }
            }
            loading = false
            result.onSuccess { (address, samples) ->
                ip = address
                stats = PingEngine.stats(samples)
                status = if (stats == null) PingEngine.TIMEOUT else "测速完成"
            }.onFailure {
                ip = null
                stats = null
                status = PingEngine.TIMEOUT
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("网站测速") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("网址") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { start() }, enabled = !loading) { Text("开始测速") }
                OutlinedButton(onClick = {
                    val clip = readClipboardText(context)
                    if (clip.isNullOrEmpty()) toast(context, "剪贴板为空") else {
                        url = clip
                        toast(context, "已粘贴")
                    }
                }) { Text("粘贴") }
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
            val current = stats
            if (current != null) {
                ResultLine("IP地址", ip ?: "—")
                ResultLine("主机地址", PingEngine.hostOf(url) ?: "—")
                ResultLine("最快", "${current.min} ms")
                ResultLine("最慢", "${current.max} ms")
                ResultLine("平均", "${current.avg} ms")
            }
            Text(PingEngine.HINT, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
