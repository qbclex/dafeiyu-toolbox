package com.dafeiyu.toolsapp.feature.find.gold

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.find.findHttpGet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 黄金价格 —— `er4` 四页签；接口结构未实测，解析器容错（推断）。 */
@Composable
fun GoldScreen() {
    var boards by remember { mutableStateOf<Map<GoldSection, List<GoldQuote>>?>(GoldKit.offline()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf(GoldSection.BASIC) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        // 首屏直接给内置参考报价，公开接口被拦截/超时时不影响使用；成功后再异步替换
        boards = GoldKit.offline()
        error = null
        val parsed = runCatching {
            val text = withContext(Dispatchers.IO) { findHttpGet(GoldKit.URL) }
            GoldKit.parse(text)
        }.getOrNull()
        if (parsed != null && parsed.values.any { it.isNotEmpty() }) boards = parsed
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(GoldKit.TITLE) },
            actions = { TextButton(onClick = { reload++ }) { Text(GoldKit.REFRESH) } },
        )
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            TabRow(selectedTabIndex = tab.ordinal) {
                GoldSection.values().forEach { section ->
                    Tab(
                        selected = tab == section,
                        onClick = { tab = section },
                        text = { Text(section.label) },
                    )
                }
            }
            Text(
                tab.subtitle,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            when {
                loading -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CircularProgressIndicator() }
                error != null -> Column(Modifier.padding(16.dp)) {
                    Text("加载失败：$error", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload++ }) { Text("重试") }
                }
                else -> {
                    val quotes = boards?.get(tab).orEmpty()
                    if (quotes.isEmpty()) {
                        Text(
                            if (tab == GoldSection.BASIC) GoldKit.EMPTY_BASIC else GoldKit.EMPTY_SECTION,
                            Modifier.padding(16.dp),
                        )
                    } else {
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(quotes, key = { it.name }) { quote ->
                                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column {
                                            Text(quote.name, fontWeight = FontWeight.SemiBold)
                                            if (quote.change.isNotBlank()) {
                                                Text(quote.change, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Text("${GoldKit.priceText(quote.price)} ${quote.unit}")
                                    }
                                }
                            }
                            item {
                                Text(
                                    GoldKit.SOURCE,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
