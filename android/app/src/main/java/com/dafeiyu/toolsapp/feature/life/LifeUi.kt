package com.dafeiyu.toolsapp.feature.life

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 组 L 共用：信息流行与「搜索 + 分页签 + 列表」脚手架。 */
data class LifeRow(
    val title: String,
    val subtitle: String = "",
    val body: String = "",
    val link: String = "",
)

@Composable
fun LifeListScreen(
    title: String,
    hint: String,
    loader: suspend (query: String, tab: Int) -> Result<List<LifeRow>>,
    tabs: List<String> = emptyList(),
    autoLoad: Boolean = true,
    searchLabel: String = "搜索",
    emptyText: String = "暂无数据",
    failText: String = "服务器连接失败",
    footer: String = "",
) {
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<LifeRow>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var loadedQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    suspend fun load(q: String, t: Int) {
        loading = true
        error = ""
        val res = withContext(Dispatchers.IO) { loader(q, t) }
        loading = false
        res.onSuccess { rows = it }.onFailure { error = it.message ?: failText }
        loadedQuery = q
    }

    LaunchedEffect(tab, reload) {
        if (autoLoad || loadedQuery.isNotBlank()) load(loadedQuery, tab)
    }

    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text(hint) },
                )
                Button(onClick = { scope.launch { load(query.trim(), tab) } }) { Text(searchLabel) }
            }
            if (tabs.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { i, t ->
                        FilterChip(selected = i == tab, onClick = { tab = i }, label = { Text(t) })
                    }
                }
            }
            if (loading) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            }
            if (error.isNotBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reload++ }) { Text("重试") }
            }
            if (!loading && error.isBlank() && rows.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodySmall)
            }
            for (r in rows) {
                Card(
                    Modifier.fillMaxWidth().clickable {
                        if (r.link.isNotBlank()) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.link))) }
                        }
                    },
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(r.title, style = MaterialTheme.typography.titleSmall)
                        if (r.subtitle.isNotBlank()) {
                            Text(r.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                        if (r.body.isNotBlank()) {
                            Text(r.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (footer.isNotBlank()) {
                Text(footer, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
