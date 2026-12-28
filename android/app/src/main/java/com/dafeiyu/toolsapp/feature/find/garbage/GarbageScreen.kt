package com.dafeiyu.toolsapp.feature.find.garbage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 垃圾分类 —— `er3`/`gq3` 屏；本地词典分类 + 近义建议。 */
@Composable
fun GarbageScreen() {
    var query by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<GarbageResult?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun search(text: String) {
        query = text
        val hit = GarbageKit.classify(text)
        result = hit
        message = when {
            text.isBlank() -> GarbageKit.EMPTY_QUERY
            hit == null -> GarbageKit.NOT_FOUND
            else -> null
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(GarbageKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(GarbageKit.HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { search(query) }, modifier = Modifier.fillMaxWidth()) {
                Text(GarbageKit.SEARCH_ACTION)
            }
            result?.let { hit ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(hit.query, style = MaterialTheme.typography.titleMedium)
                        Text(hit.category.label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("匹配词条：${hit.matchedKey}", style = MaterialTheme.typography.bodySmall)
                        Text(GarbageKit.categoryHint(hit.category), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val suggestions = remember(query, message) {
                if (result == null && query.isNotBlank()) GarbageKit.suggest(query) else emptyList()
            }
            if (suggestions.isNotEmpty()) {
                Text(GarbageKit.ALT_TITLE, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (item in suggestions) {
                        AssistChip(onClick = { search(item) }, label = { Text(item) })
                    }
                }
            }
            Text(
                "共收录 ${GarbageKit.dictionarySize()} 个常见物品词条。",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
