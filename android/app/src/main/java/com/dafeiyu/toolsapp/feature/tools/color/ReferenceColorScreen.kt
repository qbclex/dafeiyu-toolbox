package com.dafeiyu.toolsapp.feature.tools.color

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 参考色 —— `sf9`：标准 / 中国色 / 日本色 / 美国色 / 希腊色 五类色表，点击复制色值。 */
@Composable
fun ReferenceColorScreen() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    val entries = ReferenceColorData.all[tab]

    Scaffold(topBar = { TopAppBar(title = { Text("参考色") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
                ReferenceColorData.categories.forEachIndexed { index, name ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = { Text(name) },
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(96.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(entries) { entry ->
                    val hex = ColorCore.hexOfArgb(entry.argb)
                    Column(
                        Modifier.clickable {
                            writeClipboardText(context, hex)
                            toast(context, "已复制 $hex")
                        },
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(entry.argb.toInt())),
                        )
                        Text(entry.zh, style = MaterialTheme.typography.labelMedium)
                        Text(hex, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
