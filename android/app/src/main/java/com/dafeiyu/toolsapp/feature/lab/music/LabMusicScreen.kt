package com.dafeiyu.toolsapp.feature.lab.music

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabMusicScreen(route: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val source = remember(route) { LabMusicKit.sourceFor(route) }
    val prefs = remember(source) { context.getSharedPreferences(source.prefs, 0) }
    var keyword by remember { mutableStateOf("") }
    var quality by remember(source) {
        mutableStateOf(source.qualities.firstOrNull { it.code == prefs.getString(source.qualityKey, "") } ?: source.qualities.first())
    }
    var songs by remember { mutableStateOf<List<LabMusicKit.Song>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var favorites by remember(source) {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(context.getSharedPreferences(source.favoritesKey, 0).getString("list", "[]") ?: "[]")
                (0 until arr.length()).map { arr.optString(it) }.toSet()
            }.getOrDefault(emptySet())
        )
    }

    fun saveFavorites() {
        val arr = JSONArray()
        favorites.forEach { arr.put(it) }
        context.getSharedPreferences(source.favoritesKey, 0).edit().putString("list", arr.toString()).apply()
    }

    suspend fun search() {
        if (keyword.isBlank()) return
        loading = true
        error = ""
        status = ""
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(LabMusicKit.searchUrl(keyword.trim(), 1), LabMusicKit.headers())
        }
        loading = false
        result.onSuccess { body ->
            val parsed = LabMusicKit.parseSongs(body)
            if (parsed == null) error = LabMusicKit.EMPTY else songs = parsed
        }.onFailure { error = LabMusicKit.FAIL }
    }

    suspend fun play(song: LabMusicKit.Song) {
        status = LabMusicKit.PLAYING
        val result = withContext(Dispatchers.IO) {
            NewsNet.get(LabMusicKit.playUrl(song.id, quality.code), LabMusicKit.headers())
        }
        val url = result.getOrNull()?.let { LabMusicKit.parsePlayUrl(it) }
        status = if (url == null) LabMusicKit.PLAY_FAIL else ""
        if (url != null) openLink(context, url)
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(source.title) })
    }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(LabMusicKit.HINT) },
                    singleLine = true,
                )
                Button(
                    onClick = { scope.launch { search() } },
                    modifier = Modifier.padding(start = 8.dp),
                ) { Text(LabMusicKit.SEARCH) }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)) {
                source.qualities.forEach { q ->
                    FilterChip(
                        selected = quality.code == q.code,
                        onClick = {
                            quality = q
                            prefs.edit().putString(source.qualityKey, q.code).apply()
                        },
                        label = { Text(q.label) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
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
                    TextButton(onClick = { scope.launch { search() } }) { Text(LabMusicKit.RETRY) }
                }
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(songs) { song ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            RemoteThumb(song.pic, Modifier.width(44.dp).height(44.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(song.fullName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = listOf(song.artist, song.album).filter { it.isNotBlank() }.joinToString(" · ")
                                Text(meta, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (song.duration > 0) {
                                    Text(LabMusicKit.duration(song.duration), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            TextButton(onClick = { scope.launch { play(song) } }) { Text(LabMusicKit.PLAY) }
                            val favKey = "${song.id}"
                            TextButton(onClick = {
                                favorites = if (favorites.contains(favKey)) favorites - favKey else favorites + favKey
                                saveFavorites()
                            }) {
                                Text(if (favorites.contains(favKey)) LabMusicKit.FAVORITED else LabMusicKit.FAVORITE)
                            }
                        }
                    }
                }
            }
        }
    }
}
