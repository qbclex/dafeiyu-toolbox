package com.dafeiyu.toolsapp.feature.media.girl

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RandomGirlScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(pageCount = { 200 })
    val urls = remember { HashMap<Int, String>() }
    var status by remember { mutableStateOf("") }

    Scaffold(topBar = { TopAppBar(title = { Text(GirlKit.TITLE) }) }) { inner ->
        Box(Modifier.padding(inner).fillMaxSize().background(Color.Black)) {
            VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                GirlPage(page = page, onUrl = { urls[page] = it })
            }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(GirlKit.LABEL, color = Color.White, style = MaterialTheme.typography.labelSmall)
                Button(onClick = {
                    val page = pager.currentPage
                    val url = urls[page] ?: return@Button
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext false
                            ImageIo.saveImage(
                                context,
                                GirlKit.fileName(System.currentTimeMillis()),
                                "image/jpeg",
                                bytes,
                            ) != null
                        }
                        status = if (saved) "已保存到 Download/大肥鱼" else GirlKit.SAVE_PERMISSION
                    }
                }) { Text(GirlKit.SAVE) }
            }
            if (status.isNotBlank()) {
                Text(
                    status,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun GirlPage(page: Int, onUrl: (String) -> Unit) {
    val state by produceState<Pair<Bitmap?, String>?>(initialValue = null, key1 = page) {
        value = withContext(Dispatchers.IO) {
            val raw = MediaNet.getBytes(GirlKit.API + "?type=json&_t=" + System.nanoTime()).getOrNull()
                ?: return@withContext null
            val body = raw.toString(Charsets.UTF_8)
            val url = GirlKit.parseUrl(body)
            if (url != null) {
                val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext null
                (BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) to url
            } else {
                (BitmapFactory.decodeByteArray(raw, 0, raw.size)) to ""
            }
        }
    }
    val result = state
    if (result == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }
    val (bitmap, url) = result
    if (url.isNotBlank()) onUrl(url)
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(GirlKit.FAIL, color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
    }
}
