package com.dafeiyu.toolsapp.feature.lab.ainews

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiNewsScreen(latest: Boolean) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<AiNewsKit.Item>>(emptyList()) }
    var tab by remember { mutableStateOf(AiNewsKit.ALL) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = ""
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(AiNewsKit.URL, AiNewsKit.HEADERS, AiNewsKit.UA)
        }
        loading = false
        result.onSuccess { body ->
            val parsed = AiNewsKit.parse(body)
            if (parsed == null) error = AiNewsKit.EMPTY else {
                items = parsed
                tab = AiNewsKit.ALL
            }
        }.onFailure { error = AiNewsKit.FAIL }
    }

    val tabs = remember(items) { AiNewsKit.tabs(items) }
    val shown = remember(items, tab) { AiNewsKit.filter(items, tab) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (latest) AiNewsKit.TITLE_LATEST else AiNewsKit.TITLE_HOT) },
            actions = { TextButton(onClick = { reload++ }) { Text(AiNewsKit.REFRESH) } },
        )
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            if (latest && tabs.size > 1) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                ) {
                    tabs.forEach { name ->
                        FilterChip(
                            selected = tab == name,
                            onClick = { tab = name },
                            label = { Text(name) },
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
            }
            when {
                loading -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                }
                error.isNotBlank() -> Column(Modifier.padding(16.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload++ }) { Text(AiNewsKit.RETRY) }
                }
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(shown) { item ->
                        Card(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                                .clickable { if (item.url.isNotBlank()) openLink(context, item.url) },
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                val meta = listOf(item.source, AiNewsKit.date(item.publishedAt), item.category)
                                    .filter { it.isNotBlank() }.joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (item.summary.isNotBlank()) {
                                    Text(
                                        item.summary,
                                        Modifier.padding(top = 4.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 3,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
