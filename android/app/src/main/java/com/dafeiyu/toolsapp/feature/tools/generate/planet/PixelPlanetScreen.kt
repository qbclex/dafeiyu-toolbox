package com.dafeiyu.toolsapp.feature.tools.generate.planet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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

/** 像素星球 —— `sm2`。 */
@Composable
fun PixelPlanetScreen() {
    val context = LocalContext.current
    var seedText by remember { mutableStateOf("42") }
    var ring by remember { mutableStateOf(true) }
    var size by remember { mutableStateOf(512f) }

    val seed = remember(seedText) { GenPixels.hashSeed(seedText.ifBlank { "42" }) }
    val image = remember(seed, ring, size) { PlanetKit.render(size.toInt(), seed, ring) }

    GenScaffold(PlanetKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = "星球预览")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = seedText,
                onValueChange = { seedText = it },
                label = { Text(PlanetKit.SEED) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { seedText = Random.nextInt(10000).toString() }) { Text("随机") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(PlanetKit.RING, style = MaterialTheme.typography.bodySmall)
            Switch(checked = ring, onCheckedChange = { ring = it })
        }
        Text("${PlanetKit.SIZE}：${size.toInt()} px", style = MaterialTheme.typography.bodySmall)
        Slider(value = size, onValueChange = { size = it }, valueRange = 256f..1024f, steps = 3)
        Button(
            onClick = {
                val name = "planet_${seedText}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(PlanetKit.EXPORT) }
    }
}
