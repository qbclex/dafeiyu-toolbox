package com.dafeiyu.toolsapp.feature.recommend.hachimi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HachimiScreen() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var keyword by remember { mutableStateOf("") }
    var songs by remember { mutableStateOf<List<HachimiKit.Song>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var queryVersion by remember { mutableStateOf(0) }

    LaunchedEffect(tab, queryVersion) {
        loading = true
        error = null
        val target: String? = if (tab == 3) HachimiKit.searchUrl(keyword, 1) else if (tab == 1) HachimiKit.featuredUrl() else HachimiKit.recentUrl(tab * 2 + 1)
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(target.orEmpty()) }
        result.onSuccess { songs = HachimiKit.parse(String(it, Charsets.UTF_8)).ifEmpty { emptyList() } }
            .onFailure { songs = emptyList(); error = HachimiKit.FAIL }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(HachimiKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(HachimiKit.TABS.size) { index ->
                FilterChip(
                    selected = tab == index,
                    onClick = { tab = index },
                    label = { Text(HachimiKit.TABS[index]) },
                )
            }
        }
        if (tab == 3) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text(HachimiKit.SEARCH_HINT) },
                )
                TextButton(onClick = { queryVersion += 1 }) { Text("搜索") }
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                songs.isEmpty() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: HachimiKit.EMPTY)
                    TextButton(onClick = { queryVersion += 1 }) { Text("重试") }
                }
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(songs, key = { it.id }) { song ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RemoteThumb(
                                song.cover,
                                Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(song.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                if (song.artist.isNotBlank()) {
                                    Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            TextButton(onClick = {
                                val url = song.audio.ifBlank { HachimiKit.detailUrl(song.id) }
                                openLink(context, url)
                            }) { Text("播放") }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
    }
}
