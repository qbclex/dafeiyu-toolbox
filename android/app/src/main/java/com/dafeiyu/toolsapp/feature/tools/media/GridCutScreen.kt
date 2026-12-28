package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 网格切图 —— `GridCutScreen`；多规格网格 + 形状蒙版。 */
@Composable
fun GridCutScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var rows by remember { mutableStateOf(3f) }
    var cols by remember { mutableStateOf(3f) }
    var shape by remember { mutableStateOf(GridCutKit.Shape.RECT) }
    var name by remember { mutableStateOf("image") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            source = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            preview = null
        }
    }

    fun buildPreview(): Bitmap? {
        val bitmap = source ?: return null
        val pixels = ImageIo.toPixels(bitmap)
        var masked = pixels
        for (cell in GridCutKit.cells(bitmap.width, bitmap.height, rows.toInt(), cols.toInt())) {
            masked = GridCutKit.mask(masked, bitmap.width, cell, shape)
        }
        return ImageIo.fromPixels(masked, bitmap.width, bitmap.height)
    }

    Scaffold(topBar = { TopAppBar(title = { Text(GridCutKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(preview ?: source, "选择图片后切图")
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (source == null) "选择图片" else "更换图片")
            }
            Text("${GridCutKit.ROWS}：${rows.toInt()}　${GridCutKit.COLS}：${cols.toInt()}")
            Slider(value = rows, onValueChange = { rows = it }, valueRange = 1f..10f, steps = 8)
            Slider(value = cols, onValueChange = { cols = it }, valueRange = 1f..10f, steps = 8)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in GridCutKit.Shape.entries) {
                    FilterChip(selected = shape == option, onClick = { shape = option }, label = { Text(option.label) })
                }
            }
            Text(GridCutKit.summary(rows.toInt(), cols.toInt()), style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { preview = buildPreview() },
                enabled = source != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("预览") }
            Button(
                onClick = {
                    val bitmap = source ?: return@Button
                    scope.launch {
                        val count = withContext(Dispatchers.IO) {
                            var saved = 0
                            val cells = GridCutKit.cells(bitmap.width, bitmap.height, rows.toInt(), cols.toInt())
                            val pixels = ImageIo.toPixels(bitmap)
                            for (cell in cells) {
                                val masked = GridCutKit.mask(pixels, bitmap.width, cell, shape)
                                val full = ImageIo.fromPixels(masked, bitmap.width, bitmap.height)
                                val cellBitmap = Bitmap.createBitmap(full, cell.x, cell.y, cell.width, cell.height)
                                val bytes = ImageIo.encode(cellBitmap, Bitmap.CompressFormat.PNG)
                                if (ImageIo.saveImage(context, GridCutKit.fileName(name, cell), "image/png", bytes) != null) saved++
                            }
                            saved
                        }
                        toast(context, "${GridCutKit.DONE} $count 张")
                    }
                },
                enabled = source != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(GridCutKit.EXPORT) }
            if (preview != null) {
                Card(Modifier.fillMaxWidth()) {
                    Text("形状外的像素已透明化；导出为 PNG 以保留透明通道。", Modifier.padding(12.dp))
                }
            }
        }
    }
}
