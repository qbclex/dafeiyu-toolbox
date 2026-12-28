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
import androidx.compose.runtime.LaunchedEffect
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

/** 图片压缩 —— `wc5`；质量压缩 / 目标 KB 两条主路径。 */
@Composable
fun ImageCompressScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var name by remember { mutableStateOf("image") }
    var targetKb by remember { mutableStateOf(200f) }
    var quality by remember { mutableStateOf(85f) }
    var format by remember { mutableStateOf(ImageCompressor.Format.JPEG) }
    var byTarget by remember { mutableStateOf(true) }
    var originalSize by remember { mutableStateOf(0) }
    var resultText by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            bitmap = loaded
            name = "image"
            originalSize = loaded?.let { ImageIo.encode(it, Bitmap.CompressFormat.JPEG, 95).size } ?: 0
            resultText = null
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("图片压缩") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(bitmap, "选择图片后进行压缩")
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (bitmap == null) "选择图片" else "更换图片")
            }
            if (bitmap != null) {
                Text("原始体积（JPEG 95）：${ImageIo.sizeText(originalSize)}", style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = byTarget, onClick = { byTarget = true }, label = { Text(ImageCompressor.Strategy.TARGET_SIZE.label) })
                FilterChip(selected = !byTarget, onClick = { byTarget = false }, label = { Text(ImageCompressor.Strategy.QUALITY.label) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in ImageCompressor.Format.entries) {
                    FilterChip(selected = format == option, onClick = { format = option }, label = { Text(option.label) })
                }
            }
            if (byTarget) {
                Text("目标体积：${targetKb.toInt()} KB")
                Slider(value = targetKb, onValueChange = { targetKb = it }, valueRange = 1f..2048f)
            } else {
                Text("画质：${quality.toInt()}")
                Slider(value = quality, onValueChange = { quality = it }, valueRange = 5f..100f)
            }
            Button(
                onClick = {
                    val source = bitmap ?: return@Button
                    scope.launch {
                        val text = withContext(Dispatchers.IO) {
                            runCatching {
                                val result = if (byTarget) {
                                    ImageCompressor.compressToTarget(source, format, targetKb.toInt(), quality.toInt())
                                } else {
                                    ImageCompressor.compressByQuality(source, format, quality.toInt())
                                }
                                val saved = ImageIo.saveImage(context, "$name.${format.extension}", format.mimeType, result.bytes)
                                val detail = "压缩后 ${ImageIo.sizeText(result.bytes.size)} · ${result.width}×${result.height}"
                                if (saved != null) "$detail\n已保存到 下载/大肥鱼" else detail
                            }.getOrElse { it.message ?: "压缩失败" }
                        }
                        resultText = text
                        toast(context, "压缩完成")
                    }
                },
                enabled = bitmap != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("开始压缩") }
            resultText?.let {
                Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(12.dp)) }
            }
        }
    }
}
