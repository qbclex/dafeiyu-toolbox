package com.dafeiyu.toolsapp.feature.news

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 组 I 共用信息流界面：可选页签 + 列表 + 详情 + 空/失败态。
 * 各屏只提供文案与加载器，保持各自的数据源差异。
 */
@Composable
fun TextFeedScreen(
    title: String,
    emptyText: String,
    failText: String,
    loader: suspend (Int) -> Result<List<FeedRow>>,
    tabs: List<String> = emptyList(),
    subtitle: String? = null,
    footer: String? = null,
    retryText: String = "重试",
    detailLoader: (suspend (FeedRow) -> Result<String>)? = null,
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<FeedRow>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<FeedRow?>(null) }
    BackHandler(enabled = detail != null) { detail = null }
    var detailBody by remember { mutableStateOf("") }
    var detailLoading by remember { mutableStateOf(false) }

    LaunchedEffect(detail) {
        val current = detail ?: return@LaunchedEffect
        detailBody = ""
        if (detailLoader != null) {
            detailLoading = true
            detailLoader(current).onSuccess { detailBody = it }
            detailLoading = false
        }
    }

    LaunchedEffect(tabIndex, reload) {
        loading = true
        error = null
        detail = null
        loader(tabIndex)
            .onSuccess { rows = it }
            .onFailure {
                rows = emptyList()
                error = failText
            }
        loading = false
    }

    Scaffold(topBar = {
        TopAppBar(title = {
            Text(if (detail != null) detail!!.title else title)
        }, actions = {
            if (detail != null) TextButton(onClick = { detail = null }) { Text("返回") }
        })
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth()) {
            if (tabs.isNotEmpty() && detail == null) {
                TabRow(selectedTabIndex = tabIndex) {
                    tabs.forEachIndexed { index, label ->
                        Tab(selected = tabIndex == index, onClick = { tabIndex = index }, text = { Text(label) })
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val current = detail
                if (current != null) {
                    current.summary.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        detailBody.ifBlank {
                            if (detailLoading) "加载中..." else current.body.ifBlank { current.summary.ifBlank { current.title } }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (current.source.isNotBlank()) {
                        Text(
                            current.source,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (current.time.isNotBlank()) {
                        Text(
                            current.time,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    footer?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    return@Column
                }
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                when {
                    loading -> Text("加载中...")
                    error != null -> {
                        Text(error!!, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { reload++ }) { Text(retryText) }
                    }
                    rows.isEmpty() -> {
                        Text(emptyText, fontWeight = FontWeight.Medium)
                        footer?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                    else -> rows.forEach { row ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(row.title, style = MaterialTheme.typography.titleMedium)
                                if (row.summary.isNotBlank()) {
                                    Text(
                                        row.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (row.source.isNotBlank() || row.time.isNotBlank()) {
                                    Text(
                                        listOf(row.source, row.time).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                TextButton(onClick = { detail = row }) { Text("阅读") }
                            }
                        }
                    }
                }
            }
        }
    }
}
