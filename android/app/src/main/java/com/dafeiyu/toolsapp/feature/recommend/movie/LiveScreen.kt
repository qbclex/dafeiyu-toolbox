package com.dafeiyu.toolsapp.feature.recommend.movie

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.settings.moviesources.BuiltinLiveCatalog
import com.dafeiyu.toolsapp.feature.settings.moviesources.BuiltinLiveSource
import com.dafeiyu.toolsapp.feature.settings.moviesources.LiveChannel
import com.dafeiyu.toolsapp.feature.settings.moviesources.TvBoxImporter
import com.dafeiyu.toolsapp.feature.settings.moviesources.UserLiveStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 某个直播源的频道列表（内置源加载结果）。 */
private data class LiveGroup(val source: BuiltinLiveSource, val channels: List<LiveChannel>)

/**
 * 直播工具：独立于影视的电视直播聚合。
 * 进入后自动并行下载内置 18 个直播源并解析成频道，按源分组直接展示，无需手动导入。
 * 用户自定义导入的频道（UserLiveStore）显示在「我的频道」分组。
 */
@Composable
fun LiveScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val liveStore = remember(context) { UserLiveStore(context) }

    var groups by remember { mutableStateOf<List<LiveGroup>>(emptyList()) }
    var myChannels by remember { mutableStateOf(liveStore.load()) }
    var loading by remember { mutableStateOf(true) }
    var failedCount by remember { mutableStateOf(0) }
    var importing by remember { mutableStateOf(false) }
    var importUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf<LiveChannel?>(null) }

    fun loadBuiltin() {
        loading = true
        failedCount = 0
        scope.launch {
            val results = withContext(Dispatchers.IO) {
                BuiltinLiveCatalog.all.map { src ->
                    async {
                        // 同一源内常有备用地址重复，按 URL 去重避免列表出现重复频道
                        val channels = runCatching { TvBoxImporter.importLiveList(src.url) }
                            .getOrDefault(emptyList())
                            .distinctBy { it.url }
                        src to channels
                    }
                }.awaitAll()
            }
            val ok = results.filter { it.second.isNotEmpty() }
            val failed = results.count { it.second.isEmpty() }
            groups = ok.map { (src, ch) -> LiveGroup(src, ch) }
            failedCount = failed
            loading = false
        }
    }

    LaunchedEffect(Unit) { loadBuiltin() }

    fun importCustom() {
        val u = importUrl.trim()
        if (u.isEmpty() || importing) return
        importing = true
        status = "正在导入直播源…"
        scope.launch {
            val channels = withContext(Dispatchers.IO) {
                if (u.startsWith("http://") || u.startsWith("https://")) {
                    // 可能是 TVBox 接口（含 lives）或直接的 m3u/txt 列表
                    val direct = runCatching { TvBoxImporter.importLiveList(u) }.getOrDefault(emptyList())
                    if (direct.isNotEmpty()) direct
                    else runCatching { TvBoxImporter.importLives(u) }.getOrDefault(emptyList())
                } else emptyList()
            }
            importing = false
            if (channels.isEmpty()) {
                status = "未解析到直播频道，请检查地址"
            } else {
                myChannels = liveStore.add(channels)
                status = "新增 ${channels.size} 个频道，共 ${myChannels.size} 个自定义频道"
            }
        }
    }

    BackHandler(enabled = playing != null) { playing = null }

    Box(Modifier.fillMaxSize().background(MovieColors.Bg)) {
        Column(Modifier.fillMaxSize()) {
            // 顶栏
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) { Text("返回", color = MovieColors.InkSoft, fontSize = 14.sp) }
                Spacer(Modifier.weight(1f))
                Text(
                    "电视直播",
                    color = MovieColors.Ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { loadBuiltin() }) {
                    Icon(Icons.Rounded.Refresh, "刷新", tint = MovieColors.InkSoft)
                }
            }

            // 导入自定义直播源
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = importUrl,
                    onValueChange = { importUrl = it },
                    placeholder = { Text("粘贴 TVBox 接口 / m3u / txt 直播源地址", fontSize = 12.sp, color = MovieColors.InkSoft) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    if (importing) {
                        CircularProgressIndicator(Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    TextButton(enabled = !importing, onClick = { importCustom() }) {
                        Text(if (importing) "导入中…" else "导入", fontSize = 13.sp, color = MovieColors.Mint)
                    }
                }
                if (status.isNotBlank()) {
                    Text(status, fontSize = 11.sp, color = MovieColors.InkSoft)
                }
            }

            LazyColumn(Modifier.fillMaxSize().padding(top = 4.dp)) {
                // 我的频道
                if (myChannels.isNotEmpty()) {
                    item(key = "my_live_header") {
                        LiveSectionTitle("我的频道", "${myChannels.size} 个")
                    }
                    itemsIndexed(myChannels, key = { i, c -> "my_${i}_${c.url}" }) { _, c ->
                        LiveRow(c, onPlay = { playing = c }, onRemove = { myChannels = liveStore.remove(c.url) })
                    }
                }
                // 内置源
                if (loading) {
                    item(key = "live_loading") {
                        Row(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = MovieColors.Mint)
                            Spacer(Modifier.width(10.dp))
                            Text("正在加载内置直播源…", color = MovieColors.InkSoft, fontSize = 13.sp)
                        }
                    }
                } else {
                    if (failedCount > 0) {
                        item(key = "live_failed_tip") {
                            Text(
                                "有 $failedCount 个源暂时无法连接，已自动跳过",
                                fontSize = 11.sp,
                                color = MovieColors.InkSoft,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    }
                    groups.forEach { g ->
                        item(key = "live_group_${g.source.id}") {
                            LiveSectionTitle(g.source.name, "${g.channels.size} 个频道")
                        }
                        itemsIndexed(g.channels, key = { i, c -> "live_${g.source.id}_${i}_${c.url}" }) { _, c ->
                            LiveRow(c, onPlay = { playing = c })
                        }
                    }
                    if (groups.isEmpty() && failedCount > 0) {
                        item(key = "live_empty") {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("内置直播源全部加载失败，可点右上角刷新重试", color = MovieColors.InkSoft, fontSize = 13.sp)
                            }
                        }
                    }
                }
                item(key = "live_footer") { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    playing?.let { channel ->
        LivePlayerDialog(channel = channel, onDismiss = { playing = null })
    }
}

@Composable
private fun LiveSectionTitle(title: String, subtitle: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.LiveTv, null, tint = MovieColors.Mint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, color = MovieColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text(subtitle, color = MovieColors.InkSoft, fontSize = 11.sp)
    }
}

@Composable
private fun LiveRow(channel: LiveChannel, onPlay: () -> Unit, onRemove: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .clickable { onPlay() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).background(MovieColors.Mint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, null, tint = MovieColors.Mint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            channel.name,
            color = MovieColors.Ink,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onRemove != null) {
            TextButton(onClick = onRemove) {
                Text("移除", fontSize = 12.sp, color = MovieColors.InkSoft)
            }
        }
    }
}
