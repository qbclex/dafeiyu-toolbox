package com.dafeiyu.toolsapp.feature.life.socpk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocpkScreen(route: String) {
    val page = SocpkKit.pageOf(route) ?: SocpkKit.PAGES.first()
    var rows by remember(page.slug) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var loading by remember(page.slug) { mutableStateOf(true) }
    var error by remember(page.slug) { mutableStateOf("") }
    var query by remember(page.slug) { mutableStateOf("") }
    var reload by remember(page.slug) { mutableIntStateOf(0) }

    LaunchedEffect(page.slug, reload) {
        loading = true
        error = ""
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                    val pageText = NewsNet.get(SocpkKit.pageUrl(page.slug), readTimeoutMs = 4_000).getOrNull().orEmpty()
                    val dataText = NewsNet.get(SocpkKit.dataUrl(page.slug), readTimeoutMs = 4_000).getOrNull().orEmpty()
                    SocpkKit.parseRows(dataText).ifEmpty { SocpkKit.parseRows(pageText) }
            }.getOrNull() ?: emptyList()
        }
        // 接口失效或结构变更时立即降级到内置示例榜单，不展示连接失败空态
        rows = parsed.ifEmpty { SocpkKit.offline(page.slug) }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(page.title) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(SocpkKit.SEARCH_HINT) },
            )
            if (loading) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            }
            TextButton(onClick = { reload++ }) { Text("刷新榜单") }
            if (error.isNotBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error)
            }
            val visible = SocpkKit.filterRows(rows, query)
            if (!loading && error.isBlank() && visible.isEmpty()) {
                Text(SocpkKit.EMPTY, style = MaterialTheme.typography.bodySmall)
            }
            visible.forEachIndexed { index, row ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("#${index + 1}", style = MaterialTheme.typography.titleSmall)
                        Column(Modifier.weight(1f)) {
                            Text(row.first, style = MaterialTheme.typography.titleSmall)
                            if (row.second.isNotBlank()) {
                                Text(row.second, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            Text(SocpkKit.footer(page), style = MaterialTheme.typography.labelSmall)
        }
    }
}
