package com.dafeiyu.toolsapp.feature.find.airank

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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

/** AI 模型排行 —— `cg` 屏；aitier.net rankings + models 联表。 */
@Composable
fun AiRankScreen() {
    var rows by remember { mutableStateOf<List<AiRankRow>>(AiRankKit.offline()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var domain by remember { mutableStateOf("general") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        error = null
        try {
            val all = withContext(Dispatchers.IO) {
                val models = runCatching {
                    AiRankKit.parseModels(findHttpGet(AiRankKit.MODELS_URL))
                }.getOrDefault(emptyMap())
                val merged = mutableListOf<AiRankRow>()
                for (page in 1..3) {
                    val text = findHttpGet(AiRankKit.rankingsUrl(page))
                    val pageRows = AiRankKit.parseRankings(text, models) ?: break
                    if (pageRows.isEmpty()) break
                    merged += pageRows
                }
                merged
            }
            // models 接口失效时榜单会全是「未知模型」，此时保留内置参考榜单
            val valid = all.filter {
                it.modelName.isNotBlank() && it.modelName != AiRankKit.UNKNOWN_MODEL
            }
            if (valid.isNotEmpty()) rows = valid
        } catch (e: kotlinx.coroutines.CancellationException) {
            // 切换页签/退出导致的作用域取消不是加载失败，不展示错误
        } catch (e: Exception) {
            // 网络异常时继续展示内置榜单，不覆盖为错误态
        }
    }

    val visible = remember(rows, domain) { AiRankKit.byDomain(rows, domain) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(AiRankKit.TITLE) },
            actions = { TextButton(onClick = { reload++ }) { Text(AiRankKit.REFRESH) } },
        )
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((key, label) in AiRankKit.domains) {
                    FilterChip(
                        selected = domain == key,
                        onClick = { domain = key },
                        label = { Text(label) },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                for ((key, label) in AiRankKit.benchmarks) {
                    Text(
                        "${AiRankKit.benchmarkLabel(key)} · $label",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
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
                visible.isEmpty() -> Text(AiRankKit.EMPTY, Modifier.padding(16.dp))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(visible, key = { "${it.domain}-${it.modelId}-${it.rank}" }) { row ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("${row.rank}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f)) {
                                    Text(row.modelName, fontWeight = FontWeight.SemiBold)
                                    if (row.provider.isNotBlank()) {
                                        Text(row.provider, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text(AiRankKit.scoreText(row.score))
                            }
                        }
                    }
                    item {
                        Text(
                            AiRankKit.SOURCE,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}
