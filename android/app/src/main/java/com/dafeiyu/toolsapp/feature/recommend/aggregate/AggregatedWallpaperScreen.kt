package com.dafeiyu.toolsapp.feature.recommend.aggregate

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.ImageViewerDialog
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** 瀑布流里的一张图：图片地址 + 来源名，来源用来在小卡上打角标。 */
private data class Pic(val url: String, val source: String)

/**
 * 壁纸：所有来源合成一个工具。
 *
 * 顶部一排来源胶囊（含「全部」），底部两列瀑布流。
 * 「全部」不是列表页——并发从多个来源各取几张，按轮次交错混排，
 * 一屏里就能看到不同来源的壁纸，这才是「聚合」该有的样子。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregatedWallpaperScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceKey by remember { mutableStateOf("all") }
    var pics by remember { mutableStateOf<List<Pic>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(1) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }
    val ratios = remember { mutableStateMapOf<String, Float>() }
    val saved = remember { mutableStateMapOf<String, Boolean>() }

    val sources = AggregateKit.WALL_SOURCES

    suspend fun fetchPage(source: AggregateKit.Source, pageNo: Int, want: Int): List<String> =
        withContext(Dispatchers.IO) {
            if (AggregateKit.isTimeline(source)) {
                AggregateKit.timelineImages(source, want)
            } else {
                NewsNet.get(AggregateKit.wallUrl(source, pageNo))
                    .getOrNull()?.let { AggregateKit.parseImages(it) }?.take(want).orEmpty()
            }
        }

    suspend fun loadAll(pageNo: Int): List<Pic> = coroutineScope {
        val picked = sources.filter {
            // 全部模式下优先视觉差异大的几个来源，别一屏全是同一种风格
            it.key in setOf(
                "tl:wallhaven", "tl:bing", "tl:nasa", "tl:abyss",
                "wallspic", "pexels",
            )
        }.ifEmpty { sources.take(6) }
        // 每源少拿几张、总时长兜个底：首屏要快，翻页时再补
        val lists = picked.map { source ->
            async(Dispatchers.IO) {
                val got = withTimeoutOrNull(9_000) { fetchPage(source, pageNo, 5) } ?: emptyList()
                got.map { Pic(it, source.title) }
            }
        }.awaitAll()
        // 轮次交错：每个来源的第 1 张、再第 2 张……
        val out = ArrayList<Pic>()
        var i = 0
        while (true) {
            var added = false
            for (list in lists) {
                if (i < list.size) {
                    out.add(list[i])
                    added = true
                }
            }
            if (!added) break
            i++
        }
        out
    }

    LaunchedEffect(sourceKey, reload) {
        loading = true
        error = ""
        pics = emptyList()
        page = 1
        val result = runCatching {
            if (sourceKey == "all") {
                loadAll(1)
            } else {
                val source = sources.firstOrNull { it.key == sourceKey } ?: sources.first()
                fetchPage(source, 1, 30).map { Pic(it, source.title) }
            }
        }
        loading = false
        result.onSuccess { pics = it.distinctBy { p -> p.url } }
            .onFailure { error = AggregateKit.CONNECT_FAIL }
    }

    fun loadMore() {
        if (loadingMore || loading) return
        scope.launch {
            loadingMore = true
            val nextPage = page + 1
            val more = runCatching {
                if (sourceKey == "all") {
                    loadAll(nextPage)
                } else {
                    val source = sources.firstOrNull { it.key == sourceKey } ?: sources.first()
                    fetchPage(source, nextPage, 30).map { Pic(it, source.title) }
                }
            }.getOrDefault(emptyList())
            loadingMore = false
            page = nextPage
            if (more.isEmpty()) status = "这一来源暂时没有更多了"
            val merged = (pics + more).distinctBy { it.url }
            pics = merged
        }
    }

    fun save(url: String) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext false
                ImageIo.saveImage(context, "wallpaper_${System.currentTimeMillis()}.jpg", "image/jpeg", bytes) != null
            }
            saved[url] = ok
            status = if (ok) AggregateKit.SAVE_DONE else AggregateKit.CONNECT_FAIL
        }
    }

    BackHandler(enabled = viewerUrl != null) { viewerUrl = null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AggregateKit.WALL_TITLE) },
                actions = {
                    IconButton(onClick = { reload++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = sourceKey == "all",
                    onClick = { sourceKey = "all" },
                    label = { Text("全部来源") },
                )
                sources.forEach { source ->
                    FilterChip(
                        selected = sourceKey == source.key,
                        onClick = { sourceKey = source.key },
                        label = { Text(source.title, fontSize = 12.sp) },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (sourceKey == "all") "${sources.size} 个来源 · 混排" else
                        (sources.firstOrNull { it.key == sourceKey }?.subtitle ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (status.isNotBlank()) {
                    Text(
                        status,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
            if (loading) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(1.35f, 1.0f).forEach { ratio ->
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(0.66f / ratio)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator(Modifier.width(20.dp).height(20.dp), strokeWidth = 2.dp) }
                    }
                }
            }
            if (error.isNotBlank() && !loading) {
                Column(Modifier.padding(16.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { reload++ }) { Text("重试") }
                }
            }
            if (!loading && error.isBlank() && pics.isEmpty()) {
                Text(AggregateKit.EMPTY, Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            }
            if (pics.isNotEmpty()) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 24.dp),
                    verticalItemSpacing = 8.dp,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(pics, key = { it.url }) { pic ->
                        val ratio = ratios[pic.url] ?: 0.70f
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio.coerceIn(0.45f, 1.6f))
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewerUrl = pic.url },
                        ) {
                            RemoteThumb(
                                pic.url,
                                Modifier.fillMaxSize(),
                                onAspect = { r -> if (r > 0f) ratios[pic.url] = r },
                            )
                            // 底部渐变 + 来源角标 + 保存
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f)),
                                        ),
                                    )
                                    .padding(start = 9.dp, end = 6.dp, top = 16.dp, bottom = 6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        pic.source,
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        Icons.Rounded.BookmarkAdd,
                                        contentDescription = "保存",
                                        tint = if (saved[pic.url] == true) Color(0xFF8CE99A) else Color.White,
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height(20.dp)
                                            .clickable { save(pic.url) },
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (loadingMore) {
                                CircularProgressIndicator(Modifier.width(22.dp).height(22.dp), strokeWidth = 2.dp)
                            } else {
                                OutlinedButton(onClick = { loadMore() }) { Text("加载更多") }
                            }
                        }
                    }
                }
            }
        }
    }
    viewerUrl?.let { ImageViewerDialog(it) { viewerUrl = null } }
}
