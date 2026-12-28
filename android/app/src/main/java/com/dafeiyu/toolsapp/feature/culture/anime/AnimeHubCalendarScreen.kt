package com.dafeiyu.toolsapp.feature.culture.anime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.animehub.AnimeHubKit
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AnimeHubCalendarScreen() {
    val context = LocalContext.current
    var entries by remember { mutableStateOf<List<AnimeHubKit.Entry>>(AnimeHubKit.offline(1)) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        error = null
        entries = AnimeHubKit.offline(1)
        // 3 秒总超时快速降级，避免站点不可达时首屏长时间转圈
        val bytes = runCatching {
                withContext(Dispatchers.IO) {
                    MediaNet.getBytes(AnimeHubKit.CALENDAR_URL, readTimeoutMs = 3_000).getOrNull()
                }
        }.getOrNull()
        val parsed = bytes?.let {
            runCatching { AnimeHubKit.parse(String(it, Charsets.UTF_8), limit = 120) }.getOrNull()
        }.orEmpty()
        if (parsed.isNotEmpty()) entries = parsed
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AnimeHubKit.TAB_CALENDAR) },
                actions = { TextButton(onClick = { reload += 1 }) { Text("刷新") } },
            )
        },
    ) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text("重试") }
                }
                entries.isEmpty() -> Text(AnimeHubKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(entries, key = { it.link + it.title }) { entry ->
                        Row(
                            Modifier.fillMaxWidth().clickable { openLink(context, entry.link) }
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RemoteThumb(entry.cover, Modifier.size(width = 48.dp, height = 64.dp).clip(RoundedCornerShape(8.dp)))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(entry.title, style = MaterialTheme.typography.bodyLarge)
                                if (entry.section.isNotBlank()) {
                                    Text(entry.section, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
    }
}
