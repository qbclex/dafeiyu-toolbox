package com.dafeiyu.toolsapp.feature.tools.color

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 配色参考 —— `zx1`：104 组三色配色，点击复制整组色值。 */
@Composable
fun ColorPaletteScreen() {
    val context = LocalContext.current

    Scaffold(topBar = { TopAppBar(title = { Text("配色参考") }) }) { inner ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(ColorPaletteData.palettes) { index, palette ->
                val hexes = palette.map { ColorCore.hexOfArgb(it.argb) }
                Card(
                    Modifier.clickable {
                        val text = hexes.joinToString(" ")
                        writeClipboardText(context, text)
                        toast(context, "已复制 $text")
                    },
                ) {
                    Column {
                        Row(Modifier.fillMaxWidth().height(72.dp)) {
                            palette.forEach { swatch ->
                                Box(
                                    Modifier.weight(1f).fillMaxSize()
                                        .background(Color(swatch.argb.toInt())),
                                )
                            }
                        }
                        Column(Modifier.padding(8.dp)) {
                            Text("配色 ${index + 1}", style = MaterialTheme.typography.labelMedium)
                            hexes.forEach { hex ->
                                Text(hex, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
