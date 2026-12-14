package com.dafeiyu.toolsapp.feature.tools.generate.sticker

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo

/** 原创贴纸 —— `bl6`/`bk2`。 */
@Composable
fun StickerWorkshopScreen() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("今日份快乐") }
    var colorIndex by remember { mutableStateOf(0) }
    var outline by remember { mutableStateOf(6f) }
    var pill by remember { mutableStateOf(true) }

    val color = StickerKit.colors[colorIndex].second
    val bitmap = remember(text, color, outline, pill) {
        if (text.isBlank()) null else buildSticker(text, color, StickerKit.clampOutline(outline), pill)
    }

    GenScaffold(StickerKit.TITLE) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "贴纸预览",
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(vertical = 8.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Text(StickerKit.EMPTY)
        }
        Text(StickerKit.NOTE, style = MaterialTheme.typography.labelSmall)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(12) },
            label = { Text(StickerKit.TEXT) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((index, item) in StickerKit.colors.withIndex()) {
                FilterChip(
                    selected = index == colorIndex,
                    onClick = { colorIndex = index },
                    label = { Text(item.first) },
                )
            }
        }
        Text("${StickerKit.OUTLINE}：${outline.toInt()}", style = MaterialTheme.typography.bodySmall)
        Slider(value = outline, onValueChange = { outline = it }, valueRange = 0f..16f, steps = 15)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(StickerKit.PILL, style = MaterialTheme.typography.bodySmall)
            Switch(checked = pill, onCheckedChange = { pill = it })
        }
        Button(
            onClick = {
                val img = bitmap ?: return@Button
                val bytes = ImageIo.encode(img, Bitmap.CompressFormat.PNG, 100)
                val name = "sticker_${text}.png"
                toast(context, if (ImageIo.saveImage(context, name, "image/png", bytes) != null) "已导出 $name" else "导出失败")
            },
            enabled = bitmap != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(StickerKit.EXPORT) }
    }
}

private fun buildSticker(text: String, color: Int, outline: Float, pill: Boolean): Bitmap {
    val size = 512
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val base = Paint(Paint.ANTI_ALIAS_FLAG)
    base.typeface = Typeface.DEFAULT_BOLD
    val stroke = Paint(base).apply {
        style = Paint.Style.STROKE
        strokeWidth = outline * 2f + 4f
        this.color = 0xFFFFFFFF.toInt()
    }
    val fill = Paint(base).apply { this.color = color }
    val textSize = StickerKit.fitTextSize(text, { s -> base.textSize = s; base.measureText(text) }, size - 96f)
    stroke.textSize = textSize
    fill.textSize = textSize
    if (pill) {
        val width = base.measureText(text) + textSize
        val height = textSize * 1.55f
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xE6FFFFFF.toInt() }
        canvas.drawRoundRect(
            (size - width) / 2f, (size - height) / 2f, (size + width) / 2f, (size + height) / 2f,
            height / 2f, height / 2f, bg,
        )
    }
    val y = size / 2f - (fill.ascent() + fill.descent()) / 2f
    val x = (size - fill.measureText(text)) / 2f
    canvas.drawText(text, x, y, stroke)
    canvas.drawText(text, x, y, fill)
    return bitmap
}
