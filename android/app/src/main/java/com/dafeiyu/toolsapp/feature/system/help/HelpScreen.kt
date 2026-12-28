package com.dafeiyu.toolsapp.feature.system.help

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 帮助屏 —— 屏入口 `ex4.c`（列表 + help.dialogItem 弹窗）。 */
@Composable
fun HelpScreen() {
    var opened by remember { mutableStateOf<HelpEntry?>(null) }
    BackHandler(enabled = opened != null) { opened = null }

    Scaffold(topBar = { TopAppBar(title = { Text("帮助") }) }) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner)) {
            HelpCenter.categories.forEach { category ->
                item(key = category) {
                    Text(
                        category,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                items(HelpCenter.byCategory(category), key = { it.question }) { entry ->
                    ListItem(
                        headlineContent = { Text(entry.question) },
                        supportingContent = {
                            Text(
                                entry.answer,
                                maxLines = 1,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { opened = entry }
                            .padding(horizontal = 4.dp),
                        trailingContent = { Text("查看") },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    opened?.let { entry ->
        AlertDialog(
            onDismissRequest = { opened = null },
            title = { Text(entry.question) },
            text = {
                Column {
                    Text(entry.answer, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { opened = null }) { Text("知道了") }
            },
        )
    }
}
