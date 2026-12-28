package com.dafeiyu.toolsapp.feature.find.history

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
import androidx.compose.material3.OutlinedButton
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
import java.time.LocalDate

/** 历史上的今天 —— `bk0` 屏；uapis programmer 接口，按月日切换。 */
@Composable
fun HistoryScreen() {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var events by remember { mutableStateOf<List<HistoryEvent>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(date, reload) {
        loading = true
        error = null
        try {
            val text = withContext(Dispatchers.IO) { findHttpGet(HistoryKit.url(date)) }
            val parsed = HistoryKit.parse(text)
            if (parsed == null) error = HistoryKit.LOAD_FAIL else events = parsed
        } catch (e: Exception) {
            error = e.message ?: HistoryKit.LOAD_FAIL
        } finally {
            loading = false
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(HistoryKit.TITLE) },
            actions = { TextButton(onClick = { reload++ }) { Text("刷新") } },
        )
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = { date = date.minusDays(1) }) { Text(HistoryKit.PREV_DAY) }
                Text(
                    HistoryKit.dateLabel(date),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (!HistoryKit.isToday(date)) {
                    TextButton(onClick = { date = LocalDate.now() }) { Text(HistoryKit.TODAY) }
                }
                OutlinedButton(onClick = { date = date.plusDays(1) }) { Text(HistoryKit.NEXT_DAY) }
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
                events.isEmpty() -> Text(HistoryKit.EMPTY, Modifier.padding(16.dp))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(events, key = { "${it.year}-${it.title}" }) { event ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(event.year, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    if (event.category.isNotBlank()) {
                                        Text(event.category, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Text(event.title, fontWeight = FontWeight.SemiBold)
                                if (event.description.isNotBlank()) {
                                    Text(event.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            HistoryKit.SOURCE,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}
