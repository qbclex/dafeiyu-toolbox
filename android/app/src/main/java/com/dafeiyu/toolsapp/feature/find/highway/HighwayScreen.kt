package com.dafeiyu.toolsapp.feature.find.highway

import androidx.activity.compose.BackHandler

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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.find.findHttpGet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 高速路况 —— `sy4`/`qy4`；guoqiangai.com 目录 + 交通卡片。 */
@Composable
fun HighwayScreen() {
    var tab by remember { mutableStateOf(0) }
    var html by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = category != null) { category = null }
    var query by remember { mutableStateOf("") }
    var searchHtml by remember { mutableStateOf<String?>(null) }
    var searchLoading by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            html = withContext(Dispatchers.IO) { findHttpGet(HighwayKit.BASE) }
        } catch (e: Exception) {
            error = e.message ?: HighwayKit.LOAD_FAIL
        } finally {
            loading = false
        }
    }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        searchLoading = true
        searchHtml = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { findHttpGet(HighwayKit.searchUrl(q)) }
            }.onSuccess { searchHtml = it; error = null }
                .onFailure { error = it.message }
            searchLoading = false
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(HighwayKit.TITLE) }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(HighwayKit.SEARCH_HINT) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { runSearch() }) { Text("搜索") }
                if (searchHtml != null) {
                    TextButton(onClick = { searchHtml = null; query = "" }) { Text("返回") }
                }
            }
            val searching = searchHtml
            if (searching != null) {
                SearchResult(searching, searchLoading)
                return@Column
            }
            TabRow(selectedTabIndex = tab) {
                listOf(HighwayKit.OVERVIEW, HighwayKit.NATIONAL, HighwayKit.PROVINCES).forEachIndexed { index, label ->
                    Tab(selected = tab == index, onClick = { tab = index }, text = { Text(label) })
                }
            }
            when {
                loading -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CircularProgressIndicator() }
                error != null -> Column(Modifier.padding(16.dp)) {
                    Text(HighwayKit.LOAD_FAIL, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload++ }) { Text(HighwayKit.RETRY) }
                }
                else -> {
                    val page = html.orEmpty()
                    when (tab) {
                        0 -> {
                            val cards = remember(page, category) {
                                HighwayKit.filterCards(HighwayKit.parseCards(page), "", category)
                            }
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = category == null,
                                    onClick = { category = null },
                                    label = { Text("全部") },
                                )
                                for (filter in HighwayKit.filters) {
                                    FilterChip(
                                        selected = category == filter,
                                        onClick = { category = filter },
                                        label = { Text(filter) },
                                    )
                                }
                            }
                            if (cards.isEmpty()) {
                                Text(HighwayKit.NO_DATA, Modifier.padding(16.dp))
                            } else {
                                LazyColumn(Modifier.fillMaxSize()) {
                                    items(cards, key = { "${it.time}-${it.text}" }) { card ->
                                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        HighwayKit.cardCategories[card.category] ?: card.category,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Text(card.time, style = MaterialTheme.typography.labelSmall)
                                                }
                                                Text(card.text)
                                            }
                                        }
                                    }
                                    item { Footer() }
                                }
                            }
                        }
                        else -> {
                            val sectionId = if (tab == 1) "national-roads" else "province-roads"
                            val links = remember(page, tab) {
                                HighwayKit.parseLinks(HighwayKit.sectionOf(page, sectionId), pointOnly = false)
                            }
                            if (links.isEmpty()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(HighwayKit.EMPTY_DIRECTORY)
                                    TextButton(onClick = { reload++ }) { Text(HighwayKit.RETRY) }
                                }
                            } else {
                                Text(
                                    if (tab == 1) HighwayKit.NATIONAL_SUBTITLE else HighwayKit.PROVINCE_SUBTITLE,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                                LazyColumn(Modifier.fillMaxSize()) {
                                    items(links, key = { it.id }) { link ->
                                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                                            Text(
                                                link.title,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }
                                    item { Footer() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResult(html: String, loading: Boolean) {
    if (loading) {
        CircularProgressIndicator(Modifier.padding(16.dp))
        return
    }
    val links = remember(html) { HighwayKit.parseLinks(html) }
    val cards = remember(html) { HighwayKit.parseCards(html) }
    LazyColumn(Modifier.fillMaxSize()) {
        if (cards.isEmpty() && links.isEmpty()) {
            item { Text(HighwayKit.NO_IMPORTANT, Modifier.padding(16.dp)) }
        }
        if (cards.isNotEmpty()) {
            item { Text(HighwayKit.OVERVIEW, Modifier.padding(12.dp), fontWeight = FontWeight.Bold) }
            items(cards, key = { "${it.time}-${it.text}" }) { card ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            HighwayKit.cardCategories[card.category] ?: card.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(card.text)
                        Text(card.time, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        if (links.isNotEmpty()) {
            item { Text(HighwayKit.RELATED, Modifier.padding(12.dp), fontWeight = FontWeight.Bold) }
            items(links, key = { it.id }) { link ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(link.title, Modifier.padding(12.dp))
                }
            }
        }
        item { Footer() }
    }
}

@Composable
private fun Footer() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(HighwayKit.SOURCE_NOTE, style = MaterialTheme.typography.labelSmall)
        Text(HighwayKit.POINT_PREFIX, style = MaterialTheme.typography.labelSmall)
        Text(HighwayKit.ROAD_PREFIX, style = MaterialTheme.typography.labelSmall)
    }
}
