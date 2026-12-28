package com.dafeiyu.toolsapp.feature.tools.color

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 色卡参考 —— `zx5` / `rc8`：按主题分组的五色卡，点击查看每色色值。 */
@Composable
fun PaletteCardScreen() {
    val context = LocalContext.current
    val categories = PaletteCardData.categories
    var tab by remember { mutableStateOf(0) }
    var detail by remember { mutableStateOf<PaletteCardData.Card?>(null) }
    BackHandler(enabled = detail != null) { detail = null }
    val cards = PaletteCardData.cards.filter { it.category == categories[tab] }

    Scaffold(topBar = { TopAppBar(title = { Text("色卡参考") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
                categories.forEachIndexed { index, name ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = { Text(name) },
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(cards) { card ->
                    Card(Modifier.clickable { detail = card }) {
                        Column {
                            Row(Modifier.fillMaxWidth().height(64.dp)) {
                                card.colors.forEach { color ->
                                    Box(
                                        Modifier.weight(1f).fillMaxSize()
                                            .background(Color(color.toInt())),
                                    )
                                }
                            }
                            Column(Modifier.padding(8.dp)) {
                                Text(
                                    card.nameZh,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(card.nameEn, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    val shown = detail
    if (shown != null) {
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text("${shown.nameZh} ${shown.nameEn}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shown.colors.forEachIndexed { index, color ->
                        val hex = ColorCore.hexOfArgb(color)
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                writeClipboardText(context, hex)
                                toast(context, "已复制 $hex")
                            },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(RoundedCornerShape(6.dp))
                                    .background(Color(color.toInt())),
                            )
                            Text("${index + 1}色", modifier = Modifier.weight(1f))
                            Text(hex, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detail = null }) { Text("关闭") }
            },
        )
    }
}
