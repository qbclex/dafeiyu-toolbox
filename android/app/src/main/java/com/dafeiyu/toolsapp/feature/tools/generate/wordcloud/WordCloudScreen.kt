package com.dafeiyu.toolsapp.feature.tools.generate.wordcloud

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlin.random.Random

/** 文字云 —— `fsb`/`hv`。 */
@Composable
fun WordCloudScreen() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("大肥鱼\n工具箱\n离线创作\n文字云\n海报\n灵感") }
    var palette by remember { mutableStateOf(WordCloudKit.palettes.first()) }
    var shape by remember { mutableStateOf(WordCloudKit.Shape.CIRCLE) }
    var vertical by remember { mutableStateOf(true) }
    var footer by remember { mutableStateOf("大肥鱼工具箱") }
    var salt by remember { mutableStateOf(0) }

    val parsed = remember(text) { WordCloudKit.parse(text) }
    val seed = remember(parsed.words, salt) { GenPixels.hashSeed(text) + salt }
    val bitmap = remember(parsed.words, palette, shape, vertical, footer, seed) {
        if (parsed.words.isEmpty()) null else renderCloud(parsed.words, palette, shape, vertical, footer, seed)
    }

    GenScaffold(WordCloudKit.TITLE) {
        GenBackgroundNote(WordCloudKit.SUBTITLE)
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "文字云预览",
                modifier = Modifier.fillMaxWidth().aspectRatio(9f / 11f).padding(vertical = 8.dp),
                contentScale = ContentScale.Fit,
            )
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(WordCloudKit.WORDS) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
        )
        Text(WordCloudKit.WORDS_HINT, style = MaterialTheme.typography.labelSmall)
        if (parsed.errors > 0) Text("${parsed.errors} 项格式不正确，已忽略。请检查词长和 1～100 的整数权重。")
        if (parsed.overflow > 0) Text("超出 ${WordCloudKit.MAX_WORDS} 词上限的 ${parsed.overflow} 项未加入。")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in WordCloudKit.palettes) {
                FilterChip(selected = item == palette, onClick = { palette = item }, label = { Text(item.name) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in WordCloudKit.Shape.entries) {
                FilterChip(selected = item == shape, onClick = { shape = item }, label = { Text(item.label) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(WordCloudKit.VERTICAL, style = MaterialTheme.typography.bodySmall)
            Switch(checked = vertical, onCheckedChange = { vertical = it })
        }
        OutlinedTextField(
            value = footer,
            onValueChange = { footer = it.take(30) },
            label = { Text(WordCloudKit.FOOTER) },
            placeholder = { Text(WordCloudKit.FOOTER_HINT) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val img = bitmap ?: return@Button
                    val bytes = ImageIo.encode(img, Bitmap.CompressFormat.PNG, 100)
                    toast(context, if (ImageIo.saveImage(context, "wordcloud_${salt}.png", "image/png", bytes) != null) "已导出海报" else "导出失败")
                },
                enabled = bitmap != null,
                modifier = Modifier.weight(1f),
            ) { Text(WordCloudKit.EXPORT) }
            Button(onClick = { salt = Random.nextInt(10000) }, modifier = Modifier.weight(1f)) { Text("换一种排版") }
        }
        if (bitmap == null) Text(WordCloudKit.EMPTY)
        Text(WordCloudKit.NOTE, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun GenBackgroundNote(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall)
}

private fun renderCloud(
    words: List<WordCloudKit.Word>,
    palette: WordCloudKit.Palette,
    shape: WordCloudKit.Shape,
    vertical: Boolean,
    footer: String,
    seed: Long,
): Bitmap {
    val width = 900
    val height = 1100
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFFFBF7EE.toInt())
    val placed = WordCloudKit.layout(words, width, height - 120, shape, vertical, seed)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.LEFT
    }
    for (item in placed) {
        paint.color = palette.colors[item.colorIndex % palette.colors.size]
        paint.textSize = item.size.toFloat()
        if (item.vertical) {
            var y = item.y + item.size
            for (ch in item.text) {
                canvas.drawText(ch.toString(), item.x.toFloat(), y.toFloat(), paint)
                y += item.size
            }
        } else {
            canvas.drawText(item.text, item.x.toFloat(), item.y + item.size.toFloat(), paint)
        }
    }
    if (footer.isNotBlank()) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.colors.last()
            textSize = 34f
            typeface = Typeface.DEFAULT
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(footer, (width - 48).toFloat(), (height - 48).toFloat(), footerPaint)
    }
    return bitmap
}
