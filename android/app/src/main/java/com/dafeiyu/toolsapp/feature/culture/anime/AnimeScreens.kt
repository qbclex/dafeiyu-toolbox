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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.files.rss.RssKit
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AnimeRankingScreen() {
    var yearIndex by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    var groups by remember { mutableStateOf<List<List<AnimeRankingKit.Row>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(yearIndex, reload) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(AnimeRankingKit.url(AnimeRankingKit.YEARS[yearIndex])) }
        result.onSuccess { groups = AnimeRankingKit.parse(String(it, Charsets.UTF_8)) }
            .onFailure { groups = emptyList(); error = AnimeRankingKit.FAIL }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(AnimeRankingKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AnimeRankingKit.TABS.size) { index ->
                FilterChip(selected = tab == index, onClick = { tab = index }, label = { Text(AnimeRankingKit.TABS[index]) })
            }
        }
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AnimeRankingKit.YEARS.size) { index ->
                FilterChip(
                    selected = yearIndex == index,
                    onClick = { yearIndex = index },
                    label = { Text(AnimeRankingKit.YEARS[index]) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxSize()) {
            val rows = groups.getOrNull(tab).orEmpty()
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(AnimeRankingKit.RETRY) }
                }
                rows.isEmpty() -> Text(AnimeRankingKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(rows) { row ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${row.no}", Modifier.width(44.dp), fontWeight = FontWeight.Bold)
                            Text(row.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text(row.count, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
    }
}

@Composable
fun AnimeUpdatesScreen() {
    var page by remember { mutableIntStateOf(1) }
    var rows by remember { mutableStateOf<List<AnimeUpdatesKit.Row>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(page) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(AnimeUpdatesKit.url(page)) }
        result.onSuccess {
            val parsed = AnimeUpdatesKit.parse(String(it, Charsets.UTF_8))
            rows = parsed.first
            total = parsed.second
        }.onFailure { rows = emptyList(); error = AnimeUpdatesKit.FAIL }
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AnimeUpdatesKit.TITLE) },
                actions = {
                    Text(
                        "第 $page 页",
                        Modifier.padding(end = 16.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        },
    ) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { page = page }) { Text("重试") }
                }
                rows.isEmpty() -> Text(AnimeUpdatesKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(rows, key = { it.aid }) { row ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RemoteThumb(row.pic, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(row.title, style = MaterialTheme.typography.bodyLarge)
                                val sub = listOf(row.newTitle).filter { it.isNotBlank() }.joinToString("")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { if (page > 1) page -= 1 }) { Text("上一页") }
                            if (total > 0) Text("$total 部", style = MaterialTheme.typography.labelMedium)
                            TextButton(onClick = { page += 1 }) { Text("下一页") }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun SeasonalAnimeScreen() {
    // 首屏直接展示内置示例新番表，网络结果稍后替换，避免进来先等几秒
    var days by remember { mutableStateOf<List<SeasonalAnimeKit.Day>>(SeasonalAnimeKit.offline()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        error = null
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                    MediaNet.getBytes(SeasonalAnimeKit.URL, readTimeoutMs = 3_000).getOrNull()
                        ?.let { bytes -> SeasonalAnimeKit.parse(String(bytes, Charsets.UTF_8)) }.orEmpty()
            }.getOrNull() ?: emptyList()
        }
        if (parsed.isNotEmpty()) days = parsed
    }

    Scaffold(topBar = { TopAppBar(title = { Text(SeasonalAnimeKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(SeasonalAnimeKit.RETRY) }
                }
                days.isEmpty() -> Text(SeasonalAnimeKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    days.forEach { day ->
                        item(key = "h-${day.label}") {
                            Text(
                                day.label,
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        items(day.items, key = { "${day.label}-${it.name}" }) { item ->
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                RemoteThumb(item.cover, Modifier.size(width = 46.dp, height = 62.dp).clip(RoundedCornerShape(6.dp)))
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                                    val sub = listOf(item.airDate, if (item.score.isNotBlank()) "评分 ${item.score}" else "")
                                        .filter { it.isNotBlank() }.joinToString(" · ")
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        item { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
    }
}

@Composable
fun BilibiliAnimeRankScreen() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<BilibiliAnimeRankKit.Row>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(tab, reload) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(BilibiliAnimeRankKit.listUrl(tab)) }
        result.onSuccess { rows = BilibiliAnimeRankKit.parse(String(it, Charsets.UTF_8)) }
            .onFailure { rows = emptyList(); error = BilibiliAnimeRankKit.FAIL }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(BilibiliAnimeRankKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(BilibiliAnimeRankKit.TABS.size) { index ->
                FilterChip(selected = tab == index, onClick = { tab = index }, label = { Text(BilibiliAnimeRankKit.TABS[index]) })
            }
        }
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(BilibiliAnimeRankKit.RETRY) }
                }
                rows.isEmpty() -> Text(BilibiliAnimeRankKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(rows) { row ->
                        Row(
                            Modifier.fillMaxWidth().clickable { openLink(context, row.url) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${row.rank}", Modifier.width(40.dp), fontWeight = FontWeight.Bold)
                            RemoteThumb(row.cover, Modifier.size(width = 52.dp, height = 70.dp).clip(RoundedCornerShape(8.dp)))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(row.title, style = MaterialTheme.typography.bodyLarge)
                                val sub = listOf(row.subtitle, row.newEp, row.score)
                                    .filter { it.isNotBlank() }.joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
