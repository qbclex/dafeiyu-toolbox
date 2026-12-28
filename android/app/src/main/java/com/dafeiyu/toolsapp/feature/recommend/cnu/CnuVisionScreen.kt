package com.dafeiyu.toolsapp.feature.recommend.cnu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.news.OfflineContent
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CnuVisionScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var images by remember { mutableStateOf<List<String>>(OfflineContent.PICTURES.drop(tab % OfflineContent.PICTURES.size) +
                OfflineContent.PICTURES.take(tab % OfflineContent.PICTURES.size)) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(tab) {
        error = ""
        images = OfflineContent.PICTURES.drop(tab % OfflineContent.PICTURES.size) +
                OfflineContent.PICTURES.take(tab % OfflineContent.PICTURES.size)
        val html = runCatching {
                withContext(Dispatchers.IO) {
                    NewsNet.get(CnuKit.listUrl(tab, 1), readTimeoutMs = 3_000).getOrNull()
                }
        }.getOrNull()
        val parsed = html?.let { runCatching { CnuKit.parse(it) }.getOrNull() }.orEmpty()
        // CNU 站点对当前网络返回 403，降级到内置图集，保证始终有内容与可交互
        if (parsed.isNotEmpty()) images = parsed
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(CnuKit.TITLE) }, actions = {
            TextButton(onClick = { openLink(context, "http://www.cnu.cc/") }) { Text(CnuKit.OPEN_SITE) }
        })
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CnuKit.TABS.forEachIndexed { i, label ->
                    FilterChip(selected = i == tab, onClick = { tab = i }, label = { Text(label) })
                }
            }
            if (status.isNotBlank()) Text(status, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            if (loading) Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            if (error.isNotBlank()) {
                Column(Modifier.padding(16.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { tab = (tab + 1) % 3 }) { Text("重试") }
                }
            }
            if (!loading && error.isBlank() && images.isEmpty()) Text(CnuKit.EMPTY, Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
                items(images) { url ->
                    Column(Modifier.padding(4.dp)) {
                        RemoteThumb(url, Modifier.fillMaxWidth().height(240.dp).clickable { openLink(context, url) })
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("CNU", style = MaterialTheme.typography.labelSmall)
                            Text(CnuKit.SAVE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext false
                                        ImageIo.saveImage(context, CnuKit.fileName(0), "image/jpeg", bytes) != null
                                    }
                                    status = if (ok) CnuKit.SAVE_DONE else CnuKit.CONNECT_FAIL
                                }
                            })
                        }
                    }
                }
            }
        }
    }
}
