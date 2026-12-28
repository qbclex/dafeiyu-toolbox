package com.dafeiyu.toolsapp.feature.culture.daily

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DailyBriefScreen() {
    var brief by remember { mutableStateOf<DailyBriefKit.Brief?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                    MediaNet.getBytes(DailyBriefKit.URL, readTimeoutMs = 3_000).getOrNull()
                        ?.let { bytes -> DailyBriefKit.parse(String(bytes, Charsets.UTF_8)) }
            }.getOrNull()
        }
        brief = parsed?.takeIf { it.items.isNotEmpty() } ?: DailyBriefKit.offline()
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(DailyBriefKit.TITLE) }) }) { inner ->
    Column(
        Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val current = brief
        when {
            loading -> Text("加载中…")
            error != null -> {
                Text(error!!, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reload += 1 }) { Text(DailyBriefKit.RETRY) }
            }
            current == null || current.items.isEmpty() -> Text(DailyBriefKit.EMPTY)
            else -> {
                if (current.date.isNotBlank()) {
                    Text(current.date, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                current.items.forEachIndexed { index, item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text("${index + 1}. $item", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (current.weiyu.isNotBlank()) {
                    Text(DailyBriefKit.WEIYU, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(current.weiyu, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    }
}

@Composable
fun DailyNewsScreen() {
    var items by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                    MediaNet.getBytes(DailyNewsKit.URL, readTimeoutMs = 3_000).getOrNull()
                        ?.let { bytes -> DailyNewsKit.parse(String(bytes, Charsets.UTF_8)) }.orEmpty()
            }.getOrNull() ?: emptyList()
        }
        items = parsed.ifEmpty { DailyNewsKit.offline() }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(DailyNewsKit.TITLE) }) }) { inner ->
    Column(
        Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(DailyNewsKit.SUBTITLE, color = MaterialTheme.colorScheme.onSurfaceVariant)
        when {
            loading -> Text("加载中…")
            error != null -> {
                Text(error!!, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reload += 1 }) { Text("重试") }
            }
            items.isEmpty() -> Text(DailyNewsKit.EMPTY)
            else -> items.forEachIndexed { index, item ->
                Card(Modifier.fillMaxWidth()) {
                    Text("${index + 1}. $item", Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    }
}
