package com.dafeiyu.toolsapp.feature.recommend.wallpaper

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.aggregate.AggregateKit
import com.dafeiyu.toolsapp.feature.recommend.ui.ImageViewerDialog
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaFeiYuWallpaperScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var channel by remember { mutableIntStateOf(0) }
    var sort by remember { mutableIntStateOf(0) }
    var walls by remember { mutableStateOf<List<DaFeiYuWallpaperKit.Wall>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(channel, sort, reload) {
        loading = true
        error = ""
        val result: Result<List<DaFeiYuWallpaperKit.Wall>> = withContext(Dispatchers.IO) {
            val primary = DaFeiYuWallpaperKit.parse(
                NewsNet.get(DaFeiYuWallpaperKit.listUrl(channel, sort)).getOrDefault(""),
            )
            if (primary.isNotEmpty()) return@withContext Result.success(primary)
            // 社区接口返回 401（需登录态），回退到拾光图库公开接口
            val provider = when {
                channel == 0 -> AggregateKit.Source("tl:portrait", "人像摄影", "", "")
                sort == 1 -> AggregateKit.Source("tl:wallhaven", "Wallhaven", "", "")
                else -> AggregateKit.Source("tl:timeline", "拾光精选", "", "")
            }
            var urls = AggregateKit.timelineImages(provider, portrait = if (channel == 0) true else null)
            if (urls.isEmpty()) urls = AggregateKit.timelineImages(provider)
            if (urls.isEmpty()) Result.failure(IllegalStateException("empty"))
            else Result.success(urls.map { DaFeiYuWallpaperKit.Wall(it, "", it, it) })
        }
        loading = false
        result.onSuccess { walls = it }
            .onFailure { error = DaFeiYuWallpaperKit.CONNECT_FAIL }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(DaFeiYuWallpaperKit.TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DaFeiYuWallpaperKit.CHANNELS.forEachIndexed { i, label ->
                    FilterChip(selected = i == channel, onClick = { channel = i }, label = { Text(label) })
                }
                DaFeiYuWallpaperKit.SORTS.forEachIndexed { i, label ->
                    FilterChip(selected = i == sort, onClick = { sort = i }, label = { Text(label) })
                }
            }
            if (loading) Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            if (error.isNotBlank()) {
                Column(Modifier.padding(16.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { reload++ }) { Text("重试") }
                }
            }
            if (!loading && error.isBlank() && walls.isEmpty()) Text(DaFeiYuWallpaperKit.EMPTY, Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            if (status.isNotBlank()) Text(status, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                items(walls) { wall ->
                    Column(Modifier.padding(4.dp)) {
                        RemoteThumb(wall.thumb.ifBlank { wall.full }, Modifier.fillMaxWidth().height(220.dp).clickable { viewerUrl = wall.full })
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(wall.title.ifBlank { "壁纸" }, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Text("保存", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        val bytes = MediaNet.getBytes(wall.full).getOrNull() ?: return@withContext false
                                        ImageIo.saveImage(context, DaFeiYuWallpaperKit.fileName(wall), "image/jpeg", bytes) != null
                                    }
                                    status = if (ok) DaFeiYuWallpaperKit.SAVE_DONE else DaFeiYuWallpaperKit.CONNECT_FAIL
                                }
                            })
                        }
                    }
                }
            }
        }
    }
    viewerUrl?.let { ImageViewerDialog(it) { viewerUrl = null } }
}
