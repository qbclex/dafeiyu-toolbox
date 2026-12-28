package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 图片水印 —— `o9d`；文本/平铺/时间印章 + LSB 盲水印。 */
@Composable
fun WatermarkScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var output by remember { mutableStateOf<Bitmap?>(null) }
    var text by remember { mutableStateOf("大肥鱼工具箱") }
    var mode by remember { mutableStateOf(0) }
    var position by remember { mutableStateOf("右下") }
    var stampFormat by remember { mutableStateOf(WatermarkPresets.timeStampFormats.first()) }
    var extracted by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            bitmap = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            output = null
            extracted = null
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("图片水印") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(output ?: bitmap, "选择图片后添加水印")
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (bitmap == null) "选择图片" else "更换图片")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("文本", "平铺", "时间", "盲水印").forEachIndexed { index, label ->
                    FilterChip(selected = mode == index, onClick = { mode = index }, label = { Text(label) })
                }
            }
            when (mode) {
                0, 3 -> OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(if (mode == 3) "隐藏文本" else "水印文本") },
                    modifier = Modifier.fillMaxWidth(),
                )
                1 -> {
                    Text("防盗文案", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (preset in WatermarkPresets.tiledTexts) {
                            FilterChip(selected = text == preset, onClick = { text = preset }, label = { Text(preset.take(6)) })
                        }
                    }
                }
                2 -> {
                    Text("日期格式", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (format in WatermarkPresets.timeStampFormats) {
                            FilterChip(
                                selected = stampFormat == format,
                                onClick = { stampFormat = format },
                                label = { Text(format.label.take(4)) },
                            )
                        }
                    }
                }
            }
            if (mode == 0) {
                Text("位置", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (pos in WatermarkPresets.positions) {
                        FilterChip(selected = position == pos, onClick = { position = pos }, label = { Text(pos) })
                    }
                }
            }
            Button(
                onClick = {
                    val source = bitmap ?: return@Button
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                when (mode) {
                                    0 -> drawText(source, text, position)
                                    1 -> tileText(source, text)
                                    2 -> {
                                        val stamp = SimpleDateFormat(stampFormat.pattern, Locale.getDefault()).format(Date())
                                        drawText(source, stamp, "右下")
                                    }
                                    else -> LsbWatermark.embed(source, text)
                                }
                            }.getOrNull()
                        }
                        output = result
                        if (result == null) toast(context, "处理失败") else toast(context, "水印已生成")
                    }
                },
                enabled = bitmap != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (mode == 3) "嵌入盲水印" else "生成水印") }
            if (mode == 3) {
                TextButton(onClick = {
                    val target = output ?: return@TextButton
                    extracted = LsbWatermark.extract(target)
                    toast(context, if (extracted.isNullOrEmpty()) "未检测到盲水印" else "已提取")
                }) { Text("从当前结果提取") }
                extracted?.let { Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(12.dp)) } }
            }
            Button(
                onClick = {
                    val target = output ?: return@Button
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val bytes = ImageIo.encode(target, Bitmap.CompressFormat.PNG)
                            ImageIo.saveImage(context, "watermark_${System.currentTimeMillis()}.png", "image/png", bytes)
                        }
                        toast(context, "已保存到 下载/大肥鱼")
                    }
                },
                enabled = output != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存结果") }
        }
    }
}

private fun drawText(source: Bitmap, text: String, position: String): Bitmap {
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = (source.width / 18f).coerceAtLeast(24f)
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(4f, 1f, 1f, Color.BLACK)
    }
    val margin = paint.textSize * 0.8f
    val metrics = paint.fontMetrics
    val textWidth = paint.measureText(text)
    val textHeight = metrics.descent - metrics.ascent
    val x = when {
        position.contains("左") -> margin
        position.contains("右") -> source.width - textWidth - margin
        else -> (source.width - textWidth) / 2
    }
    val y = when {
        position.contains("上") -> margin - metrics.ascent
        position.contains("下") -> source.height - margin - metrics.descent
        else -> (source.height + textHeight) / 2
    }
    canvas.drawText(text, x, y, paint)
    return out
}

private fun tileText(source: Bitmap, text: String): Bitmap {
    val out = source.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 255, 255, 255)
        textSize = (source.width / 24f).coerceAtLeast(18f)
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.rotate(-30f, source.width / 2f, source.height / 2f)
    val stepX = paint.measureText(text) + paint.textSize * 3
    val stepY = paint.textSize * 5
    var y = -source.height.toFloat()
    while (y < source.height * 2f) {
        var x = -source.width.toFloat()
        while (x < source.width * 2f) {
            canvas.drawText(text, x, y, paint)
            x += stepX
        }
        y += stepY
    }
    return out
}
