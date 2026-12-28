package com.dafeiyu.toolsapp.feature.recommend.aggregate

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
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
fun AggregatedImageSearchScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wallspic = remember { AggregateKit.Source("wallspic", "综合图库", "精选通用壁纸合集", "https://wallspic.com/cn/") }
    var keyword by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AggregateKit.SEARCH_CATEGORIES[0]) }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("壁纸") }
    var viewerUrl by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(query, reload) {
        loading = true
        error = ""
        val result = withContext(Dispatchers.IO) { NewsNet.get(AggregateKit.searchUrl(wallspic, query, 1)) }
        loading = false
        result.onSuccess { images = AggregateKit.parseImages(it) }
            .onFailure { error = AggregateKit.CONNECT_FAIL }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(AggregateKit.SEARCH_TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("输入关键词") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (keyword.isNotBlank()) {
                            category = AggregateKit.SEARCH_CATEGORIES[0]
                            query = keyword
                        }
                    }),
                )
                Button(onClick = { if (keyword.isNotBlank()) { category = AggregateKit.SEARCH_CATEGORIES[0]; query = keyword } }) { Text("搜索") }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AggregateKit.SEARCH_CATEGORIES.forEach { label ->
                    FilterChip(selected = label == category, onClick = {
                        category = label
                        query = if (label == AggregateKit.SEARCH_CATEGORIES[0]) "壁纸" else label
                    }, label = { Text(label) })
                }
            }
            if (status.isNotBlank()) Text(status, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            if (loading) Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            if (error.isNotBlank()) {
                Column(Modifier.padding(16.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { reload++ }) { Text("重试") }
                }
            }
            if (!loading && error.isBlank() && images.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    Text(AggregateKit.SEARCH_EMPTY, style = MaterialTheme.typography.titleSmall)
                    Text(AggregateKit.SEARCH_HINT, style = MaterialTheme.typography.bodySmall)
                }
            }
            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
                items(images) { url ->
                    Column(Modifier.padding(3.dp)) {
                        RemoteThumb(url, Modifier.fillMaxWidth().height(120.dp).clickable { viewerUrl = url })
                        Text("保存", Modifier.clickable {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    val bytes = MediaNet.getBytes(url).getOrNull() ?: return@withContext false
                                    ImageIo.saveImage(context, "search_${System.currentTimeMillis()}.jpg", "image/jpeg", bytes) != null
                                }
                                status = if (ok) AggregateKit.SAVE_DONE else AggregateKit.CONNECT_FAIL
                            }
                        }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    viewerUrl?.let { ImageViewerDialog(it) { viewerUrl = null } }
}
