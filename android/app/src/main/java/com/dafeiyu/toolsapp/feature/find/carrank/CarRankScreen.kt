package com.dafeiyu.toolsapp.feature.find.carrank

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.find.findHttpGet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 汽车排行 —— `ai1` 解析 + `ci1` 分类；汽车之家 carext 接口。 */
@Composable
fun CarRankScreen() {
    var power by remember { mutableStateOf(CarRankKit.POWER_SALES) }
    var category by remember { mutableStateOf(CarRankKit.categories.first()) }
    var price by remember { mutableStateOf(CarRankKit.prices.first()) }
    var origin by remember { mutableStateOf(CarRankKit.origins.first()) }
    var items by remember { mutableStateOf<List<CarSeries>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(power, category, price, origin, reload) {
        loading = true
        error = null
        try {
            val url = CarRankKit.url(1, power, category.typeId, price.typeId, origin.typeId)
            val text = withContext(Dispatchers.IO) { findHttpGet(url, CarRankKit.UA) }
            val page = CarRankKit.parse(text)
            if (page == null) error = CarRankKit.LOAD_FAIL else items = page.items
        } catch (e: Exception) {
            error = e.message ?: CarRankKit.LOAD_FAIL
        } finally {
            loading = false
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(CarRankKit.TITLE) }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            TabRow(selectedTabIndex = if (power == CarRankKit.POWER_SALES) 0 else 1) {
                Tab(
                    selected = power == CarRankKit.POWER_SALES,
                    onClick = { power = CarRankKit.POWER_SALES },
                    text = { Text(CarRankKit.TAB_SALES) },
                )
                Tab(
                    selected = power == CarRankKit.POWER_ATTENTION,
                    onClick = { power = CarRankKit.POWER_ATTENTION },
                    text = { Text(CarRankKit.TAB_ATTENTION) },
                )
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (item in CarRankKit.categories) {
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item.label) },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (item in CarRankKit.prices) {
                    FilterChip(
                        selected = price == item,
                        onClick = { price = item },
                        label = { Text(item.label) },
                    )
                }
                for (item in CarRankKit.origins) {
                    FilterChip(
                        selected = origin == item,
                        onClick = { origin = item },
                        label = { Text(item.label) },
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
                items.isEmpty() -> Text(CarRankKit.EMPTY, Modifier.padding(16.dp))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(items, key = { it.id.ifBlank { it.name } }) { car ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    car.rankLabel,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(car.name, fontWeight = FontWeight.SemiBold)
                                    Text(car.price, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(car.rightText)
                            }
                        }
                    }
                    item {
                        Text(
                            CarRankKit.SOURCE,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}
