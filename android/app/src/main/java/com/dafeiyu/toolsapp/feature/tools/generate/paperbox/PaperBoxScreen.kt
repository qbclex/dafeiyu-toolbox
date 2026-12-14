package com.dafeiyu.toolsapp.feature.tools.generate.paperbox

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage

/** 纸盒展开图 —— `g87`/`zh8`。 */
@Composable
fun PaperBoxScreen() {
    val context = LocalContext.current
    var width by remember { mutableStateOf(80f) }
    var depth by remember { mutableStateOf(60f) }
    var height by remember { mutableStateOf(40f) }

    val w = PaperBoxKit.clamp(width.toInt())
    val d = PaperBoxKit.clamp(depth.toInt())
    val h = PaperBoxKit.clamp(height.toInt())
    val image = remember(w, d, h) { PaperBoxKit.render(w, d, h) }

    GenScaffold(PaperBoxKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = "纸盒展开预览")
        Text(PaperBoxKit.sizeText(w, d, h), style = MaterialTheme.typography.bodySmall)
        Text("${PaperBoxKit.WIDTH}：$w", style = MaterialTheme.typography.bodySmall)
        Slider(value = width, onValueChange = { width = it }, valueRange = 10f..150f, steps = 139)
        Text("${PaperBoxKit.DEPTH}：$d", style = MaterialTheme.typography.bodySmall)
        Slider(value = depth, onValueChange = { depth = it }, valueRange = 10f..150f, steps = 139)
        Text("${PaperBoxKit.HEIGHT}：$h", style = MaterialTheme.typography.bodySmall)
        Slider(value = height, onValueChange = { height = it }, valueRange = 10f..150f, steps = 139)
        OutlinedTextField(
            value = PaperBoxKit.TAB,
            onValueChange = {},
            label = { Text("胶舌") },
            readOnly = true,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(PaperBoxKit.RANGE_NOTE, style = MaterialTheme.typography.labelSmall)
        Text(PaperBoxKit.PRINT_NOTE, style = MaterialTheme.typography.labelSmall)
        Button(
            onClick = {
                val name = "paperbox_${w}x${d}x${h}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(PaperBoxKit.EXPORT) }
    }
}
