package com.dafeiyu.toolsapp.feature.games.g123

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
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** G123 —— `ej4.c`：免登录在线小游戏榜单。 */
@Composable
fun G123Screen() {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    // 首屏直接展示内置示例榜单，网络结果稍后替换，避免进来先等几秒
    var games by remember { mutableStateOf<List<G123Kit.Game>>(G123Kit.offline(0)) }
    var tick by remember { mutableIntStateOf(0) }
    val tab = G123Kit.TABS[tabIndex]

    LaunchedEffect(tabIndex, tick) {
        // 切页先给该页的示例内容，再尝试真实榜单
        games = G123Kit.offline(tabIndex)
        failed = false
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                    NewsNet.get(tab.url, readTimeoutMs = 3_000).getOrNull()
                        ?.let(G123Kit::parse).orEmpty()
            }.getOrNull() ?: emptyList()
        }
        if (parsed.isNotEmpty()) games = parsed
    }

    Scaffold(topBar = { TopAppBar(title = { Text(G123Kit.TITLE) }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                G123Kit.TABS.forEachIndexed { i, t ->
                    FilterChip(selected = i == tabIndex, onClick = { tabIndex = i }, label = { Text(t.label) })
                }
                TextButton(onClick = { tick++ }) { Text("刷新") }
            }
            when {
                loading -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(Modifier.padding(24.dp))
                }
                failed -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Text(G123Kit.FAIL, modifier = Modifier.padding(16.dp))
                    Button(onClick = { tick++ }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("重试") }
                }
                else -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                    items(games) { game ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Row(Modifier.padding(10.dp)) {
                                RemoteThumb(game.image ?: "", Modifier.width(96.dp).height(64.dp))
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(game.title, style = MaterialTheme.typography.titleSmall)
                                    Text("G123", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { if (game.url.isNotBlank()) openLink(context, game.url) }) { Text("游玩") }
                            }
                        }
                    }
                }
            }
        }
    }
}
