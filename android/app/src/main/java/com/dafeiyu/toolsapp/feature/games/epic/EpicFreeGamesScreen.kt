package com.dafeiyu.toolsapp.feature.games.epic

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Epic喜加一 —— `bk0.s`：每周免费游戏列表。 */
@Composable
fun EpicFreeGamesScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var games by remember { mutableStateOf<List<EpicKit.Game>>(EpicKit.offline()) }

    LaunchedEffect(tick) {
        // 首屏直接给内置示例，官方接口慢/不可达时不影响使用；成功后再异步替换
        games = EpicKit.offline()
        failed = false
        val body = runCatching {
            withContext(Dispatchers.IO) { NewsNet.get(EpicKit.URL, readTimeoutMs = 3_000).getOrNull() }
        }.getOrNull()
        val parsed = body?.let { runCatching { EpicKit.parse(it) }.getOrNull() }.orEmpty()
        if (parsed.isNotEmpty()) games = parsed
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(EpicKit.TITLE) }, actions = { TextButton(onClick = { tick++ }) { Text("刷新") } })
    }) { inner ->
        when {
            loading -> Column(Modifier.fillMaxSize().padding(inner), verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.padding(24.dp))
            }
            failed -> Column(Modifier.fillMaxSize().padding(inner), verticalArrangement = Arrangement.Center) {
                Text(EpicKit.FAIL, modifier = Modifier.padding(16.dp))
                Button(onClick = { tick++ }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("重试") }
            }
            games.isEmpty() -> Column(Modifier.fillMaxSize().padding(inner), verticalArrangement = Arrangement.Center) {
                Text(EpicKit.EMPTY, modifier = Modifier.padding(16.dp))
            }
            else -> LazyColumn(Modifier.fillMaxSize().padding(inner), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                items(games) { game ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Row {
                                RemoteThumb(game.image ?: "", Modifier.width(110.dp).height(74.dp))
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text(game.title, style = MaterialTheme.typography.titleMedium)
                                    Text(game.seller, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        if (game.freeNow) EpicKit.FREE_NOW else EpicKit.FREE_SOON,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Text(
                                EpicKit.dateText(game.start) + " ~ " + EpicKit.dateText(game.end),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { openLink(context, game.url) }) { Text("前往商店") }
                            }
                        }
                    }
                }
            }
        }
    }
}
