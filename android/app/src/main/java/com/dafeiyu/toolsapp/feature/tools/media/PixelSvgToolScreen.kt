package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 像素转 SVG —— `PixelSvgTool`；块平均色 → <rect>，可复制源码或保存 .svg。 */
@Composable
fun PixelSvgToolScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var block by remember { mutableStateOf(8f) }
    var svg by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var rects by remember { mutableStateOf(0) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        scope.launch {
            bitmap = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, picked, 1024) }
            svg = ""
            preview = null
            rects = 0
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(PixelSvgKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(preview ?: bitmap, PixelSvgKit.EMPTY)
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (bitmap == null) "选择图片" else "更换图片")
            }
            Text("${PixelSvgKit.BLOCK_SIZE}：${block.toInt()} px", style = MaterialTheme.typography.bodySmall)
            Slider(value = block, onValueChange = { block = it }, valueRange = 2f..64f, steps = 30)
            Button(
                onClick = {
                    val source = bitmap ?: return@Button
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { buildMosaic(source, block.toInt()) }
                        svg = result.first
                        preview = result.second
                        rects = result.third
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = bitmap != null,
            ) { Text(PixelSvgKit.GENERATE) }
            if (svg.isNotEmpty()) {
                Text("${PixelSvgKit.RECTS}：$rects · ${ImageIo.sizeText(svg.toByteArray().size)}", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(svg))
                            toast(context, "已复制源码")
                        },
                    ) { Text(PixelSvgKit.COPY) }
                    TextButton(
                        onClick = {
                            scope.launch {
                                val name = "pixel_${block.toInt()}px.svg"
                                val saved = withContext(Dispatchers.IO) { ImageIo.saveText(context, name, svg) }
                                toast(context, if (saved != null) "已保存 $name" else "保存失败")
                            }
                        },
                    ) { Text("保存 SVG") }
                }
                Card(Modifier.fillMaxWidth()) {
                    SelectionContainer {
                        Text(
                            svg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp).heightIn(max = 260.dp).verticalScroll(rememberScrollState()),
                        )
                    }
                }
                Text(PixelSvgKit.NODE_NOTE, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun buildMosaic(bitmap: Bitmap, block: Int): Triple<String, Bitmap, Int> {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = ImageIo.toPixels(bitmap)
    val blocks = PixelSvgKit.quantize(pixels, width, height, block)
    val svg = PixelSvgKit.buildSvg(width, height, blocks)
    val canvasBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(canvasBitmap)
    val paint = Paint()
    for (b in blocks) {
        paint.color = b.color
        canvas.drawRect(b.x.toFloat(), b.y.toFloat(), (b.x + b.size).toFloat(), (b.y + b.size).toFloat(), paint)
    }
    return Triple(svg, canvasBitmap, blocks.size)
}
