package com.dafeiyu.toolsapp.feature.life.momo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomoScreen() {
    var results by remember { mutableStateOf<List<MomoResult>?>(null) }
    var version by remember { mutableStateOf(0) }

    LaunchedEffect(version) {
        results = null
        results = withContext(Dispatchers.Default) { MomoProbe.runAll() }
    }

    val data = results
    val foundCount = data?.count { it.found } ?: 0

    Scaffold(topBar = { TopAppBar(title = { Text(MomoKit.TITLE) }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (data == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Text(MomoKit.CHECKING, Modifier.padding(top = 12.dp))
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(MomoKit.SUBTITLE, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    MomoKit.summary(foundCount),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (foundCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                )
                                Text(MomoKit.FOOTER, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { version++ }, modifier = Modifier.padding(top = 4.dp)) {
                                    Text(MomoKit.RECHECK)
                                }
                            }
                        }
                    }
                    val grouped = MomoKit.byCategory()
                    grouped.forEach { (category, checks) ->
                        item(key = category) {
                            Text(
                                category,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(checks, key = { it.id }) { check ->
                            val result = data.first { it.check.id == check.id }
                            ResultRow(result)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(result: MomoResult) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .background(
                    if (result.found) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                    CircleShape,
                ),
        )
        Column(Modifier.weight(1f)) {
            Text(MomoKit.titleWithDetail(result.check, result.found), style = MaterialTheme.typography.bodyMedium)
            if (result.found) {
                Text(result.check.target, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(
            if (result.found) MomoKit.RISK else MomoKit.SAFE,
            style = MaterialTheme.typography.labelSmall,
            color = if (result.found) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
        )
    }
}
