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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 图片对比 —— `vg5` 主屏 + `tg5` 并排 + `hh5` 导出；四种模式来自 `p42`。 */
@Composable
fun ImageCompareScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var a by remember { mutableStateOf<Bitmap?>(null) }
    var b by remember { mutableStateOf<Bitmap?>(null) }
    var mode by remember { mutableStateOf(ImageCompareMode.SLIDER) }
    var split by remember { mutableStateOf(0.5f) }
    var result by remember { mutableStateOf<Bitmap?>(null) }
    var psnr by remember { mutableStateOf<Double?>(null) }

    val pickA = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            a = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            result = null
            psnr = null
        }
    }
    val pickB = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            b = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            result = null
            psnr = null
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("图片对比") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { pickA.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text(if (a == null) "导入原图 A" else "更换 A")
                }
                Button(onClick = { pickB.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text(if (b == null) "导入对比图 B" else "更换 B")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (option in ImageCompareMode.entries) {
                    FilterChip(selected = mode == option, onClick = { mode = option }, label = { Text(option.label) })
                }
            }
            if (mode == ImageCompareMode.SLIDER) {
                Text("分割位置：${(split * 100).toInt()}%")
                Slider(value = split, onValueChange = { split = it })
            }
            PreviewImage(
                when (mode) {
                    ImageCompareMode.SIDE_BY_SIDE -> a
                    else -> result ?: a
                },
                "分别导入原图 A 与对比图 B",
            )
            if (mode == ImageCompareMode.SIDE_BY_SIDE && b != null) {
                PreviewImage(b, "")
            }
            Button(
                onClick = {
                    val first = a ?: return@Button
                    val second = b ?: return@Button
                    scope.launch {
                        val (image, value) = withContext(Dispatchers.IO) {
                            val w = minOf(first.width, second.width)
                            val h = minOf(first.height, second.height)
                            val pa = ImageIo.toPixels(first)
                            val pb = ImageIo.toPixels(second)
                            val commonA = truncate(pa, first.width, w, h)
                            val commonB = truncate(pb, second.width, w, h)
                            val composed = when (mode) {
                                ImageCompareMode.SLIDER -> composeSplit(pa, pb, first.width, first.height, second, split)
                                ImageCompareMode.OVERLAY -> composeOverlay(commonA, commonB, w, h)
                                ImageCompareMode.DIFF_MAP ->
                                    ImageIo.fromPixels(ImageFilterKit.diffHeat(commonA, commonB), w, h)
                                ImageCompareMode.SIDE_BY_SIDE -> first
                            }
                            composed to ImageFilterKit.psnr(commonA, commonB)
                        }
                        result = image
                        psnr = value
                    }
                },
                enabled = a != null && b != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("生成对比") }
            psnr?.let {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${ImageFilterKit.PSNR_LABEL}：${ImageFilterKit.psnrText(it)}")
                        Text(
                            "差异越大 PSNR 越低；完全一致时为 ∞ dB。",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

private fun composeSplit(a: IntArray, b: IntArray, width: Int, height: Int, second: Bitmap, split: Float): Bitmap {
    val out = a.copyOf()
    val boundary = (width * split).toInt()
    for (y in 0 until height) {
        for (x in boundary until width) {
            val i = y * width + x
            val j = y * second.width + x
            if (i in out.indices && j in b.indices) out[i] = b[j]
        }
    }
    return ImageIo.fromPixels(out, width, height)
}

private fun truncate(pixels: IntArray, width: Int, targetWidth: Int, targetHeight: Int): IntArray {
    val out = IntArray(targetWidth * targetHeight)
    for (y in 0 until targetHeight) {
        for (x in 0 until targetWidth) out[y * targetWidth + x] = pixels[y * width + x]
    }
    return out
}

private fun composeOverlay(a: IntArray, b: IntArray, width: Int, height: Int): Bitmap {
    val out = IntArray(width * height)
    for (i in out.indices) {
        val ca = if (i < a.size) a[i] else 0
        val cb = if (i < b.size) b[i] else 0
        val r = (((ca ushr 16) and 0xFF) + ((cb ushr 16) and 0xFF)) / 2
        val g = (((ca ushr 8) and 0xFF) + ((cb ushr 8) and 0xFF)) / 2
        val bl = ((ca and 0xFF) + (cb and 0xFF)) / 2
        out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }
    return ImageIo.fromPixels(out, width, height)
}
