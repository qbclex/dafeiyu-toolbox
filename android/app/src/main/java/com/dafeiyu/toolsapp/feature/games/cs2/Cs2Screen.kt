package com.dafeiyu.toolsapp.feature.games.cs2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** CS2道具助手 —— `tx6.f` / `ys0`。 */
@Composable
fun Cs2Screen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(false) }
    var list by remember { mutableStateOf<List<Cs2Kit.Grenade>>(emptyList()) }

    suspend fun load(target: Int) {
        loading = true
        failed = false
        val body = withContext(Dispatchers.IO) { NewsNet.get(Cs2Kit.pageUrl(target)).getOrNull() }
        if (body == null) {
            failed = true
        } else {
            val parsed = Cs2Kit.parse(body)
            list = if (target == 1) parsed else list + parsed
            hasMore = Cs2Kit.hasMore(body, target)
            page = target
        }
        loading = false
    }

    LaunchedEffect(Unit) { load(1) }

    Scaffold(topBar = {
        TopAppBar(title = { Text(Cs2Kit.TITLE) }, actions = { TextButton(onClick = { scope.launch { load(1) } }) { Text("刷新") } })
    }) { inner ->
        when {
            list.isEmpty() && loading -> Column(Modifier.fillMaxSize().padding(inner), verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.padding(24.dp))
            }
            list.isEmpty() && failed -> Column(Modifier.fillMaxSize().padding(inner), verticalArrangement = Arrangement.Center) {
                Text(Cs2Kit.FAIL, modifier = Modifier.padding(16.dp))
                Button(onClick = { scope.launch { load(1) } }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("重试") }
            }
            list.isEmpty() -> Column(Modifier.fillMaxSize().padding(inner), verticalArrangement = Arrangement.Center) {
                Text(Cs2Kit.EMPTY, modifier = Modifier.padding(16.dp))
            }
            else -> LazyColumn(Modifier.fillMaxSize().padding(inner), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                items(list) { g ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Row {
                                RemoteThumb(g.image ?: g.aimImage ?: "", Modifier.width(108.dp).height(72.dp))
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text(g.positionName.ifBlank { "未命名点位" }, style = MaterialTheme.typography.titleMedium)
                                    Text("目标：" + g.targetName.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall)
                                    Text(g.type + " · " + Cs2Kit.actionText(g.click, g.jump), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                if (g.videoUrl.isNotBlank()) {
                                    TextButton(onClick = { openLink(context, g.videoUrl) }) { Text("看教学") }
                                }
                            }
                        }
                    }
                }
                if (hasMore) {
                    item {
                        TextButton(
                            onClick = { scope.launch { load(page + 1) } },
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                        ) { Text(if (loading) "加载中…" else "加载更多") }
                    }
                }
            }
        }
    }
}
