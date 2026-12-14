package com.dafeiyu.toolsapp.feature.tools.generate.solid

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
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage

/** 纯色图制作 —— `r6b`。 */
@Composable
fun SolidColorScreen() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(SolidColorKit.colors.first()) }
    var widthText by remember { mutableStateOf("1080") }
    var heightText by remember { mutableStateOf("1920") }

    val width = SolidColorKit.parseSize(widthText)
    val height = SolidColorKit.parseSize(heightText)
    val image = remember(selected, width, height) {
        if (width == null || height == null) null else SolidColorKit.render(selected.color, width, height)
    }

    GenScaffold(SolidColorKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = selected.label)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (color in SolidColorKit.colors) {
                FilterChip(
                    selected = color == selected,
                    onClick = { selected = color },
                    label = { Text(color.label) },
                )
            }
        }
        Text("${selected.label} · ${SolidColorKit.hex(selected.color)}", style = MaterialTheme.typography.labelSmall)
        OutlinedTextField(
            value = widthText,
            onValueChange = { widthText = it },
            label = { Text(SolidColorKit.WIDTH) },
            singleLine = true,
            isError = width == null,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = heightText,
            onValueChange = { heightText = it },
            label = { Text(SolidColorKit.HEIGHT) },
            singleLine = true,
            isError = height == null,
            modifier = Modifier.fillMaxWidth(),
        )
        if (image == null) Text(SolidColorKit.RANGE, style = MaterialTheme.typography.labelSmall)
        Button(
            onClick = {
                val img = image ?: return@Button
                val name = "solid_${img.width}x${img.height}.png"
                toast(context, if (saveGenImage(context, img, name)) "已导出 $name" else "导出失败")
            },
            enabled = image != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(SolidColorKit.EXPORT) }
    }
}
