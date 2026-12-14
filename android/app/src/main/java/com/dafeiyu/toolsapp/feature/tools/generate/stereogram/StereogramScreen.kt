package com.dafeiyu.toolsapp.feature.tools.generate.stereogram

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage
import kotlin.random.Random

/** 隐藏立体图 —— `bl6`/`hv`/`u88`。 */
@Composable
fun StereogramScreen() {
    val context = LocalContext.current
    var shape by remember { mutableStateOf(StereogramKit.Shape.HEART) }
    var spacing by remember { mutableStateOf(64f) }
    var parallax by remember { mutableStateOf(0.55f) }
    var showDepth by remember { mutableStateOf(false) }
    var salt by remember { mutableStateOf(0) }

    val image = remember(shape, spacing, parallax, showDepth, salt) {
        StereogramKit.render(640, 480, shape, spacing.toInt(), parallax, 99L + salt, showDepth)
    }

    GenScaffold(StereogramKit.TITLE) {
        GenPreview(
            image,
            Modifier.fillMaxWidth().aspectRatio(640f / 480f).padding(vertical = 8.dp),
            contentDescription = "立体图预览",
        )
        Text(StereogramKit.NOTE + "${spacing.toInt()} px" + if (showDepth) "" else StereogramKit.NO_PATTERN,
            style = MaterialTheme.typography.labelSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in StereogramKit.Shape.entries) {
                FilterChip(selected = item == shape, onClick = { shape = item }, label = { Text(item.label) })
            }
        }
        Text("${StereogramKit.SPACING}：${spacing.toInt()} px", style = MaterialTheme.typography.bodySmall)
        Slider(value = spacing, onValueChange = { spacing = it }, valueRange = 40f..140f, steps = 9)
        Text("${StereogramKit.PARALLAX}：${"%.2f".format(parallax)}", style = MaterialTheme.typography.bodySmall)
        Slider(value = parallax, onValueChange = { parallax = it }, valueRange = 0.1f..1f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(StereogramKit.CHECK_DEPTH, style = MaterialTheme.typography.bodySmall)
            Switch(checked = showDepth, onCheckedChange = { showDepth = it })
        }
        Text(if (showDepth) StereogramKit.DEPTH_NOTE else StereogramKit.GUIDE, style = MaterialTheme.typography.labelSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val name = if (showDepth) "stereogram_depth.png" else "stereogram_${shape.name.lowercase()}.png"
                    toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
                },
                modifier = Modifier.weight(1f),
            ) { Text(StereogramKit.EXPORT) }
            Button(onClick = { salt = Random.nextInt(10000) }, modifier = Modifier.weight(1f)) { Text("重新布点") }
        }
    }
}
