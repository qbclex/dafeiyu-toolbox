package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 图像直方图 —— `hx9`；五通道 + 溢出比例 + 主色卡。 */
@Composable
fun ImageHistogramScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var histogram by remember { mutableStateOf<HistogramKit.Histogram?>(null) }
    var channel by remember { mutableStateOf(HistogramKit.Channel.LUMA) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            bitmap = loaded
            histogram = loaded?.let {
                val pixels = ImageIo.toPixels(it)
                withContext(Dispatchers.Default) { HistogramKit.compute(pixels) }
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(HistogramKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(bitmap, HistogramKit.EMPTY)
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (bitmap == null) "选择图片" else "更换图片")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (item in HistogramKit.Channel.entries) {
                    FilterChip(selected = channel == item, onClick = { channel = item }, label = { Text(item.label) })
                }
            }
            val data = histogram
            if (data != null) {
                val values = HistogramKit.channel(data, channel)
                val peak = HistogramKit.peak(values).coerceAtLeast(1)
                val barColor = when (channel) {
                    HistogramKit.Channel.RED -> Color(0xFFFF5252)
                    HistogramKit.Channel.GREEN -> Color(0xFF66BB6A)
                    HistogramKit.Channel.BLUE -> Color(0xFF42A5F5)
                    HistogramKit.Channel.ALPHA -> Color(0xFFBDBDBD)
                    HistogramKit.Channel.LUMA -> Color(0xFFFFD54F)
                }
                Box(Modifier.fillMaxWidth().height(180.dp).background(Color(0xFF101010))) {
                    Canvas(Modifier.fillMaxSize()) {
                        val step = size.width / 256f
                        for (i in 0..255) {
                            val ratio = values[i].toFloat() / peak
                            val h = size.height * ratio
                            drawLine(
                                color = barColor,
                                start = Offset(i * step, size.height),
                                end = Offset(i * step, size.height - h),
                                strokeWidth = step.coerceAtLeast(1f),
                            )
                        }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val total = bitmap?.let { it.width * it.height } ?: 0
                        Text("${HistogramKit.HIGHLIGHT}：${data.highlightClipped}（${HistogramKit.ratioText(HistogramKit.overflowRatio(data.highlightClipped, total))}）")
                        Text("${HistogramKit.SHADOW}：${data.shadowClipped}（${HistogramKit.ratioText(HistogramKit.overflowRatio(data.shadowClipped, total))}）")
                        Text("${HistogramKit.PIXEL_COUNT}：$total")
                    }
                }
                Text(HistogramKit.DOMINANT, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (color in data.dominant) {
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(44.dp).background(Color(color.color)),
                            )
                            Text(
                                HistogramKit.ratioText(color.ratio),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                Text(HistogramKit.OVERFLOW_NOTE, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
