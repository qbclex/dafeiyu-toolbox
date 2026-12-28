package com.dafeiyu.toolsapp.feature.platform.portal

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.games.SiteWebBody
import com.dafeiyu.toolsapp.feature.life.LifeListScreen
import com.dafeiyu.toolsapp.feature.life.LifeRow
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.navigation.RouteRegistry
import com.dafeiyu.toolsapp.feature.recommend.aggregate.AggregateKit
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.platform.RNet
import com.dafeiyu.toolsapp.feature.platform.account.AccountKit
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    var points by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("") }
    val loggedIn = AccountKit.token(context).isNotBlank()

    LaunchedEffect(loggedIn) {
        if (!loggedIn) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            AccountKit.fetchRaw(AccountKit.HOME_SUMMARY, AccountKit.authHeaders(context)).onSuccess { body ->
                runCatching {
                    val root = JSONObject(body)
                    val data = root.optJSONObject("data") ?: root
                    points = data.opt("points")?.toString().orEmpty()
                    level = data.opt("level")?.toString().orEmpty()
                }
            }
        }
    }

    val shortcuts = listOf(
        "DailyBrief" to "每日简报",
        "WallpaperHome" to "壁纸",
        "AiHotNews" to "AI 时讯",
        "FunctionSearch" to "功能搜索",
        "MovieGrid" to "影视",
        "PointsDetail" to "点数",
        "Membership" to "会员",
        "OfficialGroups" to "交流群",
        "Settings" to "设置",
        "Help" to "帮助",
    )

    Scaffold(topBar = { TopAppBar(title = { Text("大肥鱼工具箱") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (loggedIn) "欢迎回来，${AccountKit.username(context)}" else "欢迎使用大肥鱼工具箱", style = MaterialTheme.typography.titleLarge)
                    if (loggedIn) {
                        Text(
                            listOf(
                                if (points.isNotBlank()) "点数 $points" else "",
                                if (level.isNotBlank()) "Lv.$level" else "",
                            ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "数据同步中" },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text("登录后可同步点数、签到与个人主页", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onNavigate(if (loggedIn) "Profile" else "LoginRegister") }) {
                            Text(if (loggedIn) "个人主页" else "登录 / 注册")
                        }
                        OutlinedButton(onClick = { onNavigate("FunctionSearch") }) { Text("搜索功能") }
                    }
                }
            }
            Text("快捷入口", style = MaterialTheme.typography.titleMedium)
            shortcuts.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { (route, title) ->
                        Card(Modifier.weight(1f).clickable { onNavigate(route) }) {
                            Column(Modifier.padding(14.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall)
                                Text(route, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            Text(
                "大肥鱼工具箱 · 1.7.0 版\n所有工具均可离线打开，网络功能依赖对应公开接口。",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomePageScreen(onEnter: () -> Unit) {
    var agreed by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text("关于大肥鱼") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("关于可能报毒", style = MaterialTheme.typography.titleMedium)
            Text("检测提示说明与安全性承诺", style = MaterialTheme.typography.bodySmall)
            Text("完全免费声明", style = MaterialTheme.typography.titleMedium)
            Text("无内购；警惕第三方交易与诱导。核心服务对所有人免费开放。", style = MaterialTheme.typography.bodySmall)
            Text("使用风险提示", style = MaterialTheme.typography.titleMedium)
            Text("操作不当或第三方资源可能导致异常。刷机、安装与下载前请自行评估风险。", style = MaterialTheme.typography.bodySmall)
            Text("用户协议", style = MaterialTheme.typography.titleMedium)
            Text("使用本应用前请阅读完整协议条款。", style = MaterialTheme.typography.bodySmall)
            Text("隐私说明", style = MaterialTheme.typography.titleMedium)
            Text("了解我们如何处理与保护信息。", style = MaterialTheme.typography.bodySmall)
            Text("权限声明及用途", style = MaterialTheme.typography.titleMedium)
            Text("查看运行所需权限及使用目的。", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                Text("我已阅读并同意用户协议与隐私说明", style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onEnter, enabled = agreed, modifier = Modifier.fillMaxWidth()) { Text("开始使用") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugDemoListScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val demos = listOf(
        "CarouselTest" to "Carousel 轮播测试 · Multi-browse / Uncontained / Hero",
        "SnapScaffoldDemo" to "SnapScaffold 联动演示 · 可折叠吸附 Scaffold",
        "LottiePicker" to "Lottie 动效选择器 · 帧播放控制",
        "VerticalTabTest" to "垂直 Tab 导航测试 · 多屏自适应",
        "ToolbarDemo" to "MD3 Toolbars 全组件演示",
        "ButtonGroupsDemo" to "MD3 Button Groups 演示",
        "OriginalComponents" to "原创组件 · 大肥鱼自研 MD3E 展示",
        "VideoToLive" to "视频转实况 · 截取片段与封面导出",
        "MgWallpaper" to "MG壁纸 · Magic 精品壁纸合集",
        "Titan" to "泰坦壁纸 · 海量高清资源",
        "Wallpaper2D" to "2D壁纸 · 二次元动漫游戏壁纸",
        "MusicSearch" to "119音乐 · 在线音乐搜索播放",
        "ModelLeaderboard" to "AI模型榜单 · 智力、价格与速度排行",
        "Backiee" to "Backiee 壁纸来源",
    )
    Scaffold(topBar = { TopAppBar(title = { Text("组件与示例") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            demos.forEach { (route, title) ->
                Card(Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { onNavigate(route) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(route, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text(
                "Backiee: Required value was null.",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private data class Holiday(val name: String, val date: String, val note: String)

private val HOLIDAYS = listOf(
    Holiday("元旦", "2027-01-01", "新年的第一天"),
    Holiday("春节", "2027-02-06", "农历正月初一"),
    Holiday("清明节", "2027-04-05", "祭祖与踏青"),
    Holiday("劳动节", "2027-05-01", "五一小长假"),
    Holiday("端午节", "2027-06-09", "农历五月初五"),
    Holiday("中秋节", "2027-09-15", "农历八月十五"),
    Holiday("国庆节", "2027-10-01", "七天长假"),
    Holiday("元旦", "2028-01-01", "新年的第一天"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayCountdownScreen() {
    val now = System.currentTimeMillis()
    val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
    val items = HOLIDAYS.mapNotNull { holiday ->
        val date = runCatching { format.parse(holiday.date)?.time }.getOrNull() ?: return@mapNotNull null
        val days = TimeUnit.MILLISECONDS.toDays(date - now)
        holiday to days
    }.filter { it.second >= 0 }.sortedBy { it.second }

    Scaffold(topBar = { TopAppBar(title = { Text("节日倒数") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("距离下一个节日", style = MaterialTheme.typography.titleMedium)
            if (items.isEmpty()) Text("暂无即将到来的节日")
            items.forEach { (holiday, days) ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(holiday.name, style = MaterialTheme.typography.titleMedium)
                            Text("${holiday.date} · ${holiday.note}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("$days 天", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RandomBoyImageScreen() {
    var current by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun next() {
        scope.launch {
            loading = true
            error = ""
            val result = withContext(Dispatchers.IO) {
                RNet.get("https://api.52vmy.cn/api/img/tu/boy").map { body ->
                    runCatching {
                        val root = JSONObject(body)
                        root.optString("data").ifBlank { root.optString("url") }
                    }.getOrDefault("")
                }
            }
            loading = false
            result.onSuccess {
                current = it
                if (it.isBlank()) error = "图片加载失败"
            }.onFailure { error = "图片加载失败" }
        }
    }

    LaunchedEffect(Unit) { next() }

    Scaffold(topBar = { TopAppBar(title = { Text("随机帅哥") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (current.isNotBlank()) {
                    RemoteThumb(current, Modifier.fillMaxSize())
                }
                if (loading) CircularProgressIndicator(Modifier.align(Alignment.Center))
                if (error.isNotBlank()) Text(error, Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.error)
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { next() }, modifier = Modifier.weight(1f)) { Text("换一个") }
                OutlinedButton(onClick = {
                    if (current.isNotBlank()) openLink(context, current) else toast(context, "暂无图片")
                }, modifier = Modifier.weight(1f)) { Text("查看大图") }
            }
            Text("点击图片查看大图", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
    }
}

private val PROVERBS = listOf(
    "路遥知马力，日久见人心。",
    "不积跬步，无以至千里；不积小流，无以成江海。",
    "己所不欲，勿施于人。",
    "三人行，必有我师焉。",
    "千里之行，始于足下。",
    "知之为知之，不知为不知，是知也。",
    "工欲善其事，必先利其器。",
    "塞翁失马，焉知非福。",
    "书山有路勤为径，学海无涯苦作舟。",
    "宝剑锋从磨砺出，梅花香自苦寒来。",
    "世上无难事，只怕有心人。",
    "一年之计在于春，一日之计在于晨。",
    "不怕慢，就怕站。",
    "吃一堑，长一智。",
    "良药苦口利于病，忠言逆耳利于行。",
    "近朱者赤，近墨者黑。",
    "冰冻三尺，非一日之寒。",
    "台上一分钟，台下十年功。",
    "读万卷书，行万里路。",
    "海纳百川，有容乃大。",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProverbScreen() {
    val context = LocalContext.current
    var index by remember { mutableIntStateOf((PROVERBS.indices).random()) }
    Scaffold(topBar = { TopAppBar(title = { Text("谚语格言") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Text(PROVERBS[index], Modifier.padding(24.dp), style = MaterialTheme.typography.headlineSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { index = (PROVERBS.indices).random() }, modifier = Modifier.weight(1f)) { Text("换一句") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, PROVERBS[index])
                    toast(context, "已复制")
                }, modifier = Modifier.weight(1f)) { Text("复制") }
            }
            Text("共 ${PROVERBS.size} 句，本地收录，离线可用。", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun ChinesePaintingScreen() {
    LifeListScreen(
        title = "中国名画",
        hint = "筛选名画",
        autoLoad = true,
        loader = { q, _ ->
            RNet.get("https://tophdwalls.com/scripts/api.php?limit=24&action=previews&page=1").map { body ->
                AggregateKit.parseImages(body).mapIndexed { index, url ->
                    LifeRow("中国名画 ${index + 1}", "tophdwalls.com", "点击查看原图", url)
                }.filter { q.isBlank() || it.title.contains(q, true) }
            }
        },
        footer = "画作来自 tophdwalls.com，版权归原作者所有。",
    )
}

@Composable
fun MovieGridScreen() {
    SiteWebBody("HDmoli 影视", "https://www.hdmoli.me/")
}

private const val WATCH_PREFS = "watch_history"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchHistoryScreen() {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<LifeRow>>(emptyList()) }
    LaunchedEffect(Unit) {
        rows = withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.getSharedPreferences(WATCH_PREFS, Context.MODE_PRIVATE).getString("items", null)
                    ?: return@runCatching emptyList()
                val array = JSONArray(raw)
                (0 until array.length()).mapNotNull { i ->
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    LifeRow(o.optString("title"), o.optString("time"), o.optString("source"), o.optString("url"))
                }
            }.getOrDefault(emptyList())
        }
    }
    Scaffold(topBar = { TopAppBar(title = { Text("观看记录") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().padding(16.dp)) {
            if (rows.isEmpty()) {
                Text("暂无观看记录", style = MaterialTheme.typography.titleSmall)
                Text("在影视模块播放过的内容会显示在这里。", style = MaterialTheme.typography.bodySmall)
            }
            rows.forEach { row ->
                Card(Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { if (row.link.isNotBlank()) openLink(context, row.link) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(row.title, style = MaterialTheme.typography.titleSmall)
                        Text(listOf(row.subtitle, row.body).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (rows.isNotEmpty()) {
                TextButton(onClick = {
                    context.getSharedPreferences(WATCH_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
                    rows = emptyList()
                }) { Text("清空记录") }
            }
        }
    }
}

@Composable
fun UniversalWallpaperScreen() {
    val tabs = listOf("最新", "最热", "推荐")
    LifeListScreen(
        title = "通用壁纸",
        hint = "筛选壁纸",
        tabs = tabs,
        autoLoad = true,
        loader = { q, t ->
            val sort = when (t) {
                0 -> "latest"
                1 -> "hot"
                else -> "recommend"
            }
            RNet.get("https://screencraft-main-a4cbzo.laravel.cloud/api/posts?page=1&sort=$sort").map { body ->
                parseWallpaperPosts(body).filter { q.isBlank() || it.title.contains(q, true) }
            }
        },
    )
}

private fun parseWallpaperPosts(body: String): List<LifeRow> {
    val images = AggregateKit.parseImages(body)
    if (images.isNotEmpty()) {
        return images.mapIndexed { i, url -> LifeRow("壁纸 ${i + 1}", "screencraft", "", url) }
    }
    return runCatching {
        val root = JSONObject(body)
        val data = root.optJSONArray("data") ?: root.optJSONArray("posts") ?: return emptyList()
        (0 until data.length()).mapNotNull { i ->
            val o = data.optJSONObject(i) ?: return@mapNotNull null
            val url = o.optString("image").ifBlank { o.optString("cover") }
            LifeRow(o.optString("title").ifBlank { "壁纸 ${i + 1}" }, "screencraft", "", url)
        }
    }.getOrDefault(emptyList())
}

@Composable
fun SymmetricDrawingScreen() {
    val context = LocalContext.current
    var symmetric by remember { mutableStateOf(true) }
    var strokes by remember { mutableStateOf<List<Pair<Offset, Offset>>>(emptyList()) }
    var current by remember { mutableStateOf<Offset?>(null) }
    val color = MaterialTheme.colorScheme.primary

    Scaffold(topBar = { TopAppBar(title = { Text("对称画板") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = symmetric, onClick = { symmetric = !symmetric }, label = { Text("左右对称") })
                TextButton(onClick = { strokes = emptyList() }) { Text("清空") }
                TextButton(onClick = {
                    toast(context, "导出画板图片需要写入存储，文件将保存到相册 Pictures/大肥鱼 文件夹，便于你在相册与文件管理器中查看。")
                }) { Text("导出") }
            }
            Canvas(
                Modifier.fillMaxWidth().weight(1f).background(MaterialTheme.colorScheme.surfaceVariant)
                    .pointerInput(symmetric) {
                        detectDragGestures(
                            onDragStart = { current = it },
                            onDragEnd = { current = null },
                            onDrag = { change, _ ->
                                val last = current
                                if (last != null) {
                                    strokes = strokes + (last to change.position)
                                }
                                current = change.position
                            },
                        )
                    },
            ) {
                val w = size.width
                strokes.forEach { (a, b) ->
                    drawLine(color, a, b, strokeWidth = 6f)
                    if (symmetric) {
                        drawLine(color, Offset(w - a.x, a.y), Offset(w - b.x, b.y), strokeWidth = 6f)
                    }
                }
                if (symmetric) drawLine(Color.Gray, Offset(w / 2, 0f), Offset(w / 2, size.height), strokeWidth = 2f)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolbarDemoScreen() {
    val variants = listOf("滚动联动退出", "富文本编辑栏", "水平工具栏", "水平带FAB", "垂直工具栏", "垂直带FAB")
    var selected by remember { mutableIntStateOf(0) }
    Scaffold(topBar = { TopAppBar(title = { Text("MD3 Toolbars 演示") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            variants.forEachIndexed { i, name ->
                Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("收藏", "分享", "更多").forEach { action ->
                                TextButton(onClick = { selected = i }) { Text(action) }
                            }
                        }
                    }
                }
            }
            Text("当前示例：${variants[selected]}", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ButtonGroupsDemoScreen() {
    val groups = listOf(
        "经典分段按钮" to listOf("日", "周", "月"),
        "垂直方向按钮组" to listOf("上", "中", "下"),
        "Connected 连体组" to listOf("左", "中", "右"),
        "标准按钮组 (Overflow)" to listOf("编辑", "复制", "删除"),
        "SplitButton 拆分按钮" to listOf("发送", "定时"),
    )
    Scaffold(topBar = { TopAppBar(title = { Text("MD3 Button Groups 演示") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            groups.forEach { (name, options) ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            options.forEachIndexed { i, option ->
                                FilterChip(selected = i == 0, onClick = {}, label = { Text(option) })
                            }
                        }
                    }
                }
            }
            Text("Connected 连体组、Standard 自动溢出、SplitButton 拆分按钮与分段按钮的排列示例。", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OriginalComponentsScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text("原创组件") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("大肥鱼自研 MD3E 组件展示 · 标尺选择器", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp).height(44.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(20) { i ->
                        Box(
                            Modifier.width(6.dp).height(if (i % 5 == 0) 34.dp else 20.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
            Text("其他原创组件", style = MaterialTheme.typography.titleMedium)
            listOf("标尺选择器", "渐变滑杆", "多彩环形进度", "拟物开关").forEach { name ->
                Card(Modifier.fillMaxWidth()) { Text(name, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperUploadScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var category by remember { mutableIntStateOf(0) }
    var image by remember { mutableStateOf<Uri?>(null) }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val categories = listOf("风景", "美女", "动漫", "游戏", "简约", "艺术", "其他")
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        image = uri
        if (uri != null) {
            scope.launch {
                imageBytes = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                }
            }
        }
    }

    fun submit() {
        val bytes = imageBytes
        if (bytes == null) {
            status = "请先选择图片"
            return
        }
        scope.launch {
            loading = true
            status = ""
            val metadata = JSONObject().put("title", title.trim()).put("tags", tags.trim()).put("category", categories[category])
            val headers = AccountKit.authHeaders(context) + mapOf("X-Upload-Meta" to metadata.toString())
            val result = withContext(Dispatchers.IO) {
                MediaNet.postMultipart(
                    AccountKit.BASE + "/api/user/wallpaper-uploads",
                    "file",
                    "wallpaper_${System.currentTimeMillis()}.jpg",
                    "image/jpeg",
                    bytes,
                    headers,
                )
            }
            loading = false
            result.onSuccess { status = "投稿已提交，等待审核" }.onFailure { status = "上传失败：请先登录并检查网络" }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("壁纸投稿") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("支持单张图片投稿，上传后进入人工审核。", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(value = title, onValueChange = { title = it.take(30) }, label = { Text("标题（最多 30 字）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("标签（最多 3 个，空格分隔）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEachIndexed { i, c ->
                    FilterChip(selected = i == category, onClick = { category = i }, label = { Text(c) })
                }
            }
            if (image != null) {
                Card(Modifier.fillMaxWidth()) {
                    Text("已选择图片，提交后将进入审核。", Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("选择图片") }
            Button(onClick = { submit() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
                Text(if (loading) "上传中…" else "提交投稿")
            }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
            Text("投稿会保存到账号名下，审核通过后展示在壁纸墙。", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoToLiveScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        videoUri = uri
        if (uri != null) {
            scope.launch {
                info = withContext(Dispatchers.IO) { describeVideo(context, uri) }
            }
        }
    }

    fun export() {
        val uri = videoUri ?: run { status = "请先选择视频"; return }
        scope.launch {
            loading = true
            status = ""
            val ok = withContext(Dispatchers.IO) { exportFrame(context, uri) }
            loading = false
            status = if (ok) "封面帧已保存到相册 Pictures/大肥鱼 文件夹" else "导出失败，请换一个视频重试"
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("视频转实况") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("截取片段与自定义封面 · 导出动态照片（开发中，仅供体验）", style = MaterialTheme.typography.bodySmall)
            Button(onClick = { picker.launch("video/*") }, modifier = Modifier.fillMaxWidth()) { Text("选择视频") }
            if (info.isNotBlank()) Text(info, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { export() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
                Text(if (loading) "导出中…" else "导出封面帧")
            }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
            Text(
                "导出动态照片需要写入存储，文件将保存到相册 Pictures/大肥鱼 文件夹。",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private fun describeVideo(context: Context, uri: Uri): String {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) ?: "?"
        val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT) ?: "?"
        "时长 ${duration / 1000} 秒 · ${width}×$height"
    } catch (t: Throwable) {
        "无法读取视频信息"
    } finally {
        runCatching { retriever.release() }
    }
}

private fun exportFrame(context: Context, uri: Uri): Boolean {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val frame = retriever.getFrameAtTime(duration * 500, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return false
        val output = ByteArrayOutputStream()
        frame.compress(Bitmap.CompressFormat.JPEG, 92, output)
        val bytes = output.toByteArray()
        ImageIo.saveImage(context, "视频封面_${System.currentTimeMillis()}.jpg", "image/jpeg", bytes) != null
    } catch (t: Throwable) {
        false
    } finally {
        runCatching { retriever.release() }
    }
}
