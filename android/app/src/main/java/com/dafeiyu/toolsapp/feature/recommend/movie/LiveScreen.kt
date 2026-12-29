package com.dafeiyu.toolsapp.feature.recommend.movie

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.settings.moviesources.BuiltinLiveCatalog
import com.dafeiyu.toolsapp.feature.settings.moviesources.LiveChannel
import com.dafeiyu.toolsapp.feature.settings.moviesources.TvBoxImporter
import com.dafeiyu.toolsapp.feature.settings.moviesources.UserLiveStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * 合并后的直播频道：同名频道合并多条线路，播放失败时自动尝试下一条。
 */
private data class LiveChannelGroup(
    val name: String,
    val logo: String,
    val urls: List<String>,
)

/** 频道名归一化：忽略大小写、空格、连字符，便于把各源的 CCTV1 / cctv-1 合并成一个频道。 */
private fun channelKey(name: String): String =
    name.trim().uppercase(Locale.ROOT).replace(Regex("[\\s\\-_·]+"), "")

private fun mergeChannel(
    map: LinkedHashMap<String, LiveChannelGroup>,
    c: LiveChannel,
) {
    val name = c.name.trim()
    val url = com.dafeiyu.toolsapp.feature.settings.moviesources.cleanLiveUrl(c.url)
    if (name.isBlank() || !url.startsWith("http")) return
    val key = channelKey(name)
    if (key.isBlank()) return
    val cur = map[key]
    if (cur == null) {
        map[key] = LiveChannelGroup(
            name = name,
            logo = c.logo.trim(),
            urls = listOf(url),
        )
    } else {
        val urls = if (url in cur.urls || cur.urls.size >= 12) cur.urls else cur.urls + url
        val bestName = if (name.length < cur.name.length) name else cur.name
        val logo = cur.logo.ifBlank { c.logo.trim() }
        map[key] = LiveChannelGroup(bestName, logo, urls)
    }
}

/** 直播频道列表本地缓存，下次进入先秒开旧列表再后台刷新。 */
private object LiveChannelCache {
    private const val FILE = "live_channels_cache.json"

    fun load(context: android.content.Context): List<LiveChannelGroup> = runCatching {
        val f = File(context.filesDir, FILE)
        if (!f.exists()) return emptyList()
        val root = JSONObject(f.readText())
        val arr = root.optJSONArray("channels") ?: return emptyList()
        val out = ArrayList<LiveChannelGroup>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name")
            if (name.isBlank()) continue
            val urls = o.optJSONArray("urls")
            val list = ArrayList<String>()
            if (urls != null) for (j in 0 until urls.length()) {
                val u = com.dafeiyu.toolsapp.feature.settings.moviesources.cleanLiveUrl(urls.optString(j))
                if (u.startsWith("http") && u !in list) list.add(u)
            }
            if (list.isNotEmpty()) {
                out.add(LiveChannelGroup(name, o.optString("logo"), list))
            }
        }
        out
    }.getOrDefault(emptyList())

    fun save(context: android.content.Context, list: List<LiveChannelGroup>) {
        runCatching {
            val arr = JSONArray()
            list.take(1500).forEach { g ->
                arr.put(
                    JSONObject()
                        .put("name", g.name)
                        .put("logo", g.logo)
                        .put("urls", JSONArray(g.urls)),
                )
            }
            val root = JSONObject()
                .put("savedAt", System.currentTimeMillis())
                .put("channels", arr)
            val f = File(context.filesDir, FILE)
            val tmp = File(context.filesDir, "$FILE.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(f)) {
                f.writeText(root.toString())
                tmp.delete()
            }
        }
    }
}

/**
 * 直播工具：独立于影视的电视直播聚合。
 * 进入后先用本地缓存秒开频道列表，同时后台并行刷新内置直播源并渐进合并；
 * 同名频道合并多线路，播放失败自动换线。用户自定义导入的频道显示在「我的频道」。
 */
@Composable
fun LiveScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val liveStore = remember(context) { UserLiveStore(context) }

    var channels by remember { mutableStateOf<List<LiveChannelGroup>>(emptyList()) }
    var myChannels by remember { mutableStateOf(liveStore.load()) }
    var loading by remember { mutableStateOf(true) }
    var doneSources by remember { mutableIntStateOf(0) }
    var failedSources by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var myExpanded by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var importUrl by remember { mutableStateOf("") }
    var importStatus by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf<LiveChannelGroup?>(null) }
    var loadJob by remember { mutableStateOf<Job?>(null) }

    fun loadBuiltin() {
        loadJob?.cancel()
        loading = true
        doneSources = 0
        failedSources = 0
        val cached = LiveChannelCache.load(context)
        val working = LinkedHashMap<String, LiveChannelGroup>()
        cached.forEach { g ->
            val key = channelKey(g.name)
            if (key.isNotBlank()) working[key] = g
        }
        if (working.isNotEmpty()) {
            channels = working.values.toList()
        }
        val sources = BuiltinLiveCatalog.all
        loadJob = scope.launch {
            // 并行拉取所有内置源；每个源完成后立即合并进列表，不必等最慢的源
            coroutineScope {
                sources.forEach { src ->
                    launch {
                        val list = withContext(Dispatchers.IO) {
                            runCatching { TvBoxImporter.importLiveList(src.url) }.getOrDefault(emptyList())
                        }
                        if (list.isEmpty()) {
                            failedSources++
                        } else {
                            list.forEach { mergeChannel(working, it) }
                            channels = working.values.toList()
                        }
                        doneSources++
                        if (doneSources >= sources.size) {
                            loading = false
                            val snapshot = channels
                            launch(Dispatchers.IO) {
                                if (snapshot.isNotEmpty()) LiveChannelCache.save(context, snapshot)
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) { loadBuiltin() }

    fun importCustom() {
        val u = importUrl.trim()
        if (u.isEmpty() || importing) return
        importing = true
        importStatus = "正在解析直播源…"
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                if (u.startsWith("http://") || u.startsWith("https://")) {
                    val direct = runCatching { TvBoxImporter.importLiveList(u) }.getOrDefault(emptyList())
                    if (direct.isNotEmpty()) direct
                    else runCatching { TvBoxImporter.importLives(u) }.getOrDefault(emptyList())
                } else emptyList()
            }
            importing = false
            if (list.isEmpty()) {
                importStatus = "未解析到直播频道，请检查地址"
            } else {
                myChannels = liveStore.add(list)
                importStatus = "新增 ${list.size} 个频道，共 ${myChannels.size} 个自定义频道"
                importUrl = ""
                showImport = false
                myExpanded = true
            }
        }
    }

    BackHandler(enabled = playing != null) { playing = null }

    Box(Modifier.fillMaxSize().background(MovieColors.Bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // 顶栏
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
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
                IconButton(onClick = { showImport = true }) {
                    Icon(Icons.Rounded.Add, "导入直播源", tint = MovieColors.InkSoft)
                }
                IconButton(onClick = { loadBuiltin() }) {
                    Icon(Icons.Rounded.Refresh, "刷新", tint = MovieColors.InkSoft)
                }
            }

            // 频道搜索
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("搜索频道，如 CCTV5、湖南卫视", fontSize = 13.sp, color = MovieColors.InkSoft) },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "清空",
                                tint = MovieColors.InkSoft,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )

            // 状态行
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(12.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (channels.isEmpty()) "正在加载直播源…（$doneSources/${BuiltinLiveCatalog.all.size}）"
                        else "正在刷新直播源…（$doneSources/${BuiltinLiveCatalog.all.size}）",
                        fontSize = 11.sp,
                        color = MovieColors.InkSoft,
                    )
                } else {
                    val lineCount = channels.sumOf { it.urls.size }
                    Text(
                        "共 ${channels.size} 个频道 · $lineCount 条线路" +
                            if (failedSources > 0) " · $failedSources 个源暂时不可用" else "",
                        fontSize = 11.sp,
                        color = MovieColors.InkSoft,
                    )
                }
            }

            val kw = query.trim()
            val filtered = if (kw.isEmpty()) channels else channels.filter { it.name.contains(kw, ignoreCase = true) }

            LazyColumn(Modifier.fillMaxSize().navigationBarsPadding()) {
                // 我的频道（默认折叠，避免自建频道很多时把内置频道挤到下面）
                if (myChannels.isNotEmpty()) {
                    item(key = "my_header") {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.LiveTv, null, tint = MovieColors.Mint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "我的频道 · ${myChannels.size} 个",
                                color = MovieColors.Ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { myExpanded = !myExpanded }) {
                                Text(if (myExpanded) "收起" else "展开", fontSize = 12.sp, color = MovieColors.Mint)
                            }
                            TextButton(onClick = {
                                liveStore.clear()
                                myChannels = emptyList()
                                myExpanded = false
                            }) {
                                Text("清空", fontSize = 12.sp, color = MovieColors.InkSoft)
                            }
                        }
                    }
                    if (myExpanded) {
                        itemsIndexed(myChannels, key = { i, c -> "my_${i}_${c.url}" }) { _, c ->
                            LiveRow(
                                name = c.name,
                                lineCount = 1,
                                onPlay = { playing = LiveChannelGroup(c.name, c.logo, listOf(c.url)) },
                            )
                        }
                    }
                }

                // 内置直播源合并后的频道
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            if (loading && channels.isEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        Modifier.size(20.dp),
                                        color = MovieColors.Mint,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("正在加载内置直播源…", color = MovieColors.InkSoft, fontSize = 13.sp)
                                }
                            } else {
                                Text(
                                    if (kw.isNotEmpty()) "没有找到「$kw」相关频道"
                                    else "暂无可用频道，可点右上角刷新重试或导入自定义源",
                                    color = MovieColors.InkSoft,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(filtered, key = { i, c -> "ch_${i}_${c.name}" }) { _, c ->
                        LiveRow(
                            name = c.name,
                            lineCount = c.urls.size,
                            onPlay = { playing = c },
                        )
                    }
                }
                item(key = "footer") { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { if (!importing) showImport = false },
            containerColor = MovieColors.Card,
            title = { Text("导入自定义直播源", color = MovieColors.Ink, fontSize = 16.sp) },
            text = {
                Column {
                    OutlinedTextField(
                        value = importUrl,
                        onValueChange = { importUrl = it },
                        placeholder = {
                            Text("TVBox 接口 / m3u / txt 地址", fontSize = 12.sp, color = MovieColors.InkSoft)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (importStatus.isNotBlank() && !importing) {
                        Spacer(Modifier.height(6.dp))
                        Text(importStatus, fontSize = 11.sp, color = MovieColors.InkSoft)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !importing, onClick = { importCustom() }) {
                    if (importing) {
                        CircularProgressIndicator(Modifier.size(14.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(if (importing) "导入中…" else "导入", color = MovieColors.Mint)
                }
            },
            dismissButton = {
                TextButton(enabled = !importing, onClick = { showImport = false }) {
                    Text("取消", color = MovieColors.InkSoft)
                }
            },
        )
    }

    playing?.let { group ->
        // 与影视工具共用同一个播放器：每条线路作为一个「片源」，直播模式直接横屏全屏、自动换线
        val liveMovie = remember(group) {
            FreeMovieKit.Movie(
                name = group.name,
                pic = group.logo,
                remarks = "直播",
                year = "",
                area = "",
                typeName = "直播",
                variants = group.urls.mapIndexed { i, u ->
                    FreeMovieKit.Variant(
                        sourceId = "live_${i + 1}",
                        sourceName = "线路 ${i + 1}",
                        episodes = listOf(FreeMovieKit.Episode("直播", u)),
                    )
                },
            )
        }
        FreeMoviePlayer(
            movie = liveMovie,
            initialVariant = 0,
            initialEpisode = 0,
            initialPositionMs = 0L,
            onDismiss = { playing = null },
            onSave = {},
            live = true,
        )
    }
}

@Composable
private fun LiveRow(name: String, lineCount: Int, onPlay: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable { onPlay() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).background(MovieColors.Mint.copy(alpha = 0.16f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, null, tint = MovieColors.Mint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            name,
            color = MovieColors.Ink,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (lineCount > 1) {
            Text("$lineCount 线路", color = MovieColors.InkSoft, fontSize = 11.sp)
        }
    }
}
