package com.dafeiyu.toolsapp.feature.media.wechat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WechatAlbumScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun save(url: String, index: Int) {
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                val bytes = MediaNet.getBytes(url, headers = mapOf("Referer" to "https://mp.weixin.qq.com/")).getOrNull()
                    ?: return@withContext false
                ImageIo.saveImage(context, WechatKit.fileName(index), "image/jpeg", bytes) != null
            }
            status = if (saved) "已保存第 ${index + 1} 张，共 ${images.size} 张" else WechatKit.SAVE_PERMISSION
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(WechatKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(WechatKit.HINT) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    enabled = !loading && link.isNotBlank(),
                    onClick = {
                        loading = true
                        status = ""
                        images = emptyList()
                        msg = WechatKit.extractMsg(link)
                        scope.launch {
                            val html = withContext(Dispatchers.IO) {
                                NewsNet.get(WechatKit.normalize(link), userAgent = NewsNet.UA_MOBILE).getOrNull()
                            }
                            loading = false
                            if (html == null) {
                                status = "解析失败：服务器连接失败"
                            } else {
                                images = WechatKit.imageUrls(html)
                                if (images.isEmpty()) status = WechatKit.EMPTY
                            }
                        }
                    },
                ) { Text(WechatKit.PARSE) }
                if (images.isNotEmpty()) {
                    Button(onClick = { images.forEachIndexed { i, url -> save(url, i) } }) { Text(WechatKit.SAVE_ALL) }
                }
            }
            if (msg.isNotBlank()) {
                Text("msg=$msg", style = MaterialTheme.typography.labelSmall)
            }
            if (images.isNotEmpty()) {
                Text("共 ${images.size} 张 · 点击图片保存", style = MaterialTheme.typography.bodySmall)
                for (pair in images.withIndex().chunked(2)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (entry in pair) {
                            val url = entry.value
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(Color(0xFF1B1B1B))
                                    .clickable { save(url, entry.index) },
                                contentAlignment = Alignment.Center,
                            ) {
                                AlbumThumb(url)
                            }
                        }
                    }
                }
            }
            if (loading) {
                Text("正在解析…", style = MaterialTheme.typography.bodySmall)
            }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun AlbumThumb(url: String) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = url) {
        value = withContext(Dispatchers.IO) {
            MediaNet.getBytes(url, headers = mapOf("Referer" to "https://mp.weixin.qq.com/")).getOrNull()
                ?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
    } else {
        Text("加载中", color = Color.Gray, style = MaterialTheme.typography.labelSmall)
    }
}
