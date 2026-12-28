package com.dafeiyu.toolsapp.feature.tools.generate.ascii

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 字符画生成 —— `mv1`。 */
@Composable
fun AsciiArtScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AsciiKit.Mode.STANDARD) }
    var ascii by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                val bitmap = ImageIo.loadBitmap(context, picked, 800) ?: return@withContext ""
                val pixels = ImageIo.toPixels(bitmap)
                AsciiKit.toAscii(pixels, bitmap.width, bitmap.height, mode, 90)
            }
            if (text.isEmpty()) toast(context, AsciiKit.LOAD_FAIL) else ascii = text
        }
    }

    GenScaffold(AsciiKit.TITLE) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in AsciiKit.Mode.entries) {
                FilterChip(
                    selected = item == mode,
                    onClick = {
                        mode = item
                        ascii = ""
                    },
                    label = { Text(item.label) },
                )
            }
        }
        Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (ascii.isEmpty()) "选择图片" else "更换图片")
        }
        if (ascii.isEmpty()) {
            Text(AsciiKit.EMPTY, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            Card(Modifier.fillMaxWidth()) {
                SelectionContainer {
                    Text(
                        ascii,
                        fontSize = 6.sp,
                        lineHeight = 6.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(8.dp).heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState()),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(ascii))
                        toast(context, "已复制字符画")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(AsciiKit.COPY) }
                Button(
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                val bytes = ascii.toByteArray(Charsets.UTF_8)
                                ImageIo.saveImage(context, "ascii_art.txt", "text/plain", bytes) != null
                            }
                            toast(context, if (ok) "已导出字符画文本" else "导出失败")
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("保存文本") }
            }
            Button(
                onClick = {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            val poster = renderPoster(ascii)
                            val bytes = ImageIo.encode(poster, Bitmap.CompressFormat.PNG, 100)
                            ImageIo.saveImage(context, "ascii_poster.png", "image/png", bytes) != null
                        }
                        toast(context, if (ok) "已导出终端海报" else "导出失败")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(AsciiKit.POSTER) }
            Text("${AsciiKit.lineCount(ascii)} 行", style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun renderPoster(ascii: String): Bitmap {
    val lines = ascii.lines().take(200)
    val cellW = 12
    val cellH = 20
    val padding = 40
    val width = (lines.maxOfOrNull { it.length } ?: 1) * cellW + padding * 2
    val height = lines.size * cellH + padding * 2
    val bitmap = Bitmap.createBitmap(width.coerceAtLeast(320), height.coerceAtLeast(320), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF070A08.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF7CFF9B.toInt()
        textSize = 18f
        typeface = Typeface.MONOSPACE
    }
    lines.forEachIndexed { index, line ->
        canvas.drawText(line, padding.toFloat(), padding + index * cellH.toFloat() + 16f, paint)
    }
    return bitmap
}
