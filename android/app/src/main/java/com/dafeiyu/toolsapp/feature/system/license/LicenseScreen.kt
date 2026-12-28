package com.dafeiyu.toolsapp.feature.system.license

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 第三方许可证屏 —— 屏入口 `s49.B`。
 * 列表来自包内 open_source/catalog.json；条目可查看已收集的许可正文（notices）。
 */
@Composable
fun LicenseScreen() {
    val context = LocalContext.current
    val entries by produceState<List<LicenseEntry>?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("open_source/catalog.json")
                    .bufferedReader()
                    .use { it.readText() }
                    .let(LicenseCatalog::parse)
            }.getOrDefault(emptyList())
        }
    }
    var category by remember { mutableStateOf(LicenseCategory.DIRECT) }
    var selected by remember { mutableStateOf<LicenseEntry?>(null) }
    BackHandler(enabled = selected != null) { selected = null }

    Scaffold(topBar = { TopAppBar(title = { Text("第三方许可证") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LicenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = cat == category,
                        onClick = { category = cat },
                        label = { Text(cat.title) },
                    )
                }
            }

            val list = entries
            if (list == null) {
                Text("正在读取许可目录…", modifier = Modifier.padding(16.dp))
            } else {
                val filtered = list.filter { it.category == category }
                Text(
                    "共 ${filtered.size} 项 · 快照 2026-11-15",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                LazyColumn(Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id }) { e ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { selected = e }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(
                                    e.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                if (e.pending) {
                                    Text(
                                        "待核验",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            Text(
                                "${e.version} · ${e.license}" + if (e.group.isNotEmpty()) " · ${e.group}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    selected?.let { e ->
        LicenseDetailDialog(e, onClose = { selected = null })
    }
}

@Composable
private fun LicenseDetailDialog(entry: LicenseEntry, onClose: () -> Unit) {
    val context = LocalContext.current
    val notice by produceState<String?>(null, entry) {
        value = withContext(Dispatchers.IO) {
            val path = entry.noticePaths.firstOrNull()
            if (path == null) null else runCatching {
                context.assets.open(path).bufferedReader().use { it.readText() }
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(entry.name) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text("坐标: ${entry.id}", style = MaterialTheme.typography.bodySmall)
                Text("许可: ${entry.license}", style = MaterialTheme.typography.bodySmall)
                if (entry.projectUrl.isNotEmpty()) {
                    Text("项目: ${entry.projectUrl}", style = MaterialTheme.typography.bodySmall)
                }
                if (entry.evidenceUrls.isNotEmpty()) {
                    Text(
                        "核验依据: ${entry.evidenceUrls.size} 条",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (entry.notes.isNotEmpty()) {
                    Text(entry.notes, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    when {
                        notice == null && entry.noticePaths.isEmpty() -> "未收集到该条目的许可正文。"
                        notice == null -> "正在读取许可正文…"
                        notice!!.isBlank() -> "许可正文字典为空。"
                        else -> "—— 许可正文（节选）——\n" + notice!!.take(3_000)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("关闭") } },
    )
}
