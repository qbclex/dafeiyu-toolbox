package com.dafeiyu.toolsapp.feature.life.tips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShenghuoChangshiScreen() {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("全部") }
    val list = LifeTipsKit.search(query).filter { category == "全部" || it.category == category }

    Scaffold(topBar = { TopAppBar(title = { Text(LifeTipsKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(LifeTipsKit.SEARCH_HINT) },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in listOf("全部") + LifeTipsKit.categories) {
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(c) },
                    )
                }
            }
            for (t in list) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t.category, style = MaterialTheme.typography.labelSmall)
                        Text(t.title, style = MaterialTheme.typography.titleMedium)
                        Text(t.body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (list.isEmpty()) {
                Text("没有找到相关常识", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
