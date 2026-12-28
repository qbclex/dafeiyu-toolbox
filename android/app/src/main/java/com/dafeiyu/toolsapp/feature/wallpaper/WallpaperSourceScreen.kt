package com.dafeiyu.toolsapp.feature.wallpaper

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WallpaperSourceScreen(route: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val site = remember(route) { WallpaperKit.siteFor(route) }
    var tab by remember { mutableStateOf(0) }
    var page by remember { mutableStateOf(1) }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(route, tab, reload) {
        loading = true
        error = ""
        images = emptyList()
        page = 1
        val result = withContext(Dispatchers.IO) { NewsNet.get(WallpaperKit.pageUrl(site, 1)) }
        loading = false
        result.onSuccess { images = WallpaperKit.parse(it) }
            .onFailure { error = WallpaperKit.CONNECT_FAIL }
    }

    suspend fun loadMore() {
        if (loadingMore) return
        loadingMore = true
        val next = page + 1
        val result = withContext(Dispatchers.IO) { NewsNet.get(WallpaperKit.pageUrl(site, next)) }
        result.onSuccess { body ->
            val more = WallpaperKit.parse(body)
            if (more.isEmpty()) {
                status = WallpaperKit.EMPTY
            } else {
                images = images + more
                page = next
            }
        }
        loadingMore = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(site.title) },
                actions = {
                    TextButton(onClick = { openLink(context, WallpaperKit.sourceOf(site).site) }) { Text(WallpaperKit.OPEN_SITE) }
                    TextButton(onClick = { reload += 1 }) { Text(WallpaperKit.REFRESH) }
                },
            )
        },
    ) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        if (site.tabs.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                site.tabs.forEachIndexed { index, label ->
                    FilterChip(selected = tab == index, onClick = { tab = index }, label = { Text(label) })
                }
            }
        }
        if (status.isNotBlank()) {
            Text(status, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        when {
            loading -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            error.isNotBlank() -> Column(Modifier.padding(16.dp)) {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reload += 1 }) { Text(WallpaperKit.RETRY) }
            }
            images.isEmpty() -> Text(WallpaperKit.EMPTY, Modifier.padding(16.dp))
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().padding(bottom = 8.dp),
                contentPadding = PaddingValues(8.dp),
            ) {
                itemsIndexed(images) { index, url ->
                    Column(Modifier.padding(3.dp)) {
                        RemoteThumb(url, Modifier.fillMaxWidth().height(130.dp).clickable { openLink(context, url) })
                        Text(
                            WallpaperKit.SAVE,
                            Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext false
                                        ImageIo.saveImage(context, WallpaperKit.fileName(index), "image/jpeg", bytes) != null
                                    }
                                    status = if (ok) WallpaperKit.SAVE_DONE else WallpaperKit.CONNECT_FAIL
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        if (loadingMore) CircularProgressIndicator(Modifier.size(24.dp))
                        else TextButton(onClick = { scope.launch { loadMore() } }) { Text(WallpaperKit.LOAD_MORE) }
                    }
                }
            }
        }
    }
    }
}
