package com.dafeiyu.toolsapp.feature.games.mc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** MC版本库 —— `r57.f`。 */
@Composable
fun McVersionScreen() {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var all by remember { mutableStateOf<List<McVersionKit.Release>>(emptyList()) }
    var series by remember { mutableStateOf(McVersionKit.SERIES.first()) }
    var arch by remember { mutableStateOf(McVersionKit.ARCHS.first()) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(tick) {
        loading = true
        failed = false
        val body = withContext(Dispatchers.IO) {
            NewsNet.get(McVersionKit.URL, readTimeoutMs = 6_000).getOrNull()
        }
        all = body?.let(McVersionKit::parse).orEmpty().ifEmpty { McVersionKit.offline() }
        failed = false
        loading = false
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(McVersionKit.TITLE) }, actions = { TextButton(onClick = { tick++ }) { Text("刷新") } })
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            LazyRow(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(McVersionKit.SERIES) { s ->
                    FilterChip(selected = s == series, onClick = { series = s }, label = { Text(s) })
                }
            }
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                McVersionKit.ARCHS.forEach { a ->
                    FilterChip(selected = a == arch, onClick = { arch = a }, label = { Text(a) })
                }
            }
            when {
                loading -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(Modifier.padding(24.dp))
                }
                failed -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Text(McVersionKit.FAIL, modifier = Modifier.padding(16.dp))
                    Button(onClick = { tick++ }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("重试") }
                }
                else -> {
                    val list = McVersionKit.filter(all, series)
                    if (list.isEmpty()) {
                        Text(McVersionKit.EMPTY, modifier = Modifier.padding(16.dp))
                    } else {
                        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                            items(list) { release ->
                                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                            Text(release.version, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            Text(McVersionKit.statusText(release), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(McVersionKit.metaText(release), style = MaterialTheme.typography.bodySmall)
                                        val link = release.link(arch)
                                        TextButton(onClick = {
                                            if (link.isBlank()) toast(context, "该架构暂无下载链接") else openLink(context, link)
                                        }) { Text("下载 " + arch) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
