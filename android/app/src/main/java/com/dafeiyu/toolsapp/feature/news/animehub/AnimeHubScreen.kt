package com.dafeiyu.toolsapp.feature.news.animehub

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AnimeHubScreen() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf<List<AnimeHubKit.Entry>>(AnimeHubKit.offline(0)) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(tab, reload) {
        error = null
        entries = AnimeHubKit.offline(tab)
        val url = if (tab == 0) AnimeHubKit.HOME_URL else AnimeHubKit.CALENDAR_URL
        // 站点改版后常拿不到 __NEXT_DATA__，2 秒读超时快速降级，避免首屏长时间转圈
        val html = runCatching {
                withContext(Dispatchers.IO) {
                    NewsNet.get(url, userAgent = NewsNet.UA_MOBILE, readTimeoutMs = 2_000)
                        .getOrNull()
                }
        }.getOrNull()
        val parsed = html?.let { runCatching { AnimeHubKit.parse(it) }.getOrNull() }.orEmpty()
        if (parsed.isNotEmpty()) entries = parsed
    }

    Scaffold(topBar = { TopAppBar(title = { Text(AnimeHubKit.TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(AnimeHubKit.TAB_HOME) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(AnimeHubKit.TAB_CALENDAR) })
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (loading) Text(AnimeHubKit.LOADING)
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload++ }) { Text("重试") }
                }
                entries.forEach { entry ->
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.bodyLarge)
                            if (entry.section.isNotBlank()) {
                                Text(
                                    entry.section,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.link))) }
                        }) { Text(AnimeHubKit.OPEN) }
                    }
                }
            }
        }
    }
}
