package com.dafeiyu.toolsapp.feature.tools.generate.gradient

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage

/** 弥散渐变 —— `mnb`。 */
@Composable
fun GradientScreen() {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(GradientKit.Mode.LINEAR) }
    var palette by remember { mutableStateOf(GradientKit.palettes.first()) }
    var angle by remember { mutableStateOf(45f) }

    val image = remember(mode, palette, angle) { GradientKit.render(512, mode, angle, palette) }

    GenScaffold(GradientKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = palette.name)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in GradientKit.Mode.entries) {
                FilterChip(selected = item == mode, onClick = { mode = item }, label = { Text(item.label) })
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in GradientKit.palettes) {
                FilterChip(selected = item == palette, onClick = { palette = item }, label = { Text(item.name) })
            }
        }
        Text("${GradientKit.ANGLE}：${angle.toInt()}°", style = MaterialTheme.typography.bodySmall)
        Slider(value = angle, onValueChange = { angle = it }, valueRange = 0f..360f)
        Button(
            onClick = {
                val name = "gradient_${mode.name.lowercase()}_${angle.toInt()}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(GradientKit.EXPORT) }
    }
}
