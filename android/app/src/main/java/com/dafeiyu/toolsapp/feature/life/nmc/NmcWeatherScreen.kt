package com.dafeiyu.toolsapp.feature.life.nmc

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun NmcWeatherScreen() {
    var index by remember { mutableIntStateOf(0) }
    val chart = NmcKit.charts[index]

    Scaffold(topBar = { TopAppBar(title = { Text(NmcKit.TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NmcKit.charts.forEachIndexed { i, c ->
                    FilterChip(
                        selected = i == index,
                        onClick = { index = i },
                        label = { Text(c.name) },
                    )
                }
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(chart.url)
                    }
                },
                update = { it.loadUrl(chart.url) },
            )
            Card(Modifier.fillMaxWidth().padding(12.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(chart.name + NmcKit.INFO, style = MaterialTheme.typography.titleSmall)
                    Text(NmcKit.CATEGORY + "：" + chart.name, style = MaterialTheme.typography.bodySmall)
                    Text(NmcKit.GEN_TIME + "：" + NmcKit.UNKNOWN, style = MaterialTheme.typography.bodySmall)
                    Text(NmcKit.SOURCE + "：" + NmcKit.SOURCE_VALUE, style = MaterialTheme.typography.bodySmall)
                    Text(NmcKit.PAGE + "：" + chart.url, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
