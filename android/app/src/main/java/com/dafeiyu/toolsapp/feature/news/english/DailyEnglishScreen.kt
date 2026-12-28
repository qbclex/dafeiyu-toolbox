package com.dafeiyu.toolsapp.feature.news.english

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DailyEnglishScreen() {
    val items = remember { mutableStateListOf<DailyEnglishKit.Sentence>() }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var dayOffset by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }
    var offline by remember { mutableStateOf(false) }
    val seen = remember { mutableSetOf<String>() }
    val scope = rememberCoroutineScope()

    suspend fun loadMore() {
        if (loading || done) return
        loading = true
        error = null
        // 接口不可达后不再重复等待超时，直接用本地句库，保证加载速度
        val remote = if (offline) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                DailyEnglishKit.loadDays(dayOffset, DailyEnglishKit.PAGE_SIZE)
            }
        }
        if (!offline && remote.isEmpty()) offline = true
        val fresh = DailyEnglishKit.page(remote, dayOffset, seen)
        fresh.forEach { seen += it.en }
        if (fresh.isEmpty()) {
            done = true
        } else {
            items += fresh
            dayOffset += DailyEnglishKit.PAGE_SIZE
        }
        loading = false
    }

    LaunchedEffect(Unit) { loadMore() }

    Scaffold(topBar = { TopAppBar(title = { Text(DailyEnglishKit.TITLE) }) }) { inner ->
        Column(
            Modifier
                .padding(inner)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                loading && items.isEmpty() -> Text(DailyEnglishKit.LOADING)
                error != null && items.isEmpty() -> {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { scope.launch { loadMore() } }) { Text("重试") }
                }
                items.isEmpty() -> Text(DailyEnglishKit.EMPTY)
            }
            items.forEach { sentence ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(sentence.en, style = MaterialTheme.typography.titleMedium)
                        Text(
                            sentence.cn,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                        )
                        if (sentence.source.isNotBlank()) {
                            Text(
                                "— " + sentence.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val date = DailyEnglishKit.dateText(sentence.date)
                        if (date.isNotEmpty()) {
                            Text(
                                date,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (items.isNotEmpty()) {
                if (done) {
                    Text(DailyEnglishKit.NO_MORE, style = MaterialTheme.typography.bodySmall)
                } else {
                    TextButton(onClick = { scope.launch { loadMore() } }, enabled = !loading) {
                        Text(if (loading) DailyEnglishKit.LOADING else DailyEnglishKit.MORE)
                    }
                }
            }
        }
    }
}
