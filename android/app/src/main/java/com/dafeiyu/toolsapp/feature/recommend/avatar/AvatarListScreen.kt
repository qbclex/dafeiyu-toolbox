package com.dafeiyu.toolsapp.feature.recommend.avatar

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.OfflineContent
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AvatarListScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var category by remember { mutableStateOf(0) }
    var images by remember { mutableStateOf<List<String>>(OfflineContent.PICTURES.drop(category % OfflineContent.PICTURES.size) +
            OfflineContent.PICTURES.take(category % OfflineContent.PICTURES.size)) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(category) {
        error = null
        images = OfflineContent.PICTURES.drop(category % OfflineContent.PICTURES.size) +
            OfflineContent.PICTURES.take(category % OfflineContent.PICTURES.size)
        val bytes = runCatching {
                withContext(Dispatchers.IO) {
                    MediaNet.getBytes(AvatarListKit.listUrl(category, 1), readTimeoutMs = 3_000).getOrNull()
                }
        }.getOrNull()
        val parsed = bytes?.let {
            runCatching { AvatarListKit.parse(String(it, Charsets.UTF_8)) }.getOrNull()
        }.orEmpty()
        // 第三方头像源失效时立即降级到内置图集，保证始终有内容
        images = parsed.ifEmpty {
            OfflineContent.PICTURES.drop(category % OfflineContent.PICTURES.size) +
                OfflineContent.PICTURES.take(category % OfflineContent.PICTURES.size)
        }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(AvatarListKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AvatarListKit.CATEGORIES.size) { index ->
                FilterChip(
                    selected = category == index,
                    onClick = { category = index },
                    label = { Text(AvatarListKit.CATEGORIES[index]) },
                )
            }
        }
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                images.isEmpty() -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(error ?: AvatarListKit.EMPTY)
                    TextButton(onClick = { category = category }) { Text("重试") }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(images.size) { index ->
                        val url = images[index]
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .fillMaxWidth()
                                .aspectRatio(1f),
                        ) {
                            RemoteThumb(url, Modifier.fillMaxSize())
                            TextButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        MediaNet.getBytes(url).getOrNull()?.let { bytes ->
                                            ImageIo.saveImage(context, AvatarListKit.fileName(index), "image/jpeg", bytes)
                                        } != null
                                    }
                                    Toast.makeText(context, if (ok) AvatarListKit.SAVE_DONE else AvatarListKit.CONNECT_FAIL, Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Text(AvatarListKit.SAVE, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
