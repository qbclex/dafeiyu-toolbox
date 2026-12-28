package com.dafeiyu.toolsapp.feature.recommend.radio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RadioScreen() {
    val context = LocalContext.current
    var keyword by remember { mutableStateOf("") }
    var queryVersion by remember { mutableStateOf(0) }
    // 首屏直接展示内置示例电台，真实列表稍后替换，避免等慢接口
    var stations by remember { mutableStateOf<List<RadioKit.Station>>(RadioKit.offline()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    val favorites = remember { mutableStateListOf<String>() }
    var playingId by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(queryVersion) {
        error = null
        val url = if (keyword.isBlank()) RadioKit.topUrl() else RadioKit.searchUrl(keyword)
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(url, readTimeoutMs = 4_000) }
        val parsed = result.getOrNull()?.let { RadioKit.parse(String(it, Charsets.UTF_8)) }.orEmpty()
        if (parsed.isNotEmpty()) stations = parsed
    }

    DisposableEffect(Unit) {
        onDispose { player?.release() }
    }

    fun stop() {
        player?.release()
        player = null
        playingId = null
    }

    fun play(station: RadioKit.Station) {
        stop()
        playingId = station.id
        Toast.makeText(context, RadioKit.CONNECTING, Toast.LENGTH_SHORT).show()
        val mp = MediaPlayer()
        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()
        )
        mp.setOnPreparedListener { it.start() }
        mp.setOnErrorListener { _, _, _ ->
            stop()
            Toast.makeText(context, RadioKit.NO_STREAM, Toast.LENGTH_SHORT).show()
            true
        }
        runCatching {
            mp.setDataSource(station.stream)
            mp.prepareAsync()
            player = mp
        }.onFailure {
            stop()
            Toast.makeText(context, RadioKit.NO_STREAM, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(RadioKit.TITLE) }) }) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = keyword,
                onValueChange = { keyword = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(RadioKit.SEARCH_HINT) },
            )
            TextButton(onClick = { stop(); queryVersion += 1 }) { Text("搜索") }
        }
        LazyRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(selected = !favoritesOnly, onClick = { favoritesOnly = false }, label = { Text(RadioKit.ALL) })
            }
            item {
                FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = true }, label = { Text("我的收藏") })
            }
        }
        Spacer(Modifier.height(6.dp))
        val visible = if (favoritesOnly) stations.filter { favorites.contains(it.id) } else stations
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                favoritesOnly && visible.isEmpty() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(RadioKit.NO_FAVORITE, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(RadioKit.FAVORITE_TIP, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                visible.isEmpty() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: RadioKit.NO_MATCH, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(RadioKit.TRY_OTHER, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(visible, key = { it.id }) { station ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { if (playingId == station.id) stop() else play(station) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RemoteThumb(station.icon, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(station.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                val sub = listOf(station.country, station.tags).filter { it.isNotBlank() }.joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                            if (playingId == station.id) {
                                Text("正在播放", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            TextButton(onClick = {
                                if (favorites.contains(station.id)) {
                                    favorites.remove(station.id)
                                    Toast.makeText(context, RadioKit.UNFAVORITED, Toast.LENGTH_SHORT).show()
                                } else {
                                    favorites.add(station.id)
                                    Toast.makeText(context, RadioKit.FAVORITED, Toast.LENGTH_SHORT).show()
                                }
                            }) { Text(if (favorites.contains(station.id)) "★" else "☆") }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
    }
}
