package com.dafeiyu.toolsapp.feature.find.quake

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
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.find.findHttpGet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 地震速报 —— `rj3` 屏；CEIC data.json，M≥3.0，按时间倒序。 */
@Composable
fun QuakeScreen() {
    var items by remember { mutableStateOf<List<QuakeItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var minMagnitude by remember { mutableStateOf(3.0) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val text = withContext(Dispatchers.IO) { findHttpGet(QuakeKit.URL) }
            items = QuakeKit.parse(text) ?: emptyList()
        } catch (e: Exception) {
            error = e.message ?: QuakeKit.EMPTY
        } finally {
            loading = false
        }
    }

    val filtered = items.filter { it.magnitude >= minMagnitude }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("地震速报") },
            actions = { TextButton(onClick = { reload++ }) { Text("刷新") } },
        )
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (threshold in listOf(3.0, 4.0, 5.0, 6.0)) {
                    FilterChip(
                        selected = minMagnitude == threshold,
                        onClick = { minMagnitude = threshold },
                        label = { Text("M${threshold.toInt()}+") },
                    )
                }
            }
            when {
                loading -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CircularProgressIndicator() }
                error != null -> Text("$error", Modifier.padding(16.dp))
                filtered.isEmpty() ->
                    Text(if (items.isEmpty()) QuakeKit.EMPTY else QuakeKit.EMPTY_FILTER, Modifier.padding(16.dp))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id }) { item ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(item.location, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(QuakeKit.magnitudeText(item), color = MaterialTheme.colorScheme.error, fontSize = 18.sp)
                                }
                                Text("${item.time}  ·  ${QuakeKit.depthText(item)}", style = MaterialTheme.typography.bodySmall)
                                Text(QuakeKit.coordinate(item), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Text(
                            QuakeKit.SOURCE,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}
