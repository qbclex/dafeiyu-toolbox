package com.dafeiyu.toolsapp.feature.recommend.movie

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.settings.moviesources.BuiltinLiveCatalog
import com.dafeiyu.toolsapp.feature.settings.moviesources.LiveChannel
import com.dafeiyu.toolsapp.feature.settings.moviesources.TvBoxImporter
import com.dafeiyu.toolsapp.feature.settings.moviesources.UserLiveStore
import com.dafeiyu.toolsapp.feature.settings.moviesources.cleanLiveUrl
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
    val url = cleanLiveUrl(c.url)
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

    fun load(context: Context): List<LiveChannelGroup> = runCatching {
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
                val u = cleanLiveUrl(urls.optString(j))
                if (u.startsWith("http") && u !in list) list.add(u)
            }
            if (list.isNotEmpty()) {
                out.add(LiveChannelGroup(name, o.optString("logo"), list))
            }
        }
        out
    }.getOrDefault(emptyList())

    fun save(context: Context, list: List<LiveChannelGroup>) {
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

/** 最近观看的频道（本地保存名字、台标与线路，列表刷新后仍可一键回看）。 */
private object LiveRecentStore {
    private const val PREFS = "live_recent_channels"
    private const val KEY = "items"
    private const val MAX = 12

    fun load(context: Context): List<LiveChannelGroup> = runCatching {
        val raw = context.applicationContext.getSharedPreferences(PREFS, 0).getString(KEY, null)
            ?: return emptyList()
        val arr = JSONArray(raw)
        val out = ArrayList<LiveChannelGroup>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name")
            if (name.isBlank()) continue
            val urls = o.optJSONArray("urls")
            val list = ArrayList<String>()
            if (urls != null) for (j in 0 until urls.length()) {
                val u = cleanLiveUrl(urls.optString(j))
                if (u.startsWith("http") && u !in list) list.add(u)
            }
            if (list.isNotEmpty()) out.add(LiveChannelGroup(name, o.optString("logo"), list))
        }
        out
    }.getOrDefault(emptyList())

    fun add(context: Context, g: LiveChannelGroup): List<LiveChannelGroup> {
        val cur = load(context).filterNot { channelKey(it.name) == channelKey(g.name) }
        val next = (listOf(g) + cur).take(MAX)
        save(context, next)
        return next
    }

    fun clear(context: Context) {
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, 0).edit().remove(KEY).apply()
        }
    }

    private fun save(context: Context, list: List<LiveChannelGroup>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { g ->
                arr.put(
                    JSONObject()
                        .put("name", g.name)
                        .put("logo", g.logo)
                        .put("urls", JSONArray(g.urls.take(4))),
                )
            }
            context.applicationContext.getSharedPreferences(PREFS, 0).edit()
                .putString(KEY, arr.toString()).apply()
        }
    }
}

private val LIVE_TABS = listOf("全部", "央视", "卫视", "港澳台", "体育", "影视", "少儿", "地方", "我的")

/** 按频道名关键字归类（央视 / 卫视 / 港澳台 / 体育 / 影视 / 少儿 / 地方）。 */
private fun liveCategoryOf(name: String): String {
    val n = name.uppercase(Locale.ROOT)
    return when {
        "CCTV" in n || "央视" in name || "中央" in name || n.startsWith("CGTN") -> "央视"
        "凤凰" in name || "翡翠" in name || "TVB" in n || "澳视" in name || "澳门" in name ||
            "香港" in name || "台湾" in name || "中视" in name || "华视" in name || "民视" in name ||
            "东森" in name || "三立" in name || "TVBS" in n || "纬来" in name || "明珠" in name ||
            "无线" in name || "亚洲电视" in name -> "港澳台"
        "体育" in name || "SPORT" in n || "劲爆" in name || "足球" in name || "篮球" in name ||
            "NBA" in n || "英超" in name || "F1" in n -> "体育"
        "电影" in name || "影视" in name || "影院" in name || "剧场" in name || "CINEMA" in n ||
            "MOVIE" in n || "HBO" in n || "电视剧" in name -> "影视"
        "少儿" in name || "卡通" in name || "动画" in name || "儿童" in name || "动漫" in name ||
            "炫动" in name || "卡酷" in name || "宝贝" in name -> "少儿"
        "卫视" in name -> "卫视"
        else -> "地方"
    }
}

private fun cctvOrder(name: String): Int {
    val m = Regex("CCTV[\\s-]?(\\d+)", RegexOption.IGNORE_CASE).find(name)
    return m?.groupValues?.get(1)?.toIntOrNull() ?: if (name.uppercase(Locale.ROOT).contains("CGTN")) 90 else 99
}

private fun LiveChannelGroup.toMovie(): FreeMovieKit.Movie = FreeMovieKit.Movie(
    name = name,
    pic = logo,
    remarks = "直播",
    year = "",
    area = "",
    typeName = "直播",
    variants = urls.mapIndexed { i, u ->
        FreeMovieKit.Variant(
            sourceId = "live_${i + 1}",
            sourceName = "线路 ${i + 1}",
            episodes = listOf(FreeMovieKit.Episode("直播", u)),
        )
    },
)

/**
 * 直播工具：独立于影视的电视直播聚合。
 * 进入后先用本地缓存秒开频道列表，同时后台并行刷新内置直播源并渐进合并；
 * 同名频道合并多线路，播放失败自动换线。
 *
 * 界面参考电视直播软件排版：顶栏返回/标题/导入/刷新、常驻搜索框、分类标签（全部/央视/卫视/港澳台/体育/影视/少儿/地方/我的）、
 * 最近观看横向快捷入口，频道以三列宫格展示（大字号频道名 + 线路数）；播放器内可继续呼出频道面板换台。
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
    var cat by remember { mutableStateOf("全部") }
    var showImport by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var importUrl by remember { mutableStateOf("") }
    var importStatus by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf<LiveChannelGroup?>(null) }
    var recents by remember { mutableStateOf(LiveRecentStore.load(context)) }
    var loadJob by remember { mutableStateOf<Job?>(null) }

    fun startPlay(g: LiveChannelGroup) {
        recents = LiveRecentStore.add(context, g)
        playing = g
    }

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
                cat = "我的"
            }
        }
    }

    BackHandler(enabled = playing != null) { playing = null }

    // 自定义频道列表
    val myGroups = myChannels.map { c ->
        LiveChannelGroup(c.name, c.logo, listOf(cleanLiveUrl(c.url)))
    }.filter { it.name.isNotBlank() && it.urls.first().startsWith("http") }

    // 合并内置频道 + 自定义频道（同名合并线路）
    val combined = remember(channels, myChannels) {
        val map = LinkedHashMap<String, LiveChannelGroup>()
        channels.forEach { g ->
            val key = channelKey(g.name)
            if (key.isNotBlank()) map[key] = g
        }
        myChannels.forEach { c ->
            val url = cleanLiveUrl(c.url)
            val name = c.name.trim()
            if (name.isEmpty() || !url.startsWith("http")) return@forEach
            val key = channelKey(name)
            val cur = map[key]
            if (cur == null) {
                map[key] = LiveChannelGroup(name, c.logo.trim(), listOf(url))
            } else if (url !in cur.urls && cur.urls.size < 12) {
                map[key] = cur.copy(urls = cur.urls + url)
            }
        }
        map.values.toList()
    }

    val kw = query.trim()
    val shown = remember(combined, myGroups, cat, kw) {
        val base = when {
            kw.isNotEmpty() -> combined
            cat == "我的" -> myGroups
            cat == "全部" -> combined
            else -> combined.filter { liveCategoryOf(it.name) == cat }
        }
        val filtered = if (kw.isEmpty()) base else base.filter { it.name.contains(kw, ignoreCase = true) }
        if (kw.isEmpty() && cat == "央视") {
            filtered.sortedWith(compareBy({ cctvOrder(it.name) }, { it.name }))
        } else filtered
    }

    // 播放器内换台用：频道名 -> 分组
    val groupByName = remember(combined, myGroups) {
        val map = LinkedHashMap<String, LiveChannelGroup>()
        combined.forEach { map[it.name] = it }
        myGroups.forEach { if (it.name !in map) map[it.name] = it }
        map
    }
    // 只在真正开播后才构建播放器换台用的频道列表，避免刷新直播源时反复构建上万个对象
    val playerMovies = remember(groupByName, playing != null) {
        if (playing == null) emptyList() else groupByName.values.map { it.toMovie() }
    }

    Box(Modifier.fillMaxSize().background(MovieColors.Bg)) {
        Column(Modifier.fillMaxSize()) {
            MovieTopBar(
                title = "电视直播",
                onBack = onBack,
                actions = {
                    MovieTopAction(Icons.Rounded.Add, "导入直播源") { showImport = true }
                    MovieTopAction(Icons.Rounded.Refresh, "刷新直播源") { loadBuiltin() }
                },
            )

            // 常驻搜索框（圆角胶囊）
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(42.dp)
                    .clip(RoundedCornerShape(21.dp)).background(MovieColors.Card)
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = MovieColors.InkSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("搜索频道，如 CCTV5、湖南卫视", color = MovieColors.InkSoft, fontSize = 13.sp, maxLines = 1)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = MovieColors.Ink, fontSize = 13.sp),
                        cursorBrush = SolidColor(MovieColors.Mint),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        Modifier.size(24.dp).clip(RoundedCornerShape(12.dp))
                            .clickable { query = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, "清空", tint = MovieColors.InkSoft, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // 分类标签：全部 / 央视 / 卫视 / 港澳台 / 体育 / 影视 / 少儿 / 地方 / 我的
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LIVE_TABS.forEach { t ->
                    val selected = t == cat
                    val label = if (t == "我的" && myChannels.isNotEmpty()) "我的 ${myChannels.size}" else t
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            cat = t
                            if (t != "全部" && t != "我的") query = ""
                        }.padding(top = 2.dp),
                    ) {
                        Text(
                            label,
                            color = if (selected) MovieColors.Ink else MovieColors.InkSoft,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            Modifier.width(20.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp))
                                .background(if (selected) MovieColors.Mint else androidx.compose.ui.graphics.Color.Transparent),
                        )
                    }
                }
            }

            // 状态行：加载进度 / 频道与线路统计 / 搜索结果数
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (loading && combined.isEmpty()) {
                    CircularProgressIndicator(Modifier.size(12.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "正在加载直播源…（$doneSources/${BuiltinLiveCatalog.all.size}）",
                        fontSize = 11.sp, color = MovieColors.InkSoft,
                    )
                } else if (loading) {
                    CircularProgressIndicator(Modifier.size(12.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "正在刷新直播源…（$doneSources/${BuiltinLiveCatalog.all.size}） · 已有 ${combined.size} 个频道",
                        fontSize = 11.sp, color = MovieColors.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    val lineCount = combined.sumOf { it.urls.size }
                    Text(
                        "共 ${combined.size} 个频道 · $lineCount 条线路" +
                            if (failedSources > 0) " · $failedSources 个源暂不可用" else "",
                        fontSize = 11.sp, color = MovieColors.InkSoft,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (kw.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text("找到 ${shown.size} 个", fontSize = 11.sp, color = MovieColors.Mint)
                }
            }

            // 频道宫格
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 最近观看（仅「全部」且未搜索时显示）
                if (cat == "全部" && kw.isEmpty() && recents.isNotEmpty()) {
                    item(key = "recent", span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "最近观看", color = MovieColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "清空",
                                    color = MovieColors.InkSoft, fontSize = 11.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            LiveRecentStore.clear(context)
                                            recents = emptyList()
                                        }.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(recents, key = { channelKey(it.name) }) { r ->
                                    RecentChannelChip(
                                        name = r.name,
                                        onClick = { startPlay(groupByName[r.name] ?: r) },
                                    )
                                }
                            }
                        }
                    }
                }

                // 我的频道操作条
                if (cat == "我的") {
                    item(key = "my_bar", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "我的频道 · ${myGroups.size} 个",
                                color = MovieColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            if (myGroups.isNotEmpty()) {
                                Text(
                                    "清空",
                                    color = MovieColors.InkSoft, fontSize = 11.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            liveStore.clear()
                                            myChannels = emptyList()
                                        }.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Box(
                                Modifier.clip(RoundedCornerShape(14.dp)).background(MovieColors.MintDeep)
                                    .clickable { showImport = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text("导入直播源", color = MovieColors.Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (myGroups.isEmpty()) {
                        item(key = "my_empty", span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("还没有自定义频道", color = MovieColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "支持 TVBox 接口、m3u、txt 直播源链接，导入后自动合并同频道多线路",
                                    color = MovieColors.InkSoft, fontSize = 12.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                )
                                Spacer(Modifier.height(14.dp))
                                Box(
                                    Modifier.clip(RoundedCornerShape(18.dp)).background(MovieColors.Mint)
                                        .clickable { showImport = true }.padding(horizontal = 18.dp, vertical = 9.dp),
                                ) {
                                    Text("导入直播源", color = Color(0xFF102116), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 空态 / 加载中
                if (shown.isEmpty() && !(cat == "我的" && myGroups.isEmpty())) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            if (loading && combined.isEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("正在加载内置直播源…", color = MovieColors.InkSoft, fontSize = 13.sp)
                                }
                            } else {
                                Text(
                                    when {
                                        kw.isNotEmpty() -> "没有找到「$kw」相关频道"
                                        cat == "全部" -> "暂无可用频道，可点右上角刷新重试或导入自定义源"
                                        else -> "「$cat」分类下暂时没有频道"
                                    },
                                    color = MovieColors.InkSoft, fontSize = 13.sp, textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        shown,
                        key = { i, c -> "ch_${channelKey(c.name)}_$i" },
                    ) { _, c ->
                        LiveChannelTile(
                            name = c.name,
                            lineCount = c.urls.size,
                            onClick = { startPlay(c) },
                        )
                    }
                }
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
        // 与影视工具共用同一个播放器：每条线路作为一个「片源」，直播模式直接横屏全屏、自动换线；
        // 换台时用 key 重建播放器，确保新频道的线路状态从零开始
        key(group.name + "|" + group.urls.firstOrNull().orEmpty()) {
            val liveMovie = remember(group) { group.toMovie() }
            FreeMoviePlayer(
                movie = liveMovie,
                initialVariant = 0,
                initialEpisode = 0,
                initialPositionMs = 0L,
                onDismiss = { playing = null },
                onSave = {},
                live = true,
                liveChannels = playerMovies,
                onSwitchChannel = { m -> groupByName[m.name]?.let { startPlay(it) } },
            )
        }
    }
}

/** 频道宫格卡片：居中大字号频道名，多线路时在下方标注线路数。 */
@Composable
private fun LiveChannelTile(
    name: String,
    lineCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.aspectRatio(1.35f).clip(RoundedCornerShape(14.dp))
            .background(MovieColors.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                name,
                color = MovieColors.Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (lineCount > 1) {
                Spacer(Modifier.height(3.dp))
                Text("$lineCount 条线路", color = MovieColors.InkFaint, fontSize = 9.5.sp, maxLines = 1)
            }
        }
    }
}

/** 最近观看频道胶囊。 */
@Composable
private fun RecentChannelChip(name: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(MovieColors.Card)
            .clickable(onClick = onClick).padding(start = 8.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.PlayArrow, null, tint = MovieColors.Mint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            name, color = MovieColors.Ink, fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium, maxLines = 1,
        )
    }
}
