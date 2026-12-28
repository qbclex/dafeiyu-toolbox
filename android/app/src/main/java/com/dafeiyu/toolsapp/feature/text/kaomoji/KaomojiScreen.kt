package com.dafeiyu.toolsapp.feature.text.kaomoji

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 颜文字屏 —— `nw5.a`：14 组分类 + 点击复制。 */
@Composable
fun KaomojiScreen() {
    val context = LocalContext.current
    var group by remember { mutableStateOf(KaomojiCatalog.groups.first()) }

    Scaffold(topBar = { TopAppBar(title = { Text("颜文字") }) }) { inner ->
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().padding(inner)) {
            LazyRow(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(KaomojiCatalog.groups) { candidate ->
                    FilterChip(
                        selected = candidate == group,
                        onClick = { group = candidate },
                        label = { Text(candidate.name) },
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(group.items) { text ->
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .clickable {
                                writeClipboardText(context, text)
                                toast(context, "已复制")
                            }
                            .padding(8.dp),
                    )
                }
            }
        }
    }
}
