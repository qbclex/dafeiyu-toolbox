package com.dafeiyu.toolsapp.feature.games

import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

/** 站点直连屏：保留原 App 的「内嵌网页 + 登录态」呈现方式。 */
@Composable
fun SiteWebBody(title: String, url: String) {
    var progress by remember { mutableStateOf(0) }
    var ready by remember { mutableStateOf(false) }
    var overlayVisible by remember { mutableStateOf(true) }

    // 页面 onPageFinished 后无障碍文本还要一点时间才出现，延迟让位避免中间出现空白屏
    LaunchedEffect(ready) {
        if (ready) {
            delay(3_000)
            overlayVisible = false
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                progress = 100
                                ready = true
                            }
                        }
                        loadUrl(url)
                    }
                },
                // 只在首次组合时加载，避免状态变化触发的重组把网页重复 reload
                update = { },
            )
            // 外部站点响应慢时先给一屏本地说明，避免长时间白屏；页面载入后自动让出
            if (overlayVisible) {
                Column(
                    Modifier.fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    Text("内嵌网页模式 · 内容由站点实时提供", style = MaterialTheme.typography.bodyMedium)
                    Text("站点响应较慢时请稍候，页面载入后会自动显示完整内容", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (progress < 100) {
                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        }
    }
}
