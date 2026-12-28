package com.dafeiyu.toolsapp.feature.news.tianyuan

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.FeedRow

@Composable
fun TianyuanZhiyiScreen() {
    var query by remember { mutableStateOf(TianyuanKit.Query()) }
    var rows by remember { mutableStateOf<List<FeedRow>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var trigger by remember { mutableStateOf(0) }

    LaunchedEffect(trigger) {
        loading = true
        error = null
        TianyuanKit.load(query)
            .onSuccess { rows = it }
            .onFailure {
                rows = emptyList()
                error = TianyuanKit.FAIL
            }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(TianyuanKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChipRow(TianyuanKit.rounds, query.round) { query = query.copy(round = it) }
            ChipRow(TianyuanKit.ranks, query.rank) { query = query.copy(rank = it) }
            ChipRow(TianyuanKit.lanes, query.lane) { query = query.copy(lane = it) }
            ChipRow(TianyuanKit.equips, query.equip) { query = query.copy(equip = it) }
            ChipRow(TianyuanKit.areas, query.area) { query = query.copy(area = it) }
            ChipRow(TianyuanKit.medals, query.medal) { query = query.copy(medal = it) }
            ChipRow(TianyuanKit.sorts, query.sort) { query = query.copy(sort = it) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { trigger++ }, enabled = !loading) { Text(TianyuanKit.QUERY) }
                Text(
                    TianyuanKit.DATE_LABEL + TianyuanKit.today(),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            when {
                loading -> Text("加载中...")
                error != null -> Text(error!!, color = MaterialTheme.colorScheme.error)
                rows.isEmpty() -> {
                    Text(TianyuanKit.EMPTY, style = MaterialTheme.typography.titleSmall)
                    Text(TianyuanKit.EMPTY_HINT, style = MaterialTheme.typography.bodySmall)
                }
                else -> rows.forEach { row ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(row.title, style = MaterialTheme.typography.titleSmall)
                            if (row.summary.isNotBlank()) {
                                Text(
                                    row.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipRow(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            FilterChip(
                selected = index == selected,
                onClick = { onSelect(index) },
                label = { Text(label) },
            )
        }
    }
}
