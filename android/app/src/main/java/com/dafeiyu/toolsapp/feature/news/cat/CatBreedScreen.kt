package com.dafeiyu.toolsapp.feature.news.cat

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CatBreedScreen() {
    val context = LocalContext.current
    var catalog by remember { mutableStateOf<CatKit.Catalog?>(null) }
    var query by remember { mutableStateOf("") }
    var moduleId by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<CatKit.Item?>(null) }
    BackHandler(enabled = detail != null) { detail = null }

    LaunchedEffect(Unit) {
        catalog = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("catbreed/catalog.json").bufferedReader(Charsets.UTF_8).use {
                    CatKit.parse(it.readText())
                }
            }.getOrElse { CatKit.Catalog(0, emptyList(), emptyList()) }
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = {
            Text(if (detail != null) detail!!.title else CatKit.TITLE)
        }, actions = {
            if (detail != null) TextButton(onClick = { detail = null }) { Text("返回") }
        })
    }) { inner ->
        Column(
            Modifier
                .padding(inner)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val loaded = catalog
            if (loaded == null || loaded.items.isEmpty()) {
                Text(CatKit.SUBTITLE, style = MaterialTheme.typography.bodyMedium)
                Text(CatKit.EMPTY, color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            if (detail != null) {
                val item = detail!!
                Text(item.summary, style = MaterialTheme.typography.titleSmall)
                Text(item.body, style = MaterialTheme.typography.bodyMedium)
                if (item.tags.isNotEmpty()) {
                    Text(
                        item.tags.joinToString(" · ") { "#$it" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (item.module == "food") {
                    Text(CatKit.FOOD_NOTE, style = MaterialTheme.typography.bodySmall)
                }
                return@Column
            }
            Text(CatKit.SUBTITLE, style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(CatKit.SEARCH) },
                supportingText = { Text(CatKit.SEARCH_HINT) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = moduleId == null,
                        onClick = { moduleId = null },
                        label = { Text(CatKit.ALL) },
                    )
                }
                items(loaded.modules) { module ->
                    FilterChip(
                        selected = moduleId == module.id,
                        onClick = { moduleId = module.id },
                        label = { Text(module.title) },
                    )
                }
            }
            val list = CatKit.search(loaded.items, moduleId, query)
            if (list.isEmpty()) {
                Text(CatKit.EMPTY, fontWeight = FontWeight.Medium)
                Text(CatKit.EMPTY_HINT, style = MaterialTheme.typography.bodySmall)
            }
            list.forEach { item ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            item.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { detail = item }, modifier = Modifier.fillMaxWidth()) {
                            Text("查看")
                        }
                    }
                }
            }
        }
    }
}
