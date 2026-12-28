package com.dafeiyu.toolsapp.feature.platform.search

import androidx.activity.compose.BackHandler

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.life.LifeListScreen
import com.dafeiyu.toolsapp.feature.life.LifeRow
import com.dafeiyu.toolsapp.feature.life.stores.AppSearchKit
import com.dafeiyu.toolsapp.feature.life.stores.AppStoreKit
import com.dafeiyu.toolsapp.feature.news.FeedParse
import com.dafeiyu.toolsapp.feature.news.cat.CatKit
import com.dafeiyu.toolsapp.navigation.RouteRegistry
import com.dafeiyu.toolsapp.feature.platform.RNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicSearchScreen() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<ComicSearchKit.Hit>>(emptyList()) }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        scope.launch {
            loading = true
            error = ""
            val result = withContext(Dispatchers.IO) {
                RNet.get(ComicSearchKit.searchUrl(q)).map { ComicSearchKit.parse(it) }
            }
            loading = false
            result.onSuccess { hits = it }.onFailure { error = ComicSearchKit.FAIL }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ComicSearchKit.TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text(ComicSearchKit.HINT) },
                )
                Button(onClick = { runSearch() }) { Text(RNet.SEARCH) }
            }
            if (loading) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
            if (!loading && error.isBlank() && hits.isEmpty()) {
                Text(
                    if (query.isBlank()) ComicSearchKit.HINT else ComicSearchKit.EMPTY,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                items(hits) { hit ->
                    Card(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { openLink(context, hit.url) },
                    ) {
                        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (hit.cover.isNotBlank()) {
                                RemoteThumb(hit.cover, Modifier.width(68.dp).height(92.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(hit.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (hit.author.isNotBlank()) Text(hit.author, style = MaterialTheme.typography.bodySmall)
                                if (hit.note.isNotBlank()) Text(hit.note, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimeHubSearchScreen(browse: Boolean) {
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<AniListKit.Hit>>(emptyList()) }
    val scope = rememberCoroutineScope()

    fun load(q: String) {
        scope.launch {
            loading = true
            error = ""
            val result = withContext(Dispatchers.IO) {
                val payload = JSONObject().put("query", AniListKit.query(q)).toString()
                RNet.postJson(AniListKit.ENDPOINT, payload).map { AniListKit.parse(it) }
            }
            loading = false
            result.onSuccess { hits = it }.onFailure { error = AniListKit.FAIL }
        }
    }

    LaunchedEffect(browse) {
        if (browse) load("")
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(if (browse) AniListKit.TITLE_BROWSE else AniListKit.TITLE_SEARCH) })
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text(AniListKit.HINT) },
                )
                Button(onClick = { load(query.trim()) }) { Text(RNet.SEARCH) }
            }
            if (loading) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
            if (!loading && error.isBlank() && hits.isEmpty()) {
                Text(AniListKit.EMPTY, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
            }
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                items(AniListKit.rows(hits)) { row ->
                    AnimeRow(row)
                }
            }
        }
    }
}

@Composable
private fun AnimeRow(row: LifeRow) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { openLink(context, row.link) }) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(row.title, style = MaterialTheme.typography.titleSmall)
            if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun BingImageSearchScreen(title: String, querySuffix: String, sourceLabel: String) {
    LifeListScreen(
        title = title,
        hint = "输入关键词搜索图片",
        autoLoad = false,
        loader = { q, _ ->
            if (q.isBlank()) {
                Result.success(emptyList())
            } else {
                RNet.get(BingImageKit.searchUrl("$q $querySuffix".trim())).map { html ->
                    BingImageKit.toRows(BingImageKit.parse(html), sourceLabel)
                }
            }
        },
        footer = "图片结果来自 Bing 图片搜索，版权归原作者所有。",
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatFeedScreen() {
    var weight by remember { mutableStateOf("4.0") }
    var stage by remember { mutableIntStateOf(1) }
    var activity by remember { mutableIntStateOf(1) }
    val kg = weight.toDoubleOrNull()?.coerceIn(0.5, 12.0) ?: 0.0
    val grams = if (kg > 0) CatFeedKit.grams(kg, stage, activity) else 0

    Scaffold(topBar = { TopAppBar(title = { Text(CatFeedKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = weight,
                onValueChange = { weight = it },
                label = { Text(CatFeedKit.WEIGHT_HINT) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Text("阶段", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CatFeedKit.STAGES.forEachIndexed { i, s ->
                    FilterChip(selected = stage == i, onClick = { stage = i }, label = { Text(s) })
                }
            }
            Text("活动量", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CatFeedKit.ACTIVITY.forEachIndexed { i, s ->
                    FilterChip(selected = activity == i, onClick = { activity = i }, label = { Text(s) })
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(CatFeedKit.RESULT_TITLE, style = MaterialTheme.typography.titleMedium)
                    Text(if (grams > 0) "约 $grams 克 / 天" else "请输入 0.5–12 kg 的体重", style = MaterialTheme.typography.headlineSmall)
                    Text(CatFeedKit.advice(stage), style = MaterialTheme.typography.bodySmall)
                    Text(CatFeedKit.NOTE, style = MaterialTheme.typography.labelSmall)
                }
            }
            CatFeedKit.ADVICE.forEach { Text("· $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private data class AnatomyPart(val name: String, val image: String, val desc: String)

private val ANATOMY_PARTS = listOf(
    AnatomyPart(
        "尾巴",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_body.jpg",
        "当膝关节弯曲后伸展时，可以像弹簧一样爆发出有力的弹力。因为膝关节的发达，猫咪跳跃的高度能达到自身身高的五倍。",
    ),
    AnatomyPart(
        "肘部",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_body.jpg",
        "当猫咪趴下或者趴着起来时，主要靠肘部来支撑身体的力量。另外，肘部弯曲时会蓄积力量，伸展时利用这个力量来跳跃。",
    ),
    AnatomyPart(
        "腕部",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_paw.jpg",
        "腕的底部由八个小块的骨头组成，因为这个结构组成使得猫咪的腕部可以富余的运动。所以前脚掌着地时才不受到额外外力。",
    ),
    AnatomyPart(
        "瞳孔",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_face.jpg",
        "瞳孔就是眼睛正中央的黑色孔区，会随着光线的强弱而变化。",
    ),
    AnatomyPart(
        "眼睑",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_face.jpg",
        "也就是眼皮，分上眼睑和下眼睑，可以充分保护眼睛，而眼睑上的泪腺分泌的泪液可以保持眼球的滋润。",
    ),
    AnatomyPart(
        "虹膜",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_face.jpg",
        "虹膜可以控制瞳孔的大小，虹膜上有大量色素细胞的分布，可以保护视网膜、晶体、玻璃体不受紫外线的伤害。虹膜颜色也是品种判断的重要依据。",
    ),
    AnatomyPart(
        "胡须",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_face.jpg",
        "猫咪的胡须和身子宽度一样，越胖的猫咪胡须越长。因此，猫咪的胡须是猫咪特有的测量工具，在通过狭窄的地方时，会用胡须来判断是否能通过。",
    ),
    AnatomyPart(
        "舌头",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_mouth.jpg",
        "猫咪的鼻子可以闻到 500 公尺外的味道。鼻镜上的汗腺和皮脂腺分泌使得鼻镜湿润，气味分子容易附着，让嗅觉更敏锐。",
    ),
    AnatomyPart(
        "犬齿",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_claw.jpg",
        "用来刺穿猎物的肌肉和骨骼，也能将肉从骨头上切割下来。",
    ),
    AnatomyPart(
        "爪子",
        "https://api.dafeiyu-app.vip/i/app_assets/catbreed/anatomy_claw.jpg",
        "猫咪的指甲又弯又尖，且可以伸缩自如，把爪子收起来可以防止磨损指甲，走起路来不会发出声音，更有利于捕食猎物。",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatAnatomyScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text("猫咪解剖图鉴") }) }) { inner ->
        LazyColumn(
            Modifier.padding(inner).fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(ANATOMY_PARTS) { part ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RemoteThumb(part.image, Modifier.fillMaxWidth().height(170.dp))
                        Text(part.name, style = MaterialTheme.typography.titleMedium)
                        Text(part.desc, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatFoodScreen() {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<CatKit.Item>>(emptyList()) }
    var detail by remember { mutableStateOf<CatKit.Item?>(null) }
    BackHandler(enabled = detail != null) { detail = null }

    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) {
            runCatching {
                val text = context.assets.open("catbreed/catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                CatKit.parse(text).items.filter { it.module == "food" }
            }.getOrDefault(emptyList())
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(if (detail != null) detail!!.title else "猫咪饮食图鉴") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (detail != null) {
                Text(detail!!.summary, style = MaterialTheme.typography.titleSmall)
                Text(detail!!.body, style = MaterialTheme.typography.bodyMedium)
                Text("估算日粮，仅供参考", style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = { detail = null }) { Text("返回列表") }
                return@Column
            }
            if (items.isEmpty()) Text(CatKit.EMPTY)
            items.forEach { item ->
                Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text(item.summary, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { detail = item }) { Text("查看") }
                    }
                }
            }
        }
    }
}

private const val RSS_PREFS = "rss_store"
private const val RSS_ARTICLES = "articles_json"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RssStarredScreen() {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<LifeRow>>(emptyList()) }

    LaunchedEffect(Unit) {
        rows = withContext(Dispatchers.IO) { loadStarred(context) }
    }

    LifeListScreen(
        title = "RSS 收藏",
        hint = "筛选收藏文章",
        loader = { q, _ ->
            Result.success(if (q.isBlank()) rows else rows.filter { it.title.contains(q, true) || it.body.contains(q, true) })
        },
        emptyText = "还没有收藏文章",
    )
}

private fun loadStarred(context: Context): List<LifeRow> = runCatching {
    val raw = context.getSharedPreferences(RSS_PREFS, Context.MODE_PRIVATE)
        .getString(RSS_ARTICLES, null) ?: return emptyList()
    val array = JSONArray(raw)
    val out = ArrayList<LifeRow>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        if (!o.optBoolean("isStarred", false) && !o.optBoolean("starred", false)) continue
        out += LifeRow(
            title = o.optString("title"),
            subtitle = o.optString("author"),
            body = o.optString("summary"),
            link = o.optString("link"),
        )
    }
    out
}.getOrDefault(emptyList())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelLeaderboardScreen() {
    var rows by remember { mutableStateOf<List<ModelLeaderboardKit.Row>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    suspend fun loadNext() {
        loading = true
        error = ""
        val result = withContext(Dispatchers.IO) {
            RNet.get(ModelLeaderboardKit.url(page), ModelLeaderboardKit.headers())
                .map { ModelLeaderboardKit.parse(it) ?: ModelLeaderboardKit.Page(emptyList(), false) }
        }
        loading = false
        result.onSuccess {
            rows = rows + it.rows
            hasMore = it.hasMore
        }.onFailure { error = ModelLeaderboardKit.FAIL }
    }

    LaunchedEffect(Unit) { loadNext() }

    Scaffold(topBar = { TopAppBar(title = { Text(ModelLeaderboardKit.TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            if (error.isNotBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                        Text("公司 / 模型", Modifier.weight(1.5f), style = MaterialTheme.typography.labelSmall)
                        Text("智力分", Modifier.weight(0.7f), style = MaterialTheme.typography.labelSmall)
                        Text("入$/M", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall)
                        Text("出$/M", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall)
                        Text("T/s", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall)
                    }
                }
                items(rows) { row ->
                    Card(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Row(Modifier.padding(10.dp)) {
                            Column(Modifier.weight(1.5f)) {
                                Text(row.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(row.company, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(String.format("%.1f", row.intelligence), Modifier.weight(0.7f), style = MaterialTheme.typography.bodySmall)
                            Text(ModelLeaderboardKit.money(row.inputPrice), Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall)
                            Text(ModelLeaderboardKit.money(row.outputPrice), Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall)
                            Text(if (row.speed > 0) String.format("%.0f", row.speed) else "—", Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    if (loading) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
                    } else if (hasMore) {
                        TextButton(onClick = { page += 1; scope.launch { loadNext() } }, modifier = Modifier.fillMaxWidth()) {
                            Text("加载更多")
                        }
                    }
                }
            }
            Text(
                ModelLeaderboardKit.SOURCE_NOTE,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
fun AiSearchScreen() {
    LifeListScreen(
        title = AiSearchKit.TITLE,
        hint = AiSearchKit.HINT,
        autoLoad = false,
        loader = { q, _ ->
            if (q.isBlank()) {
                Result.success(emptyList())
            } else {
                Result.success(
                    AiSearchKit.modelHits(q).map { LifeRow(it.title, it.subtitle, it.body, it.link) } +
                        AiSearchKit.newsHits(q).map { LifeRow(it.title, it.subtitle, it.body, it.link) },
                )
            }
        },
        emptyText = AiSearchKit.EMPTY,
        failText = AiSearchKit.FAIL,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FunctionSearchScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var recent by remember { mutableStateOf<List<String>>(emptyList()) }
    val prefs = remember { context.getSharedPreferences("function_search", Context.MODE_PRIVATE) }

    LaunchedEffect(Unit) {
        recent = prefs.getString("recent", "")?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
    }

    fun saveRecent(q: String) {
        val list = (listOf(q) + recent.filter { it != q }).take(8)
        recent = list
        prefs.edit().putString("recent", list.joinToString("\n")).apply()
    }

    val results = remember(query) {
        val q = query.trim()
        com.dafeiyu.toolsapp.navigation.FeatureCatalog.entries.asSequence()
            .filter { it.route != "FunctionSearch" }
            .filter {
                q.isEmpty() || it.title.contains(q, true) || it.description.contains(q, true) ||
                    it.route.contains(q, true)
            }
            .take(60)
            .toList()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("功能搜索") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().padding(12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("输入功能名 / 描述 / 路由") },
            )
            if (query.isBlank() && recent.isNotEmpty()) {
                Text("最近搜索", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { item ->
                        FilterChip(selected = false, onClick = { query = item }, label = { Text(item) })
                    }
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp)) {
                items(results) { entry ->
                    Card(
                        Modifier.fillMaxWidth().padding(bottom = 6.dp).clickable {
                            saveRecent(query.trim())
                            onNavigate(entry.route)
                        },
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            Text(entry.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${entry.group} · ${entry.route}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarketScreen() {
    LifeListScreen(
        title = "应用市场",
        hint = AppStoreKit.SEARCH_HINT,
        autoLoad = true,
        loader = { q, _ ->
            if (q.isBlank()) {
                RNet.get(AppStoreKit.XIAOMI_LIST).map { AppStoreKit.parseXiaomiList(it) }
            } else {
                RNet.get(AppStoreKit.xiaomiSearchUrl(q)).map { payload ->
                    AppStoreKit.parseXiaomiList(payload).ifEmpty { AppSearchKit.parse(payload) }
                }
            }
        },
        footer = AppStoreKit.NOTE,
    )
}

@Composable
fun MarketSearchScreen() {
    LifeListScreen(
        title = "市场搜索",
        hint = AppStoreKit.SEARCH_HINT,
        autoLoad = false,
        loader = { q, _ ->
            if (q.isBlank()) Result.success(emptyList())
            else RNet.get(AppStoreKit.xiaomiSearchUrl(q)).map { AppSearchKit.parse(it) }
        },
    )
}

@Composable
fun Switch520SearchScreen() {
    LifeListScreen(
        title = "Switch520 搜索",
        hint = "搜索 Switch 游戏资源",
        autoLoad = false,
        loader = { q, _ ->
            if (q.isBlank()) {
                Result.success(emptyList())
            } else {
                RNet.get("https://www.gamer520.com/?s=" + RNet.encode(q)).map { html ->
                    FeedParse.anchors(html, "https://www.gamer520.com", 60)
                        .filter { it.link.contains("/") && !it.link.endsWith(".com/") }
                        .map { LifeRow(it.title, "Switch520", "", it.link) }
                }
            }
        },
        footer = "资源来自 gamer520.com，下载与安装请遵守来源站说明。",
    )
}
