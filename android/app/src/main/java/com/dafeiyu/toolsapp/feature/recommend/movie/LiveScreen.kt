package com.dafeiyu.toolsapp.feature.recommend.movie

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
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
/** 频道名归一化：忽略大小写、空格、连字符，并剥掉「高清 / 台 / 标 / 直播」等后缀，把各源同名频道合并成一个。 */
private val CHANNEL_SUFFIXES = listOf("超高清", "高清", "超清", "标清", "蓝光", "频道", "直播", "HD", "SD", "台", "标", "频标")

private fun channelKey(name: String): String {
    var k = name.trim().uppercase(Locale.ROOT).replace(Regex("[\\s\\-_·　]+"), "")
    while (true) {
        val hit = CHANNEL_SUFFIXES.filter { k.length > it.length + 1 && k.endsWith(it) }.maxByOrNull { it.length }
            ?: break
        k = k.dropLast(hit.length)
    }
    return k
}

/** 归一后的频道 key：央视 / CGTN 走 canonicalCctv，其余走 channelKey；收藏、最近、合并都用它。 */
private fun liveKey(name: String): String = canonicalCctv(name)?.first ?: channelKey(name)

private fun mergeChannel(
    map: LinkedHashMap<String, LiveChannelGroup>,
    c: LiveChannel,
) {
    val rawName = c.name.trim().trim('-', '－', '_', ' ').trim()
    val url = cleanLiveUrl(c.url)
    if (rawName.isBlank() || !url.startsWith("http")) return
    // 央视台名归一（CCTV-01 / CCTV1高清 / CCTV1综合 → CCTV1综合），避免各源的重复央视台铺满列表
    val cctv = canonicalCctv(rawName)
    val key = cctv?.first ?: liveKey(rawName)
    if (key.isBlank()) return
    val name = cctv?.second ?: rawName
    val cur = map[key]
    if (cur == null) {
        map[key] = LiveChannelGroup(
            name = name,
            logo = c.logo.trim(),
            urls = listOf(url),
        )
    } else {
        val urls = if (url in cur.urls || cur.urls.size >= 12) cur.urls else cur.urls + url
        val bestName = if (cctv != null) name else if (name.length < cur.name.length) name else cur.name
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
        val cur = load(context).filterNot { liveKey(it.name) == liveKey(g.name) }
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
 * 界面参考主流电视直播软件（电视家 / 央视频 / TiviMate）：
 * 顶栏 + 常驻搜索框 + 分类标签；「最近观看 / 热门频道」快捷开播；
 * 频道以带彩色台标的三列宫格呈现，全部频道按 央视 → 卫视 → 港澳台 → 体育 → 影视 → 少儿 → 地方
 * 分节展示并排序；支持星标收藏频道，在「我的」里管理收藏与自定义导入源；播放器内可呼出换台面板。
 */
@Composable
fun LiveScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val liveStore = remember(context) { UserLiveStore(context) }
    val favPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("live_fav_channels", 0)
    }

    var channels by remember { mutableStateOf<List<LiveChannelGroup>>(emptyList()) }
    var myChannels by remember { mutableStateOf(liveStore.load()) }
    var favorites by remember {
        mutableStateOf(favPrefs.getStringSet("names", emptySet())?.toSet() ?: emptySet())
    }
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

    fun isFavorite(name: String): Boolean = favorites.any { liveKey(it) == liveKey(name) }

    fun toggleFavorite(name: String) {
        val key = liveKey(name)
        val next = if (favorites.any { liveKey(it) == key }) {
            favorites.filterNot { liveKey(it) == key }.toSet()
        } else {
            favorites + name
        }
        favorites = next
        favPrefs.edit().putStringSet("names", next.toMutableSet()).apply()
    }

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
            val cctv = canonicalCctv(g.name)
            val key = liveKey(g.name)
            if (key.isNotBlank()) working[key] = if (cctv != null) g.copy(name = cctv.second) else g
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
    val myGroups = remember(myChannels) {
        myChannels.map { c ->
            LiveChannelGroup(c.name, c.logo, listOf(cleanLiveUrl(c.url)))
        }.filter { it.name.isNotBlank() && it.urls.first().startsWith("http") }
    }

    // 合并内置频道 + 自定义频道（同名合并线路）
    val combined = remember(channels, myChannels) {
        val map = LinkedHashMap<String, LiveChannelGroup>()
        channels.forEach { g ->
            val key = liveKey(g.name)
            if (key.isNotBlank()) map[key] = g
        }
        myChannels.forEach { c ->
            val url = cleanLiveUrl(c.url)
            val name = c.name.trim()
            if (name.isEmpty() || !url.startsWith("http")) return@forEach
            val cctv = canonicalCctv(name)
            val key = liveKey(name)
            val displayName = cctv?.second ?: name
            val cur = map[key]
            if (cur == null) {
                map[key] = LiveChannelGroup(displayName, c.logo.trim(), listOf(url))
            } else if (url !in cur.urls && cur.urls.size < 12) {
                map[key] = cur.copy(urls = cur.urls + url)
            }
        }
        map.values.toList()
    }

    val kw = query.trim()

    // 频道名 -> 分组（最近观看 / 播放器换台使用）
    val groupByName = remember(combined, myGroups) {
        val map = LinkedHashMap<String, LiveChannelGroup>()
        combined.forEach { map[it.name] = it }
        myGroups.forEach { if (it.name !in map) map[it.name] = it }
        map
    }

    // 收藏的频道（按当前合并列表还原最新线路）
    val favGroups = remember(combined, favorites) {
        val keys = favorites.map { liveKey(it) }.toSet()
        sortLiveByCategory(combined.filter { liveKey(it.name) in keys }, "全部") { it.name }
    }

    // 热门快捷频道（无最近观看时展示，一键开播）
    val quickChannels = remember(combined) {
        if (combined.isEmpty()) return@remember emptyList()
        listOf(
            "CCTV1", "CCTV2", "CCTV5", "CCTV6", "CCTV13",
            "湖南卫视", "浙江卫视", "东方卫视", "江苏卫视", "北京卫视", "凤凰中文", "广东体育",
        ).mapNotNull { key ->
            if (key.startsWith("CCTV")) {
                val n = key.removePrefix("CCTV")
                val re = Regex("^CCTV[\\s-]?$n(?!\\d)", RegexOption.IGNORE_CASE)
                combined.firstOrNull { re.containsMatchIn(it.name.trim()) }
            } else {
                combined.firstOrNull { it.name.contains(key) }
            }
        }.distinctBy { liveKey(it.name) }
    }

    // 分节：全部 → 按分类分节排序；分类 Tab → 单节排序；搜索 → 全部分类按序排
    val sections: List<Pair<String, List<LiveChannelGroup>>> = remember(combined, cat, kw) {
        when {
            kw.isNotEmpty() -> {
                val hit = combined.filter { it.name.contains(kw, ignoreCase = true) }
                val sorted = hit.sortedWith(
                    compareBy(
                        { c -> LIVE_SECTION_ORDER.indexOf(liveCategoryOf(c.name)).let { i -> if (i < 0) 99 else i } },
                        { c -> cctvOrder(c.name) },
                        { c -> c.name },
                    ),
                )
                listOf("" to sorted)
            }
            cat == "全部" -> {
                val grouped = combined.groupBy { liveCategoryOf(it.name) }
                LIVE_SECTION_ORDER.mapNotNull { c ->
                    val list = grouped[c] ?: return@mapNotNull null
                    if (list.isEmpty()) null else c to sortLiveByCategory(list, c) { it.name }
                }
            }
            cat == "我的" -> emptyList()
            else -> {
                val filtered = combined.filter { liveCategoryOf(it.name) == cat }
                listOf(cat to sortLiveByCategory(filtered, cat) { it.name })
            }
        }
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
            LiveSearchField(
                query = query,
                onQuery = { query = it },
                placeholder = "搜索频道，如 CCTV5、湖南卫视",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                dark = false,
            )

            Spacer(Modifier.height(8.dp))
            LiveCategoryRow(
                categories = LIVE_CATEGORIES,
                selected = cat,
                onSelect = { t ->
                    cat = t
                    if (t != "全部" && t != "我的") query = ""
                },
                dark = false,
            )

            // 状态行（紧凑）：加载进度 / 搜索命中 / 频道统计
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    loading && combined.isEmpty() -> {
                        CircularProgressIndicator(Modifier.size(12.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "正在加载直播源…（$doneSources/${BuiltinLiveCatalog.all.size}）",
                            fontSize = 11.sp, color = MovieColors.InkSoft,
                        )
                    }
                    loading -> {
                        CircularProgressIndicator(Modifier.size(12.dp), color = MovieColors.Mint, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "正在刷新直播源…（$doneSources/${BuiltinLiveCatalog.all.size}） · 已有 ${combined.size} 个频道",
                            fontSize = 11.sp, color = MovieColors.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    kw.isNotEmpty() -> {
                        Text(
                            "找到 ${sections.firstOrNull()?.second?.size ?: 0} 个频道",
                            fontSize = 11.5.sp, color = MovieColors.Mint, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    cat == "我的" -> {
                        Text(
                            "收藏 ${favGroups.size} 个 · 自定义 ${myGroups.size} 个",
                            fontSize = 11.5.sp, color = MovieColors.InkSoft, modifier = Modifier.weight(1f),
                        )
                    }
                    else -> {
                        val lineCount = combined.sumOf { it.urls.size }
                        Text(
                            "共 ${combined.size} 个频道 · $lineCount 条线路" +
                                if (failedSources > 0) " · $failedSources 个源暂不可用" else "",
                            fontSize = 11.sp, color = MovieColors.InkSoft,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // ---------------- 我的：收藏频道 + 自定义导入频道 ----------------
            if (cat == "我的" && kw.isEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "fav_hdr", span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader("我的收藏 · ${favGroups.size}")
                    }
                    if (favGroups.isEmpty()) {
                        item(key = "fav_hint", span = { GridItemSpan(maxLineSpan) }) {
                            HintCard("还没有收藏频道", "点频道卡右上角的 ☆ 收藏常看的台，下次在这里一键开播")
                        }
                    }
                    itemsIndexed(favGroups, key = { i, c -> "fav_${liveKey(c.name)}_$i" }) { _, c ->
                        LiveChannelTile(
                            name = c.name,
                            lineCount = c.urls.size,
                            logo = c.logo,
                            favorite = true,
                            onClick = { startPlay(c) },
                            onToggleFavorite = { toggleFavorite(c.name) },
                        )
                    }

                    item(key = "my_hdr", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "自定义频道 · ${myGroups.size}", color = MovieColors.Ink, fontSize = 14.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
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
                                Spacer(Modifier.width(4.dp))
                            }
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
                                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(18.dp)).background(MovieColors.Card)
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("还没有自定义频道", color = MovieColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "支持 TVBox 接口、m3u、txt 直播源链接，导入后自动合并同频道多线路",
                                    color = MovieColors.InkSoft, fontSize = 12.sp, textAlign = TextAlign.Center,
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
                    itemsIndexed(myGroups, key = { i, c -> "my_${liveKey(c.name)}_$i" }) { _, c ->
                        LiveChannelTile(
                            name = c.name,
                            lineCount = c.urls.size,
                            logo = c.logo,
                            favorite = isFavorite(c.name),
                            onClick = { startPlay(c) },
                            onToggleFavorite = { toggleFavorite(c.name) },
                        )
                    }
                }
            } else {
                // ---------------- 频道宫格 ----------------
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 最近观看 / 热门频道（仅「全部」且未搜索时显示）
                    if (cat == "全部" && kw.isEmpty()) {
                        item(key = "recent", span = { GridItemSpan(maxLineSpan) }) {
                            Column(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                                if (recents.isNotEmpty()) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 8.dp),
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
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(recents, key = { liveKey(it.name) }) { r ->
                                            RecentChannelChip(
                                                name = r.name,
                                                logo = r.logo,
                                                onClick = { startPlay(groupByName[r.name] ?: r) },
                                            )
                                        }
                                    }
                                } else if (quickChannels.isNotEmpty()) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "热门频道", color = MovieColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text("点击直接开播", color = MovieColors.InkFaint, fontSize = 11.sp)
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(quickChannels, key = { liveKey(it.name) }) { c ->
                                            RecentChannelChip(
                                                name = c.name,
                                                logo = c.logo,
                                                onClick = { startPlay(c) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 空态 / 加载中
                    if (sections.isEmpty() || (sections.size == 1 && sections.first().second.isEmpty())) {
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
                                            kw.isNotEmpty() -> "没有找到「$kw」相关频道，换个关键词试试"
                                            cat == "全部" -> "暂无可用频道，可点右上角刷新重试或导入自定义源"
                                            else -> "「$cat」分类下暂时没有频道"
                                        },
                                        color = MovieColors.InkSoft, fontSize = 13.sp, textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    sections.forEach { (sectionName, list) ->
                        if (sectionName.isNotEmpty()) {
                            item(key = "hdr_$sectionName", span = { GridItemSpan(maxLineSpan) }) {
                                SectionHeader(
                                    title = if (kw.isNotEmpty()) "搜索结果 · ${list.size}" else "$sectionName · ${list.size}",
                                )
                            }
                        }
                        itemsIndexed(
                            list,
                            key = { i, c -> "ch_${sectionName}_${liveKey(c.name)}_$i" },
                        ) { _, c ->
                            LiveChannelTile(
                                name = c.name,
                                lineCount = c.urls.size,
                                logo = c.logo,
                                favorite = isFavorite(c.name),
                                onClick = { startPlay(c) },
                                onToggleFavorite = { toggleFavorite(c.name) },
                            )
                        }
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

/** 分类分节标题：左侧色条 + 标题 + 右侧数量提示。 */
@Composable
private fun SectionHeader(title: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 2.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(MovieColors.Mint),
        )
        Spacer(Modifier.width(7.dp))
        Text(title, color = MovieColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HintCard(title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp)).background(MovieColors.Card)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(title, color = MovieColors.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = MovieColors.InkSoft, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

/** 最近观看 / 热门频道快捷胶囊：彩色台标 + 频道名。 */
@Composable
private fun RecentChannelChip(name: String, logo: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(MovieColors.Card)
            .clickable(onClick = onClick).padding(start = 7.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiveLogo(name = name, logo = logo, size = 28.dp)
        Spacer(Modifier.width(7.dp))
        Text(
            name, color = MovieColors.Ink, fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium, maxLines = 1,
        )
    }
}
