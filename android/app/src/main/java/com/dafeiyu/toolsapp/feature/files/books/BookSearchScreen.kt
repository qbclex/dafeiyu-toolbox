package com.dafeiyu.toolsapp.feature.files.books

import androidx.activity.compose.BackHandler

import android.app.DownloadManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** 搜书 —— 对齐 `qld.g` 屏 + `kd` 搜索抓取 + `p7` 详情解析，站点固定 zxcs.zip。 */
@Composable
fun BookSearchScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var page by remember { mutableStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<BookItem>>(emptyList()) }
    var detail by remember { mutableStateOf<BookDetail?>(null) }
    BackHandler(enabled = detail != null) { detail = null }
    var detailLoading by remember { mutableStateOf(false) }

    fun search(target: Int) {
        val keyword = query.trim()
        if (keyword.isEmpty() || loading) return
        loading = true
        error = null
        page = target
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { BookKit.parseSearch(httpGet(BookKit.searchUrl(keyword, target))) }
            }
            result.onSuccess { items = it }
                .onFailure {
                    items = emptyList()
                    error = BookKit.LOAD_FAIL
                }
            loading = false
        }
    }

    fun openDetail(item: BookItem) {
        if (detailLoading) return
        detailLoading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { BookKit.parseDetail(httpGet(BookKit.detailUrl(item.id)), item.id) }
            }
            result.onSuccess { parsed ->
                if (parsed == null) {
                    toast(context, BookKit.DETAIL_MISSING)
                } else if (parsed.downloadUrl.isBlank() && parsed.introduction.isBlank() && parsed.author.isBlank()) {
                    toast(context, BookKit.DETAIL_INCOMPLETE)
                } else {
                    detail = parsed
                }
            }.onFailure { toast(context, BookKit.LOAD_FAIL) }
            detailLoading = false
        }
    }

    val currentDetail = detail
    if (currentDetail != null) {
        Scaffold(topBar = {
            TopAppBar(title = { Text(currentDetail.title) }, navigationIcon = {
                TextButton(onClick = { detail = null }) { Text(BookKit.BACK) }
            })
        }) { inner ->
            Column(
                Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NetworkCover(
                        url = BookKit.coverUrl(currentDetail.id),
                        modifier = Modifier.size(width = 96.dp, height = 128.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(currentDetail.title, style = MaterialTheme.typography.titleLarge)
                        InfoLine(BookKit.AUTHOR, currentDetail.author)
                        InfoLine(BookKit.PROOFREADER, currentDetail.proofreader)
                        InfoLine(BookKit.CATEGORY, currentDetail.category)
                    }
                }
                InfoLine(BookKit.WORDS, currentDetail.wordCount)
                InfoLine(BookKit.STATUS, currentDetail.status)
                InfoLine(BookKit.TXT_SIZE, currentDetail.txtSize)
                if (currentDetail.introduction.isNotBlank()) {
                    Text(BookKit.INTRO, style = MaterialTheme.typography.titleSmall)
                    Text(currentDetail.introduction, style = MaterialTheme.typography.bodyMedium)
                }
                FilledTonalButton(
                    enabled = currentDetail.downloadUrl.isNotBlank(),
                    onClick = { enqueueDownload(context, currentDetail) },
                ) { Text(BookKit.DOWNLOAD_TXT) }
            }
        }
        return
    }

    Scaffold(topBar = { TopAppBar(title = { Text(BookKit.TITLE) }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(BookKit.SEARCH_HINT) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                FilledTonalButton(enabled = !loading, onClick = { search(1) }) {
                    Text(if (loading) "…" else BookKit.SEARCH_ACTION)
                }
            }
            error?.let { Text(it, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium) }

            if (items.isEmpty() && !loading) {
                if (error == null && query.isNotBlank()) {
                    Text(BookKit.EMPTY_RESULT, Modifier.padding(top = 24.dp), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items, key = { it.id }) { item ->
                        Card(Modifier.fillMaxWidth().clickable { openDetail(item) }) {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                NetworkCover(
                                    url = item.coverUrl,
                                    modifier = Modifier.size(width = 64.dp, height = 88.dp),
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                    if (item.description.isNotBlank()) {
                                        Text(
                                            item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (item.updated.isNotBlank()) {
                                        Text(item.updated, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(enabled = page > 1 && !loading, onClick = { search(page - 1) }) { Text(BookKit.PREV) }
                    Text("${BookKit.PAGE} $page", style = MaterialTheme.typography.labelMedium)
                    TextButton(enabled = items.isNotEmpty() && !loading, onClick = { search(page + 1) }) { Text(BookKit.NEXT) }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    if (value.isBlank()) return
    Text("$label：$value", style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun NetworkCover(url: String, modifier: Modifier = Modifier) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, url) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) DaFeiYuTools/4.1.1")
                }
                connection.inputStream.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = modifier.clip(RoundedCornerShape(6.dp)),
            contentScale = ContentScale.Crop,
        )
    } else {
        Card(modifier.clip(RoundedCornerShape(6.dp))) {
            Text("封面", Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun enqueueDownload(context: Context, detail: BookDetail) {
    runCatching {
        val request = DownloadManager.Request(Uri.parse(detail.downloadUrl)).apply {
            setTitle(detail.title)
            setDescription(BookKit.DOWNLOAD_TXT)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "大肥鱼/" + BookKit.txtFileName(detail),
            )
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        toast(context, BookKit.DOWNLOAD_STARTED)
    }.onFailure { toast(context, BookKit.LOAD_FAIL) }
}

private fun httpGet(url: String): String {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 20_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) DaFeiYuTools/4.1.1")
    }
    return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
}
