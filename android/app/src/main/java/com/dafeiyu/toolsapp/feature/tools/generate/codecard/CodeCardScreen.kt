package com.dafeiyu.toolsapp.feature.tools.generate.codecard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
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

/** 代码画报 —— `vv1`。 */
@Composable
fun CodePreviewCardScreen() {
    val context = LocalContext.current
    var code by remember { mutableStateOf(CodeCardKit.defaultCode()) }
    var fileName by remember { mutableStateOf("Main.kt") }
    var theme by remember { mutableStateOf(CodeCardKit.themes.first()) }

    val bitmap = remember(code, fileName, theme) {
        renderCodeCard(code.take(2000), fileName.ifBlank { "Main.kt" }, theme)
    }

    GenScaffold(CodeCardKit.TITLE) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "代码卡片预览",
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentScale = ContentScale.Fit,
        )
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text(CodeCardKit.CODE) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 220.dp),
        )
        OutlinedTextField(
            value = fileName,
            onValueChange = { fileName = it },
            label = { Text(CodeCardKit.FILE_NAME) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (item in CodeCardKit.themes) {
                FilterChip(selected = item == theme, onClick = { theme = item }, label = { Text(item.name) })
            }
        }
        Button(
            onClick = {
                val bytes = ImageIo.encode(bitmap, Bitmap.CompressFormat.PNG, 100)
                val name = "codecard_${fileName.ifBlank { "Main.kt" }}.png"
                toast(context, if (ImageIo.saveImage(context, name, "image/png", bytes) != null) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(CodeCardKit.EXPORT) }
    }
}

private fun renderCodeCard(code: String, fileName: String, theme: CodeCardKit.Theme): Bitmap {
    val width = 1080
    val header = 96
    val padding = 44
    val lineHeight = 48
    val lines = CodeCardKit.tokenize(code).take(40)
    val height = (header + padding + lines.size * lineHeight + padding).coerceAtLeast(420)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.bg }
    canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 30f, 30f, bg)

    val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    val dots = intArrayOf(0xFFFF5F57.toInt(), 0xFFFEBC2E.toInt(), 0xFF28C840.toInt())
    for (i in dots.indices) {
        dot.color = dots[i]
        canvas.drawCircle(64f + i * 42f, 52f, 13f, dot)
    }
    val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.comment
        textSize = 30f
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(fileName, width / 2f, 63f, title)
    val sep = Paint().apply { color = theme.comment; alpha = 46 }
    canvas.drawRect(0f, header.toFloat(), width.toFloat(), header + 2f, sep)

    val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.comment
        textSize = 27f
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.RIGHT
    }
    val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 29f
        typeface = Typeface.MONOSPACE
    }
    val keywordPaint = Paint(codePaint).apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
    val maxX = width - padding
    var y = header + padding + 30f
    lines.forEachIndexed { index, tokens ->
        canvas.drawText((index + 1).toString(), padding + 46f, y, numberPaint)
        var x = padding + 84f
        for (token in tokens) {
            val paint = if (token.kind == CodeCardKit.Kind.KEYWORD) keywordPaint else codePaint
            paint.color = CodeCardKit.colorFor(theme, token.kind)
            val w = paint.measureText(token.text)
            if (x + w > maxX) break
            canvas.drawText(token.text, x, y, paint)
            x += w
        }
        y += lineHeight
    }
    return bitmap
}
