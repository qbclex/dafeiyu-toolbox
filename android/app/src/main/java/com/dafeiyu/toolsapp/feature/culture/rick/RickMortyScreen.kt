package com.dafeiyu.toolsapp.feature.culture.rick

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dafeiyu.toolsapp.ui.design.Card
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RickMortyScreen() {
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(1) }
    var items by remember { mutableStateOf<List<RickMortyKit.Character>>(emptyList()) }
    var hasNext by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        page = 1
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(RickMortyKit.url(1)) }
        result.onSuccess { bytes ->
            val parsed = RickMortyKit.parse(String(bytes, Charsets.UTF_8))
            if (parsed == null) {
                items = emptyList()
                error = RickMortyKit.FAIL
            } else {
                items = parsed.items
                hasNext = parsed.hasNext
            }
        }.onFailure { items = emptyList(); error = RickMortyKit.FAIL }
        loading = false
    }

    suspend fun loadMore() {
        if (loadingMore || !hasNext) return
        loadingMore = true
        val next = page + 1
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(RickMortyKit.url(next)) }
        result.onSuccess { bytes ->
            val parsed = RickMortyKit.parse(String(bytes, Charsets.UTF_8))
            if (parsed != null) {
                items = items + parsed.items
                hasNext = parsed.hasNext
                page = next
            }
        }
        loadingMore = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(RickMortyKit.TITLE) },
                actions = { TextButton(onClick = { reload += 1 }) { Text(RickMortyKit.RETRY) } },
            )
        },
    ) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(RickMortyKit.RETRY) }
                }
                items.isEmpty() -> Text(RickMortyKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items, key = { it.id }) { character ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                RemoteThumb(character.image, Modifier.size(width = 72.dp, height = 72.dp).clip(RoundedCornerShape(8.dp)))
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(character.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        listOf(character.status, character.species, character.gender).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    if (character.type.isNotBlank()) {
                                        LabelValue(RickMortyKit.LABEL_TYPE, character.type)
                                    }
                                    LabelValue(RickMortyKit.LABEL_ORIGIN, character.origin)
                                    LabelValue(RickMortyKit.LABEL_LOCATION, character.location)
                                    LabelValue(RickMortyKit.LABEL_EPISODES, character.episodeCount.toString() + RickMortyKit.EPISODE_UNIT)
                                }
                            }
                        }
                    }
                    if (hasNext) {
                        item {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                if (loadingMore) CircularProgressIndicator(Modifier.size(24.dp))
                                else TextButton(onClick = { scope.launch { loadMore() } }) { Text(RickMortyKit.LOAD_MORE) }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
    }
}

@Composable
private fun LabelValue(label: String, value: String) {
    if (value.isBlank()) return
    Text(
        "$label $value",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 2.dp),
    )
}
