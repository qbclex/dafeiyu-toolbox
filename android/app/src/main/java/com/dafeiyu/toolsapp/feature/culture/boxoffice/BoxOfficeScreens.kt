package com.dafeiyu.toolsapp.feature.culture.boxoffice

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BoxOfficeScreen() {
    var payload by remember { mutableStateOf<BoxOfficeKit.Payload?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) {
            MediaNet.getBytes(
                BoxOfficeKit.URL,
                mapOf("User-Agent" to "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36"),
            )
        }
        result.onSuccess { payload = runCatching { BoxOfficeKit.parse(String(it, Charsets.UTF_8)) }.getOrNull() }
            .onFailure { payload = null; error = BoxOfficeKit.FAIL }
        if (payload == null && error == null) error = BoxOfficeKit.FAIL
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(BoxOfficeKit.TITLE) },
                actions = { TextButton(onClick = { reload += 1 }) { Text("刷新") } },
            )
        },
    ) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        val nation = payload?.nation
        if (nation != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text("${BoxOfficeKit.NATIONAL} ${nation.box}", style = MaterialTheme.typography.titleMedium)
                Text(
                    listOf(nation.splitBox, nation.showCount, nation.viewCount, nation.updateTime)
                        .filter { it.isNotBlank() && it != "--" }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(BoxOfficeKit.RETRY) }
                }
                payload == null || payload!!.movies.isEmpty() -> Text(BoxOfficeKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(payload!!.movies) { movie ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${movie.rank}",
                                Modifier.padding(end = 12.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(movie.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    listOf(movie.release, movie.boxRate, movie.sumBox).filter { it.isNotBlank() && it != "--" }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            Text(movie.box, style = MaterialTheme.typography.bodyMedium)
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
fun ChinaBoxOfficeScreen() {
    val context = LocalContext.current
    var yearIndex by remember { mutableStateOf(0) }
    var rows by remember { mutableStateOf<List<ChinaBoxOfficeKit.Row>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(yearIndex, reload) {
        loading = true
        error = null
        val year = if (yearIndex == 0) null else ChinaBoxOfficeKit.YEARS[yearIndex - 1]
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                    MediaNet.getBytes(ChinaBoxOfficeKit.url(year), readTimeoutMs = 3_000).getOrNull()
                        ?.let { bytes -> runCatching { ChinaBoxOfficeKit.parse(String(bytes, Charsets.UTF_8)) }.getOrNull() ?: emptyList() }
                        .orEmpty()
            }.getOrNull() ?: emptyList()
        }
        // 站点不可用时立即降级到内置示例榜单，不展示「暂无数据」空态
        rows = parsed.ifEmpty { ChinaBoxOfficeKit.offline(yearIndex) }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ChinaBoxOfficeKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ChinaBoxOfficeKit.YEARS.size + 1) { index ->
                val label = if (index == 0) ChinaBoxOfficeKit.ALL else "${ChinaBoxOfficeKit.YEARS[index - 1]}"
                FilterChip(selected = yearIndex == index, onClick = { yearIndex = index }, label = { Text(label) })
            }
        }
        TextButton(onClick = { reload += 1 }, modifier = Modifier.padding(horizontal = 12.dp)) { Text("刷新榜单") }
        if (rows.isNotEmpty()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    if (yearIndex == 0) ChinaBoxOfficeKit.YEAR_TOTAL else "${ChinaBoxOfficeKit.YEARS[yearIndex - 1]} ${ChinaBoxOfficeKit.YEAR_SUM}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(ChinaBoxOfficeKit.rankText(rows.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(ChinaBoxOfficeKit.RETRY) }
                }
                rows.isEmpty() -> Text(ChinaBoxOfficeKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(rows) { row ->
                        Row(
                            Modifier.fillMaxWidth().clickable { openLink(context, row.link) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${row.rank}", Modifier.padding(end = 12.dp), fontWeight = FontWeight.Bold)
                            Text(row.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text(row.amount, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    item {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            ChinaBoxOfficeKit.TIPS,
                            Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
    }
}
