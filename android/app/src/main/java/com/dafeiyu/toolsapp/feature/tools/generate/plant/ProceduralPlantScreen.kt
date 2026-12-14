package com.dafeiyu.toolsapp.feature.tools.generate.plant

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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

/** 程序植物 —— `jm2`。 */
@Composable
fun ProceduralPlantScreen() {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(PlantKit.Mode.TREE) }
    var lean by remember { mutableStateOf(PlantKit.Lean.UPRIGHT) }
    var palette by remember { mutableStateOf(PlantKit.palettes.first()) }
    var layers by remember { mutableStateOf(8f) }
    var seedText by remember { mutableStateOf("3") }

    val seed = remember(seedText) { GenPixels.hashSeed(seedText.ifBlank { "3" }) }
    val image = remember(mode, lean, palette, layers, seed) {
        PlantKit.render(mode, lean, layers.toInt(), palette, seed)
    }

    GenScaffold(PlantKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = "植物预览")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in PlantKit.Mode.entries) {
                FilterChip(selected = item == mode, onClick = { mode = item }, label = { Text(item.label) })
            }
        }
        Text(PlantKit.GROWTH, style = MaterialTheme.typography.labelSmall)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in PlantKit.Lean.entries) {
                FilterChip(selected = item == lean, onClick = { lean = item }, label = { Text(item.label) })
            }
        }
        Text(PlantKit.PALETTE, style = MaterialTheme.typography.labelSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in PlantKit.palettes) {
                FilterChip(selected = item == palette, onClick = { palette = item }, label = { Text(item.name) })
            }
        }
        Text("${PlantKit.LAYERS}：${layers.toInt()}", style = MaterialTheme.typography.bodySmall)
        Slider(value = layers, onValueChange = { layers = it }, valueRange = 3f..12f, steps = 8)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = seedText,
                onValueChange = { seedText = it },
                label = { Text(PlantKit.SEED) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { seedText = Random.nextInt(1000).toString() }) { Text("随机") }
        }
        Text(PlantKit.NOTE, style = MaterialTheme.typography.labelSmall)
        Button(
            onClick = {
                val name = "plant_${mode.name.lowercase()}_${seedText}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(PlantKit.EXPORT) }
    }
}
