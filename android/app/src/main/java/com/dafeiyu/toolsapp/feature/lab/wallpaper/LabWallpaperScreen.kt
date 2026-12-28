package com.dafeiyu.toolsapp.feature.lab.wallpaper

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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.ImageViewerDialog
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabWallpaperScreen(route: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val site = remember(route) { LabWallpaperKit.siteFor(route) }
    var tab by remember { mutableStateOf(site.tabs.firstOrNull() ?: "") }
    var page by remember { mutableStateOf(1) }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tab, reload) {
        if (!site.verified) return@LaunchedEffect
        loading = true
        error = ""
        images = emptyList()
        page = 1
        val result = withContext(Dispatchers.IO) { NewsNet.get(LabWallpaperKit.pageUrl(site, tab, 1)) }
        loading = false
        result.onSuccess { body ->
            val parsed = LabWallpaperKit.parse(body)
            if (parsed.isEmpty()) error = LabWallpaperKit.EMPTY else images = parsed
        }.onFailure { error = LabWallpaperKit.FAIL }
    }

    suspend fun loadMore() {
        if (loadingMore || !site.verified) return
        loadingMore = true
        val next = page + 1
        val result = withContext(Dispatchers.IO) { NewsNet.get(LabWallpaperKit.pageUrl(site, tab, next)) }
        loadingMore = false
        result.onSuccess { body ->
            val more = LabWallpaperKit.parse(body)
            if (more.isEmpty()) {
                status = LabWallpaperKit.EMPTY
            } else {
                images = images + more
                page = next
            }
        }.onFailure { error = LabWallpaperKit.FAIL }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(site.title) },
            actions = {
                if (site.verified) TextButton(onClick = { reload++ }) { Text(LabWallpaperKit.REFRESH) }
            },
        )
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            if (!site.verified) {
                Card(Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(site.desc, style = MaterialTheme.typography.titleSmall)
                        Text(
                            LabWallpaperKit.VERIFY_NOTICE,
                            Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                return@Column
            }
            if (site.tabs.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
                ) {
                    site.tabs.forEach { name ->
                        FilterChip(
                            selected = tab == name,
                            onClick = { tab = name },
                            label = { Text(name) },
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
            }
            if (status.isNotBlank()) {
                Text(status, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            when {
                loading -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                }
                error.isNotBlank() -> Column(Modifier.padding(16.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload++ }) { Text(LabWallpaperKit.RETRY) }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                ) {
                    items(images) { url ->
                        Column(Modifier.padding(3.dp)) {
                            RemoteThumb(url, Modifier.fillMaxWidth().height(130.dp).clickable { viewerUrl = url })
                            Text(
                                LabWallpaperKit.SAVE,
                                Modifier.fillMaxWidth().clickable {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext false
                                            ImageIo.saveImage(context, "lab_wall_${System.currentTimeMillis()}.jpg", "image/jpeg", bytes) != null
                                        }
                                        status = if (ok) LabWallpaperKit.SAVE_DONE else LabWallpaperKit.FAIL
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    item {
                        TextButton(
                            onClick = { scope.launch { loadMore() } },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(LabWallpaperKit.LOAD_MORE) }
                    }
                }
            }
        }
    }
    viewerUrl?.let { ImageViewerDialog(it) { viewerUrl = null } }
}
