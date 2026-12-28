package com.dafeiyu.toolsapp.feature.media.bing

import androidx.activity.compose.BackHandler

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import com.dafeiyu.toolsapp.feature.tools.media.PreviewImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BingWallpaperScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var images by remember { mutableStateOf<List<BingKit.BingImage>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<BingKit.BingImage?>(null) }
    BackHandler(enabled = selected != null) { selected = null }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(tab, reload) {
        loading = true
        error = ""
        val result = withContext(Dispatchers.IO) { NewsNet.get(BingKit.API) }
        loading = false
        result.onSuccess { images = BingKit.parse(it) }
            .onFailure { error = BingKit.CONNECT_FAIL }
    }

    LaunchedEffect(selected) {
        val image = selected ?: return@LaunchedEffect
        preview = null
        val bytes = withContext(Dispatchers.IO) {
            MediaNet.getBytes(BingKit.fullUrl(image, tab == 0)).getOrNull()
                ?: MediaNet.getBytes(BingKit.BASE + image.url).getOrNull()
        }
        preview = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(BingKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BingKit.TABS.forEachIndexed { i, label ->
                    FilterChip(selected = i == tab, onClick = { tab = i }, label = { Text(label) })
                }
            }
            if (loading) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            }
            if (error.isNotBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = { reload++ }) { Text("重试") }
            }
            if (!loading && error.isBlank() && images.isEmpty()) {
                Text(BingKit.EMPTY, style = MaterialTheme.typography.bodySmall)
            }
            for (image in images) {
                Card(Modifier.fillMaxWidth().clickable { selected = image }) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BingThumb(image)
                        Column(Modifier.weight(1f)) {
                            Text(image.title.ifBlank { image.date }, style = MaterialTheme.typography.titleSmall)
                            Text(image.copyright, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            OutlinedButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BingKit.GALLERY))) }
            }) { Text(BingKit.GALLERY_LABEL) }
            if (selected != null) {
                Text(BingKit.TABS[tab] + " · " + (selected?.date ?: ""), style = MaterialTheme.typography.bodySmall)
                PreviewImage(preview, "加载中…")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(enabled = preview != null, onClick = {
                        val image = selected ?: return@Button
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                val bytes = MediaNet.getBytes(BingKit.fullUrl(image, tab == 0)).getOrNull()
                                    ?: return@withContext false
                                ImageIo.saveImage(
                                    context,
                                    BingKit.fileName(image.date, tab == 0),
                                    "image/jpeg",
                                    bytes,
                                ) != null
                            }
                            status = if (saved) "已保存到 Download/大肥鱼" else BingKit.SAVE_PERMISSION
                        }
                    }) { Text(BingKit.SAVE) }
                    OutlinedButton(onClick = {
                        val image = selected ?: return@OutlinedButton
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BingKit.fullUrl(image, tab == 0)))) }
                    }) { Text(BingKit.OPEN) }
                }
            }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun BingThumb(image: BingKit.BingImage) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = image.urlBase) {
        value = withContext(Dispatchers.IO) {
            MediaNet.getBytes(BingKit.thumbnailUrl(image)).getOrNull()
                ?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        }
    }
    Box(Modifier.size(96.dp, 64.dp)) {
        val bmp = bitmap
        if (bmp != null) {
            Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(64.dp))
        } else {
            CircularProgressIndicator(Modifier.size(20.dp))
        }
    }
}
