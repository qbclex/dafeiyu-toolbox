package com.dafeiyu.toolsapp.feature.culture.novel

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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

/** 书源管理：整包导入订阅地址或一键导入链接，兼容小说/听书/短剧书源。 */
@Composable
fun SourceManagerSheet(
    initialImportUrl: String? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(SourceRepository.subscribeUrl(context)) }
    var sources by remember { mutableStateOf(emptyList<com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSource>()) }
    var filter by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("正在载入书源…") }
    var loaded by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val loadedList = withContext(Dispatchers.IO) { SourceRepository.load(context) }
        sources = loadedList
        loaded = true
        status = "已内嵌 ${loadedList.size} 个书源（小说/听书/短剧），可直接离线使用"
    }

    val shown = remember(sources, filter, revision) {
        if (filter.isBlank()) sources else sources.filter {
            it.name.contains(filter, true) || it.group.contains(filter, true) ||
                it.typeLabel.contains(filter, true)
        }
    }
    val enabledCount = remember(sources, revision) {
        sources.count { SourceRepository.isEnabled(context, it) }
    }
    val typeSummary = remember(sources, revision) {
        val audio = sources.count { it.mediaKind == 1 }
        val video = sources.count { it.mediaKind == 4 }
        val text = sources.count { it.mediaKind == 0 && it.type != 2 && it.type != 3 }
        "小说 $text · 听书 $audio · 短剧 $video"
    }

    fun resolveDeepLink(raw: String): String {
        val clean = raw.trim()
        if (clean.startsWith("legado://", true) || clean.startsWith("yuedu://", true) ||
            clean.startsWith("dafeiyu://", true)
        ) {
            val req = runCatching {
                NovelImportBridge.parse(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(clean)))
            }.getOrNull()
            if (req?.supported == true && !req.src.isNullOrBlank()) return req.src!!.trim()
        }
        return clean
    }

    fun runImportUrl(target: String, updateSubscribeUrl: Boolean = true) {
        if (!importing) {
            val clean = resolveDeepLink(target)
            url = clean
            if (updateSubscribeUrl && (clean.startsWith("http://") || clean.startsWith("https://"))) {
                SourceRepository.setSubscribeUrl(context, clean)
            }
            importing = true
            status = "正在导入书源…"
            scope.launch {
                val result = withContext(Dispatchers.IO) { SourceRepository.importFromText(context, clean) }
                sources = SourceRepository.load(context)
                revision++
                status = if (result.error == null) {
                    "新增 ${result.added} 个，更新 ${result.updated} 个，共 ${result.count} 个书源"
                } else {
                    "导入失败：${result.error}"
                }
                importing = false
            }
        }
    }

    fun runPreset(preset: SourceRepository.Preset) {
        if (importing) return
        if (preset.assetFilter.isNotBlank()) {
            importing = true
            status = "正在导入「${preset.name}」…"
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    SourceRepository.importCurated(context, preset.assetFilter)
                }
                sources = SourceRepository.load(context)
                revision++
                status = if (result.error == null) {
                    "「${preset.name}」新增 ${result.added} 个，更新 ${result.updated} 个，共 ${result.count} 个书源"
                } else {
                    "导入失败：${result.error}"
                }
                importing = false
            }
        } else {
            runImportUrl(preset.url)
        }
    }

    LaunchedEffect(initialImportUrl) {
        val pending = initialImportUrl?.trim().orEmpty()
        if (pending.isNotEmpty()) runImportUrl(pending, updateSubscribeUrl = false)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("书源管理", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    if (loaded) "共 ${sources.size} 个 · 已启用 $enabledCount 个 · $typeSummary" else "正在载入书源…",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("书源订阅地址 / legado:// 一键导入链接", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
                Text(
                    "精选订阅 · 来自 pub.vlinkx.cn 各书源站点（aoaostar / Yiove / 站点适配）；支持 legado:// 与 yuedu:// 一键导入",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SourceRepository.PRESETS.forEach { preset ->
                        FilterChip(
                            selected = preset.assetFilter.isBlank() && url.trim() == preset.url,
                            enabled = !importing,
                            onClick = { runPreset(preset) },
                            label = { Text("${preset.name} · ${preset.kind}", fontSize = 12.sp) },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(enabled = !importing, onClick = { runImportUrl(url) }) {
                        Text(if (importing) "更新中…" else "导入 / 更新")
                    }
                    TextButton(enabled = !importing, onClick = {
                        importing = true
                        status = "正在恢复内置书源…"
                        scope.launch {
                            val count = withContext(Dispatchers.IO) {
                                val restored = SourceRepository.resetToEmbedded(context)
                                SourceRepository.setSubscribeUrl(context, SourceRepository.DEFAULT_URL)
                                restored
                            }
                            url = SourceRepository.DEFAULT_URL
                            sources = SourceRepository.load(context)
                            revision++
                            status = "已恢复内置全量书源 $count 个"
                            importing = false
                        }
                    }) { Text("恢复内置") }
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(source.name, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                                    val label = source.typeLabel
                                    if (label != "小说") {
                                        Text(
                                            " $label ",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(start = 6.dp)
                                                .border(
                                                    0.6.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                                    androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                                )
                                                .padding(horizontal = 3.dp, vertical = 1.dp),
                                        )
                                    }
                                }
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
