package com.dafeiyu.toolsapp.feature.tools.generate.island

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage
import kotlin.random.Random

/** 等距像素小岛 —— `g87`/`zh8`。 */
@Composable
fun IsometricScreen() {
    val context = LocalContext.current
    var palette by remember { mutableStateOf(IslandKit.presets.first()) }
    var seedText by remember { mutableStateOf("7") }
    var radius by remember { mutableStateOf(9f) }
    var density by remember { mutableStateOf(0.55f) }

    val seed = remember(seedText) { GenPixels.hashSeed(seedText.ifBlank { "7" }) }
    val image = remember(palette, seed, radius, density) {
        IslandKit.render(palette, radius.toInt(), density, seed)
    }

    GenScaffold(IslandKit.TITLE) {
        GenPreview(
            image,
            Modifier.fillMaxWidth().aspectRatio(720f / 600f).padding(vertical = 8.dp),
            contentDescription = "小岛预览",
        )
        Text(IslandKit.SIZE_NOTE, style = MaterialTheme.typography.labelSmall)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in IslandKit.presets) {
                FilterChip(selected = item == palette, onClick = { palette = item }, label = { Text(item.name) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = seedText,
                onValueChange = { seedText = it },
                label = { Text(IslandKit.SEED) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { seedText = Random.nextInt(1000).toString() }) { Text("随机") }
        }
        Text("${IslandKit.RADIUS}：${radius.toInt()}", style = MaterialTheme.typography.bodySmall)
        Slider(value = radius, onValueChange = { radius = it }, valueRange = 4f..16f, steps = 11)
        Text("${IslandKit.DENSITY}：${"%.2f".format(density)}", style = MaterialTheme.typography.bodySmall)
        Slider(value = density, onValueChange = { density = it }, valueRange = 0f..1f)
        Button(
            onClick = {
                val name = "island_${palette.name}_${seedText}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(IslandKit.EXPORT) }
    }
}
