package com.dafeiyu.toolsapp.feature.culture.novel

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.SourceRepository
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.FishColors
import com.dafeiyu.toolsapp.ui.shell.SettingsGroup
import com.dafeiyu.toolsapp.ui.shell.SettingsGroupTitle
import com.dafeiyu.toolsapp.ui.shell.SettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 小说阅读 —— 对齐鱼儿工具箱 v101：
 * 首页「推荐 / 书架 / 阅读历史 / 下载」四个页签 + 多源搜索，书籍详情页，阅读器单独一屏。
 */
@Composable
fun NovelScreen(onBack: () -> Unit) {
    var stage by remember { mutableStateOf<NovelStage>(NovelStage.Home) }
    when (val s = stage) {
        NovelStage.Home -> NovelHome(
            onBack = onBack,
            onOpen = { hit -> stage = NovelStage.Detail(hit) },
        )

        is NovelStage.Detail -> NovelDetail(
            hit = s.hit,
            onBack = { stage = NovelStage.Home },
            onRead = { chapters, index -> stage = NovelStage.Read(s.hit, chapters, index) },
        )

        is NovelStage.Read -> NovelReaderScreen(
            hit = s.hit,
            chapters = s.chapters,
            startIndex = s.index,
            onBack = { stage = NovelStage.Detail(s.hit) },
        )
    }
}

private sealed interface NovelStage {
    data object Home : NovelStage
    data class Detail(val hit: NovelKit.Hit) : NovelStage
    data class Read(val hit: NovelKit.Hit, val chapters: List<NovelKit.Chapter>, val index: Int) : NovelStage
}

// ---------------------------------------------------------------------------
// 首页
// ---------------------------------------------------------------------------

private val TABS = listOf("推荐", "书架", "阅读历史", "下载")

@Composable
private fun NovelHome(onBack: () -> Unit, onOpen: (NovelKit.Hit) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<NovelKit.SearchResult?>(null) }
    var resultFor by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }
    var sourceFilter by remember { mutableStateOf("") }
    var recent by remember { mutableStateOf(NovelStore.recentSearches(context)) }
    var tab by remember { mutableIntStateOf(0) }
    var shelf by remember { mutableStateOf(NovelStore.shelf(context)) }
    var history by remember { mutableStateOf(NovelStore.history(context)) }
    var downloads by remember { mutableStateOf(NovelStore.downloads(context)) }
    var rank by remember { mutableStateOf(NovelStore.rank(context)) }
    var showSourceManager by remember { mutableStateOf(false) }

    // 首页排行榜：先用本地缓存立刻显示，30 分钟过期后后台刷新
    LaunchedEffect(Unit) {
        if (rank.isEmpty() || System.currentTimeMillis() - NovelStore.rankSavedAt(context) > 30 * 60_000L) {
            val fresh = withContext(Dispatchers.IO) {
                runCatching {
                    NewsNet.get(
                        NovelHotListKit.url(
                            NovelHotListKit.GENDER_MALE,
                            NovelHotListKit.ALL,
                            NovelHotListKit.RANKS.first().second,
                        ),
                        readTimeoutMs = 15_000,
                    ).getOrNull()?.let(NovelHotListKit::parse).orEmpty()
                }.getOrDefault(emptyList())
            }
            if (fresh.isNotEmpty()) {
                NovelStore.saveRank(context, fresh)
                rank = fresh
            }
        }
    }

    // 当前搜索任务：新搜索会取消旧搜索，避免结果串台（对齐 legado 的 mSearchId）
    var activeSearch by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun runSearch(keyword: String) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return
        activeSearch?.cancel()
        focus.clearFocus()
        query = kw
        resultFor = kw
        sourceFilter = ""
        NovelStore.addRecentSearch(context, kw)
        recent = NovelStore.recentSearches(context)
        val cached = NovelKit.cachedSearch(context, kw)
        if (cached != null) {
            results = NovelKit.SearchResult(cached, listOf(NovelKit.SearchOutcome("缓存", cached)))
            hint = if (cached.isEmpty()) NovelKit.EMPTY else ""
            searching = false
            return
        }
        results = null
        searching = true
        hint = "正在搜索…"
        activeSearch = scope.launch {
            NovelKit.searchStreaming(
                keyword = kw,
                context = context,
                onBatch = { hits, batchOutcomes ->
                    // 结果"来一个显示一个"：每批到达立刻刷新，来源摘要同步更新
                    if (hits.isNotEmpty()) {
                        results = NovelKit.SearchResult(hits, batchOutcomes)
                        hint = ""
                    }
                },
                onDone = { hits, outcomes ->
                    // 只在有结果时写缓存：空结果缓存会让后续搜索一直显示 0 本
                    if (hits.isNotEmpty()) NovelKit.saveSearch(context, kw, hits)
                    results = NovelKit.SearchResult(hits, outcomes)
                    hint = if (hits.isEmpty()) NovelKit.EMPTY else ""
                    searching = false
                },
            )
        }
    }

    SettingsPage("小说", "多源搜索 · 热门推荐 · 在线阅读", onBack) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                placeholder = { Text(NovelKit.SEARCH_HINT, fontSize = 13.sp) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = {
                        if (query.isNotEmpty()) {
                            query = ""
                            results = null
                            hint = ""
                        } else {
                            runSearch(query)
                        }
                    }) {
                        Icon(
                            if (query.isNotEmpty()) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = if (query.isNotEmpty()) "清空" else "搜索",
                            modifier = Modifier.size(19.dp),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch(query) }),
            )
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            color = FishColors.Blue.copy(alpha = 0.10f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.clickable {
                showSourceManager = true
                Feedback.tap(context)
            },
        ) {
            Text(
                "书源管理 · 已内嵌 ${SourceRepository.sourceCount(context)} 个（点此更新/开关）",
                fontSize = 11.sp,
                color = FishColors.Blue,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))

        if (showSourceManager) SourceManagerSheet(onDismiss = { showSourceManager = false })

        if (searching) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    color = FishColors.Blue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "正在搜索「$resultFor」… 已找到 ${results?.hits?.size ?: 0} 本",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (results != null) {
            val all = results?.hits.orEmpty()
            val outcomes = results?.outcomes.orEmpty()
            val list = if (sourceFilter.isBlank()) all else all.filter { sourceFilter in it.sources }
            Text(
                if (all.isEmpty()) hint.ifBlank { NovelKit.EMPTY }
                else if (searching) "已找到 ${list.size} 本 · 边搜边显示，仍在搜索…"
                else "找到 ${list.size} 本 · 同名书已合并，多源优先",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
            if (outcomes.any { it.source != "缓存" }) {
                // 全量书源命中数以千计，不能整条铺开——只列命中的前几个 + 汇总，最多两行
                val hitOutcomes = outcomes.filter { it.source != "缓存" && it.hits.isNotEmpty() }
                    .sortedByDescending { it.hits.size }
                val summary = buildString {
                    append("命中来源 ${hitOutcomes.size} 个")
                    if (hitOutcomes.isNotEmpty()) {
                        append("：")
                        append(hitOutcomes.take(6).joinToString(" · ") { "${it.source} ${it.hits.size} 本" })
                        if (hitOutcomes.size > 6) append(" 等")
                    }
                }
                Text(
                    summary,
                    fontSize = 11.sp,
                    color = FishColors.Green,
                    maxLines = 2,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
            }
            // 按本次真正命中的书源筛选（最多列 6 个），不再固定写死得奇/独步
            val filterLabels = outcomes.filter { it.source != "缓存" && it.hits.isNotEmpty() }
                .sortedByDescending { it.hits.size }.map { it.source }.distinct().take(6)
            if (filterLabels.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (sourceFilter.isBlank()) FishColors.Blue.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { sourceFilter = "" },
                    ) {
                        Text("全部", fontSize = 11.sp, color = if (sourceFilter.isBlank()) FishColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    filterLabels.forEach { label ->
                        Surface(
                            color = if (sourceFilter == label) FishColors.Blue.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { sourceFilter = label },
                        ) {
                            Text(label, fontSize = 11.sp, color = if (sourceFilter == label) FishColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val shelfKeys = remember(results, context) {
                runCatching { NovelStore.shelf(context) }.getOrDefault(emptyList())
                    .map { it.title + "|" + it.author }.toSet()
            }
            list.forEach { hit ->
                HitRow(hit, shelfKeys.contains(hit.title + "|" + hit.author)) { onOpen(hit) }
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "点搜索框换个关键词重新搜",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        } else if (!searching) {
            if (recent.isNotEmpty()) {
                SettingsGroupTitle("最近搜索")
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    recent.take(4).forEach { kw ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { runSearch(kw) },
                        ) {
                            Text(kw, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                    Text("清空", fontSize = 11.sp, color = FishColors.Red,
                        modifier = Modifier.clickable {
                            NovelStore.clearRecentSearches(context)
                            recent = emptyList()
                        })
                }
                Spacer(Modifier.height(14.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TABS.forEachIndexed { index, label ->
                    val on = tab == index
                    Surface(
                        color = if (on) FishColors.Blue else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable {
                            tab = index
                            shelf = NovelStore.shelf(context)
                            history = NovelStore.history(context)
                            downloads = NovelStore.downloads(context)
                            Feedback.tap(context)
                        },
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (tab) {
                0 -> {
                    if (rank.isNotEmpty()) {
                        SettingsGroupTitle("首页排行榜 · 小说热榜热搜榜")
                        rank.take(10).forEachIndexed { idx, b ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clickable { runSearch(b.title) },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FishColors.Blue,
                                        modifier = Modifier.width(24.dp),
                                    )
                                    Box(
                                        Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(FishColors.Blue.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (b.icon.isNotBlank()) {
                                            RemoteThumb(b.icon, Modifier.size(42.dp))
                                        } else {
                                            Icon(
                                                Icons.Rounded.MenuBook,
                                                contentDescription = null,
                                                tint = FishColors.Blue,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            b.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            listOfNotNull(
                                                b.author.ifBlank { null },
                                                b.hotLabel.ifBlank { b.score.ifBlank { null } },
                                            ).joinToString(" · "),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "热门推荐 ${NovelKit.HOT.size} 本 · 点击书名即可搜索并阅读",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 6.dp),
                    )
                    NovelKit.HOT.forEach { book ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clickable { runSearch(book.title) },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(FishColors.Blue.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = FishColors.Blue,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(book.title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${book.author} · ${book.genre} · 点击搜索",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (shelf.isEmpty()) {
                        EmptyLine("书架还是空的，点搜索找书")
                    } else {
                        Text(
                            "共 ${shelf.size} 本 · 长按可移出书架",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        )
                        shelf.forEach { saved ->
                            ShelfRow(
                                saved = saved,
                                badge = "读到 " + saved.chapterTitle.ifBlank { "第 ${saved.chapterIndex + 1} 章" },
                                onClick = { onOpen(saved.toHit()) },
                                onLongClick = {
                                    NovelStore.removeShelf(context, saved.url)
                                    shelf = NovelStore.shelf(context)
                                    Feedback.done(context)
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                2 -> {
                    if (history.isEmpty()) {
                        EmptyLine("还没有阅读记录")
                    } else {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "共 ${history.size} 条记录 · 长按可删除",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "清空",
                                fontSize = 11.sp,
                                color = FishColors.Blue,
                                modifier = Modifier.clickable {
                                    NovelStore.clearHistory(context)
                                    history = NovelStore.history(context)
                                },
                            )
                        }
                        history.forEach { saved ->
                            ShelfRow(
                                saved = saved,
                                badge = saved.chapterTitle.ifBlank { "第 ${saved.chapterIndex + 1} 章" },
                                onClick = { onOpen(saved.toHit()) },
                                onLongClick = {
                                    NovelStore.removeHistory(context, saved.url)
                                    history = NovelStore.history(context)
                                    Feedback.done(context)
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                else -> {
                    if (downloads.isEmpty()) {
                        EmptyLine("还没有下载过的小说")
                    } else {
                        Text(
                            "共 ${downloads.size} 本下载 · 文件在应用目录 novel/ 下",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                        )
                        downloads.forEach { d ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .combinedClickable(
                                        onClick = {
                                            val f = File(d.path)
                                            Toast.makeText(
                                                context,
                                                if (f.isFile) "已下载：${f.name}" else "文件已不在了",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        onLongClick = {
                                            NovelStore.removeDownload(context, d.url)
                                            downloads = NovelStore.downloads(context)
                                            Feedback.done(context)
                                        },
                                    ),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = FishColors.Green,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(d.title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${d.done}/${d.total} 章 · ${d.path.substringAfterLast('/')}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLine(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Rounded.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * 搜索结果卡片：按 legado-E item_search 的信息层级复刻——
 * 封面 → 书名 + 来源数徽章 → 作者 → 分类标签 → 最新章节 → 简介，点击进详情。
 */
@Composable
private fun HitRow(hit: NovelKit.Hit, inShelf: Boolean, onClick: () -> Unit) {
    val originCount = remember(hit.sources) {
        hit.sources.split(" / ").filter { it.isNotBlank() }.distinct().size.coerceAtLeast(1)
    }
    val kinds = remember(hit.kind) {
        hit.kind.split(Regex("[,，/·\\s]+")).filter { it.isNotBlank() }.take(3)
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(10.dp)) {
            CoverBox(hit.cover, 72.dp, 100.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (inShelf) {
                        Box(
                            Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF43A047))
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        hit.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = FishColors.Blue.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            "${originCount}源",
                            fontSize = 10.sp,
                            color = FishColors.Blue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "作者：${hit.author.ifBlank { "佚名" }}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (kinds.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        kinds.forEach { k ->
                            Surface(
                                color = FishColors.Green.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    k,
                                    fontSize = 10.sp,
                                    color = FishColors.Green,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                if (hit.lastChapter.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "最新：${hit.lastChapter}",
                        fontSize = 11.sp,
                        color = FishColors.Blue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (hit.desc.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        hit.desc,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfRow(
    saved: NovelStore.Saved,
    badge: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverBox(saved.cover, 48.dp, 64.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    saved.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${saved.author.ifBlank { "佚名" }} · ${saved.source}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(badge, fontSize = 11.sp, color = FishColors.Blue, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun CoverBox(url: String, w: Dp, h: Dp) {
    Box(
        Modifier
            .size(w, h)
            .clip(RoundedCornerShape(10.dp))
            .background(FishColors.Blue.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNotBlank()) {
            RemoteThumb(url, Modifier.size(w, h))
        } else {
            Icon(
                Icons.Rounded.MenuBook,
                contentDescription = null,
                tint = FishColors.Blue.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun NovelStore.Saved.toHit() = NovelKit.Hit(
    title = title,
    author = author,
    cover = cover,
    desc = "",
    source = source,
    url = url,
    sourceKey = sourceKey,
)

// ---------------------------------------------------------------------------
// 详情页
// ---------------------------------------------------------------------------

@Composable
private fun NovelDetail(
    hit: NovelKit.Hit,
    onBack: () -> Unit,
    onRead: (List<NovelKit.Chapter>, Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var chapters by remember(hit.url) { mutableStateOf<List<NovelKit.Chapter>>(emptyList()) }
    var loading by remember(hit.url) { mutableStateOf(true) }
    var expandAll by remember(hit.url) { mutableStateOf(false) }
    var downloading by remember(hit.url) { mutableStateOf(false) }
    var onShelf by remember(hit.url) { mutableStateOf(NovelStore.isOnShelf(context, hit.url)) }
    val saved = remember(hit.url) {
        (NovelStore.shelf(context) + NovelStore.history(context)).firstOrNull { it.url == hit.url }
    }

    LaunchedEffect(hit.url) {
        loading = true
        chapters = withContext(Dispatchers.IO) { NovelKit.chapters(hit, context) }
        loading = false
    }

    fun downloadAll() {
        if (chapters.isEmpty() || downloading) return
        downloading = true
        scope.launch {
            val path = withContext(Dispatchers.IO) {
                val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "novel")
                dir.mkdirs()
                val target = File(dir, safeName(hit.title) + ".txt")
                val sb = StringBuilder()
                sb.append("《").append(hit.title).append("》\n").append(hit.author).append("\n")
                chapters.forEach { ch ->
                    sb.append("\n\n").append(ch.title).append("\n\n")
                    sb.append(NovelKit.content(context, hit, ch))
                }
                target.writeText(sb.toString())
                NovelStore.putDownload(
                    context,
                    NovelStore.Download(
                        hit.title, hit.source, hit.url, target.absolutePath,
                        chapters.size, chapters.size, System.currentTimeMillis(),
                    ),
                )
                target.absolutePath
            }
            downloading = false
            Toast.makeText(context, "已保存：$path", Toast.LENGTH_LONG).show()
            Feedback.done(context)
        }
    }

    SettingsPage(hit.title, "书籍详情", onBack) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(14.dp)) {
                CoverBox(hit.cover, 82.dp, 110.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        hit.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        hit.author.ifBlank { "佚名" },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("来源：${hit.source}", fontSize = 12.sp, color = FishColors.Blue)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (loading) "正在拉取目录…" else "共 ${chapters.size} 章",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    ActionPill(
                        text = if (onShelf) "已在书架" else "加入书架",
                        icon = if (onShelf) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        tint = FishColors.Orange,
                    ) {
                        if (onShelf) {
                            NovelStore.removeShelf(context, hit.url)
                            onShelf = false
                        } else {
                            NovelStore.addShelf(
                                context,
                                NovelStore.Saved(
                                    hit.title, hit.author, hit.source, hit.url, hit.cover,
                                    saved?.chapterIndex ?: 0, saved?.chapterTitle.orEmpty(),
                                    sourceKey = hit.sourceKey,
                                ),
                            )
                            onShelf = true
                            Feedback.done(context)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                text = if ((saved?.chapterIndex ?: 0) > 0) "继续阅读 · 第 ${saved!!.chapterIndex + 1} 章" else "开始阅读",
                enabled = chapters.isNotEmpty(),
                onClick = {
                    if (chapters.isNotEmpty()) {
                        onRead(chapters, (saved?.chapterIndex ?: 0).coerceIn(0, chapters.lastIndex))
                    }
                },
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = if (downloading) "下载中…" else "下载 txt",
                enabled = chapters.isNotEmpty() && !downloading,
                filled = false,
                onClick = { downloadAll() },
                modifier = Modifier.weight(1f),
            )
        }

        SettingsGroupTitle("简介")
        SettingsGroup {
            Text(
                hit.desc.ifBlank {
                    "本书来自内置多源搜索，章节完整、正文干净。点击「开始阅读」即可进入阅读页；" +
                        "阅读页支持目录、听书、自动阅读、字体、护眼、翻页与背景设置。"
                },
                fontSize = 12.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }

        SettingsGroupTitle("目录")
        when {
            loading -> Row(
                Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(
                    color = FishColors.Blue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            }

            chapters.isEmpty() -> Text(
                "目录暂时拉不到，换个书源或稍后再试",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )

            else -> SettingsGroup {
                val shown = if (expandAll) chapters else chapters.take(30)
                Column(Modifier.padding(vertical = 4.dp)) {
                    shown.forEachIndexed { index, ch ->
                        Text(
                            ch.title,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRead(chapters, index) }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        if (expandAll) "收起目录" else "展开全部 ${chapters.size} 章",
                        fontSize = 12.sp,
                        color = FishColors.Blue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandAll = !expandAll }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

private fun safeName(raw: String): String =
    raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(60).ifBlank { "novel" }

@Composable
private fun ActionPill(text: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        contentColor = tint,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean,
    filled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = when {
            !filled -> MaterialTheme.colorScheme.surfaceVariant
            enabled -> FishColors.Blue
            else -> FishColors.Blue.copy(alpha = 0.4f)
        },
        contentColor = if (filled && enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
            Text(
                text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
