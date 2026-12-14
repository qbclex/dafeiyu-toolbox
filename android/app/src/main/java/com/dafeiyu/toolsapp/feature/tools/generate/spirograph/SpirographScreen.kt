package com.dafeiyu.toolsapp.feature.tools.generate.spirograph

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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

/** 万花尺 —— `jm2`。 */
@Composable
fun SpirographScreen() {
    val context = LocalContext.current
    var outer by remember { mutableStateOf(8f) }
    var inner by remember { mutableStateOf(3f) }
    var pen by remember { mutableStateOf(0.85f) }
    var thickness by remember { mutableStateOf(2.5f) }
    var style by remember { mutableStateOf(SpirographKit.styles.first()) }
    var dark by remember { mutableStateOf(true) }

    val safeInner = inner.coerceAtMost(outer - 1f).coerceAtLeast(1f)
    val image = remember(outer, safeInner, pen, thickness, style, dark) {
        SpirographKit.render(outer.toInt(), safeInner.toInt(), pen, thickness, style, dark)
    }

    GenScaffold(SpirographKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = "万花尺预览")
        Text("${SpirographKit.RATIO}：${outer.toInt()} : ${safeInner.toInt()}", style = MaterialTheme.typography.bodySmall)
        Slider(value = outer, onValueChange = { outer = it; if (inner >= it) inner = it - 1f }, valueRange = 3f..16f, steps = 12)
        Slider(value = inner, onValueChange = { inner = it.coerceIn(1f, outer - 1f) }, valueRange = 1f..12f, steps = 10)
        Text("${SpirographKit.PEN}：${(pen * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = pen, onValueChange = { pen = it }, valueRange = 0.2f..1.4f)
        Text("${SpirographKit.THICKNESS}：${"%.1f".format(thickness)}", style = MaterialTheme.typography.bodySmall)
        Slider(value = thickness, onValueChange = { thickness = it }, valueRange = 1f..6f, steps = 9)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in SpirographKit.styles) {
                FilterChip(selected = item == style, onClick = { style = item }, label = { Text(item.name) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = dark, onClick = { dark = true }, label = { Text(SpirographKit.DARK) })
            FilterChip(selected = !dark, onClick = { dark = false }, label = { Text(SpirographKit.LIGHT) })
        }
        Text(SpirographKit.NOTE, style = MaterialTheme.typography.labelSmall)
        Button(
            onClick = {
                val name = "spirograph_${outer.toInt()}x${safeInner.toInt()}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(SpirographKit.EXPORT) }
    }
}
