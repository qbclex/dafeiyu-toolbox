package com.dafeiyu.toolsapp.feature.recommend.sticker

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
fun StickerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // 首屏直接展示内置示例图集，资源站结果稍后替换，避免进来先等几秒
    var images by remember { mutableStateOf<List<String>>(com.dafeiyu.toolsapp.feature.news.OfflineContent.PICTURES) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reload) {
        error = ""
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(StickerKit.SITE, readTimeoutMs = 3_000)
        }
        val parsed = result.getOrNull()?.let(StickerKit::parseStickers).orEmpty()
        if (parsed.isNotEmpty()) images = parsed
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(StickerKit.TITLE) }, actions = {
            TextButton(onClick = { openLink(context, StickerKit.SITE) }) { Text("打开资源站") }
        })
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(StickerKit.ALBUM_TITLE, style = MaterialTheme.typography.titleSmall)
                Text(StickerKit.ALBUM_SUB, style = MaterialTheme.typography.bodySmall)
            }
            if (status.isNotBlank()) Text(status, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            if (loading) Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            if (error.isNotBlank()) {
                Column(Modifier.padding(16.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { reload++ }) { Text("重试") }
                }
            }
            if (!loading && error.isBlank() && images.isEmpty()) Text(StickerKit.EMPTY, Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
                items(images) { url ->
                    Column(Modifier.padding(3.dp)) {
                        RemoteThumb(url, Modifier.fillMaxWidth().height(84.dp).clickable { viewerUrl = url })
                        Text(StickerKit.SAVE, Modifier.clickable {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext false
                                    val mime = if (url.endsWith(".gif")) "image/gif" else "image/png"
                                    ImageIo.saveImage(context, StickerKit.fileName(0), mime, bytes) != null
                                }
                                status = if (ok) StickerKit.SAVE_DONE else StickerKit.CONNECT_FAIL
                            }
                        }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    viewerUrl?.let { ImageViewerDialog(it) { viewerUrl = null } }
}
