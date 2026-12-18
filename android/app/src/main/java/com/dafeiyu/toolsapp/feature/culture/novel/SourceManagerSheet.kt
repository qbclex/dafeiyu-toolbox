package com.dafeiyu.toolsapp.feature.culture.novel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.SourceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 书源管理：整包导入订阅地址里的全部书源，不做人工筛选；逐条开关由用户决定。 */
@Composable
fun SourceManagerSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(SourceRepository.subscribeUrl(context)) }
    var sources by remember { mutableStateOf(emptyList<com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSource>()) }
    var filter by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("正在载入书源…") }
    var importing by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { SourceRepository.load(context) }
        sources = loaded
        status = "已内嵌 ${loaded.size} 个书源，可直接离线使用"
    }

    val shown = remember(sources, filter, revision) {
        if (filter.isBlank()) sources else sources.filter {
            it.name.contains(filter, true) || it.group.contains(filter, true)
        }
    }
    val enabledCount = remember(sources, revision) {
        sources.count { SourceRepository.isEnabled(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("书源管理", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "共 ${sources.size} 个 · 已启用 $enabledCount 个",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("书源订阅地址", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = {
                        SourceRepository.setSubscribeUrl(context, url)
                        importing = true
                        status = "正在导入书源…"
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { SourceRepository.refresh(context, url) }
                            sources = SourceRepository.load(context)
                            revision++
                            status = if (result.error == null) "已导入 ${result.count} 个书源"
                            else "导入失败：${result.error}"
                            importing = false
                        }
                    }) { Text(if (importing) "更新中…" else "联网更新") }
                    TextButton(onClick = {
                        url = SourceRepository.DEFAULT_URL
                        SourceRepository.setSubscribeUrl(context, url)
                    }) { Text("恢复默认") }
                }
                if (importing) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 4.dp))
                Text(status, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text("筛选书源名称", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp).padding(top = 6.dp)) {
                    items(shown, key = { it.key }) { source ->
                        var checked by remember(source.key, revision) {
                            mutableStateOf(SourceRepository.isEnabled(context, source))
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(source.name, fontSize = 13.sp, maxLines = 1)
                                if (source.group.isNotBlank()) {
                                    Text(
                                        source.group,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Switch(
                                checked = checked,
                                onCheckedChange = {
                                    SourceRepository.setEnabled(context, source, it)
                                    checked = it
                                    revision++
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
    )
}
