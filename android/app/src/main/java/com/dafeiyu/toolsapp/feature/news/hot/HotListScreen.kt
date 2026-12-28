package com.dafeiyu.toolsapp.feature.news.hot

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HotListScreen() {
    val context = LocalContext.current
    // 默认落在实测可用的百度热搜，避免首屏落在已失效的微博源上
    var platformIndex by remember { mutableIntStateOf(4) }
    var entries by remember { mutableStateOf<List<HotListKit.Entry>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    val platform = HotListKit.platforms[platformIndex]

    LaunchedEffect(platformIndex, reload) {
        loading = true
        error = null
        entries = emptyList()
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(
                platform.api,
                platform.headers,
                if (platform.name == "哔哩哔哩") NewsNet.UA_DESKTOP else NewsNet.UA_MOBILE,
                readTimeoutMs = 6_000,
            )
        }
        result.onSuccess { entries = HotListKit.parse(it).ifEmpty { HotListKit.offline() } }
            .onFailure { entries = HotListKit.offline() }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(HotListKit.TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth()) {
            LazyRow(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(HotListKit.platforms) { item ->
                    FilterChip(
                        selected = item == platform,
                        onClick = { platformIndex = HotListKit.platforms.indexOf(item) },
                        label = { Text(item.name) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    platform.name + HotListKit.HEADLINE,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(top = 12.dp),
                )
                TextButton(onClick = { reload++ }) { Text("刷新") }
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(platform.site))) }
                }) { Text(HotListKit.OPEN) }
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    loading -> CircularProgressIndicator(Modifier.padding(16.dp))
                    error != null -> {
                        Text(error!!, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { reload++ }) { Text("重试") }
                    }
                    entries.isEmpty() -> Text(HotListKit.emptyText(platform.name), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> entries.forEachIndexed { index, entry ->
                        Column {
                            Row {
                                Text(
                                    "${index + 1}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                Text(entry.title, style = MaterialTheme.typography.bodyLarge)
                            }
                            entry.heat?.let {
                                Text(
                                    "热度 $it",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 24.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
