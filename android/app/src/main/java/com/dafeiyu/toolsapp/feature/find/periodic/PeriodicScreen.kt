package com.dafeiyu.toolsapp.feature.find.periodic

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 元素周期表 —— `mn8.a`；118 元素离线数据 + 搜索 + 属性弹窗。 */
@Composable
fun PeriodicScreen() {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Element?>(null) }
    BackHandler(enabled = selected != null) { selected = null }
    val results = remember(query) { PeriodicKit.search(query) }

    Scaffold(topBar = { TopAppBar(title = { Text(PeriodicKit.TITLE) }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(horizontal = 12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(PeriodicKit.SEARCH_HINT) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            if (query.isNotBlank()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    if (results.isEmpty()) {
                        Text(PeriodicKit.EMPTY, Modifier.padding(16.dp))
                    } else {
                        for (element in results) {
                            Card(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .clickable { selected = element },
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${element.number} · ${element.symbol}  ${element.name}")
                                    Text(element.category, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            } else {
                val rows = remember { PeriodicKit.all().groupBy { it.ypos }.toSortedMap() }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    rows.forEach { (_, row) ->
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (element in row.sortedBy { it.xpos }) {
                                ElementCell(element) { selected = element }
                            }
                        }
                    }
                    Text(
                        PeriodicKit.SOURCE_NOTE,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
        }
    }

    selected?.let { element ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("${element.symbol} · ${element.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${element.nameEn} ｜ 序数 ${element.number}")
                    Text("相对原子质量 ${PeriodicKit.mass(element)}")
                    for ((label, value) in PeriodicKit.propertyLines(element)) {
                        Text("$label：$value")
                    }
                    if (element.summary.isNotBlank()) Text(element.summary)
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text(PeriodicKit.CANCEL) }
            },
        )
    }
}

@Composable
private fun ElementCell(element: Element, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 52.dp, height = 56.dp)
            .background(Color(PeriodicKit.categoryColor(element.category)), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${element.number}", fontSize = 8.sp)
            Text(element.symbol, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(element.name, fontSize = 8.sp, maxLines = 1)
        }
    }
}
