package com.dafeiyu.toolsapp.feature.find.tibo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.find.findHttpGet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Tibo 重置追踪 —— `kj9`/`s3c`；社区站点 codex-resets.com，非官方。 */
@Composable
fun TiboScreen() {
    var snapshot by remember { mutableStateOf<TiboSnapshot?>(null) }
    var requests by remember { mutableStateOf<TiboRequests?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    val now = remember(reload) { System.currentTimeMillis() }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val resetsText = withContext(Dispatchers.IO) { findHttpGet(TiboKit.RESETS_URL) }
            snapshot = TiboKit.parseResets(resetsText, now)
            requests = runCatching {
                val reqText = withContext(Dispatchers.IO) { findHttpGet(TiboKit.REQUESTS_URL) }
                TiboKit.parseRequests(reqText)
            }.getOrNull()
            if (snapshot == null) error = TiboKit.LOAD_FAIL
        } catch (e: Exception) {
            error = e.message ?: TiboKit.LOAD_FAIL
        } finally {
            loading = false
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(TiboKit.TITLE) },
            actions = { TextButton(onClick = { reload++ }) { Text(TiboKit.REFRESH) } },
        )
    }) { inner ->
        when {
            loading -> Column(
                Modifier.fillMaxSize().padding(inner),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }
            error != null -> Column(Modifier.fillMaxSize().padding(inner).padding(16.dp)) {
                Text("加载失败：$error", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reload++ }) { Text("重试") }
            }
            else -> {
                val data = snapshot
                LazyColumn(Modifier.fillMaxSize().padding(inner)) {
                    item {
                        Card(Modifier.fillMaxWidth().padding(12.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(TiboKit.CHALLENGE_TITLE, style = MaterialTheme.typography.titleMedium)
                                val req = requests
                                if (req != null && req.since > 0) {
                                    val day = TiboKit.challengeDay(req.since, now)
                                    Text(TiboKit.challengeText(day, day), fontWeight = FontWeight.SemiBold)
                                    Text("周期 ${req.cycleId} · 已记录重置 ${req.count} 次", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text(TiboKit.CHALLENGE_UNAVAILABLE)
                                    Text(TiboKit.CHALLENGE_RETRY, style = MaterialTheme.typography.bodySmall)
                                }
                                if (data != null && data.nextResetText.isNotBlank()) {
                                    Text("下次重置：${data.nextResetText}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    data?.let { snapshot ->
                        if (snapshot.events.isEmpty()) {
                            item { Text(TiboKit.EMPTY, Modifier.padding(16.dp)) }
                        }
                        items(snapshot.events, key = { it.id.ifBlank { it.announcedAt.toString() } }) { event ->
                            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        AssistChip(onClick = {}, label = { Text(event.typeLabel) })
                                        Text(
                                            TiboKit.relativeTime(event.announcedAt, now),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Text(event.text)
                                    Text(
                                        TiboKit.dateText(event.announcedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(TiboKit.PENDING_NOTE, style = MaterialTheme.typography.bodySmall)
                            Text(TiboKit.OFFICIAL_NOTE, style = MaterialTheme.typography.bodySmall)
                            Text(TiboKit.FOOTER, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
