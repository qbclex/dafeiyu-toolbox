package com.dafeiyu.toolsapp.feature.tools.generate.texture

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

/** 噪声纹理 —— `mnb`。 */
@Composable
fun TextureScreen() {
    val context = LocalContext.current
    var preset by remember { mutableStateOf(TextureKit.presets.first()) }
    var seedText by remember { mutableStateOf("12") }

    val seed = remember(seedText) { GenPixels.hashSeed(seedText.ifBlank { "12" }) }
    val image = remember(preset, seed) { TextureKit.render(512, preset, seed) }

    GenScaffold(TextureKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = preset.name)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in TextureKit.presets) {
                FilterChip(selected = item == preset, onClick = { preset = item }, label = { Text(item.name) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = seedText,
                onValueChange = { seedText = it },
                label = { Text(TextureKit.SEED) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { seedText = Random.nextInt(1000).toString() }) { Text("随机") }
        }
        Text(preset.mode.label, style = MaterialTheme.typography.labelSmall)
        Button(
            onClick = {
                val name = "texture_${preset.name}_${seedText}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(TextureKit.EXPORT) }
    }
}
