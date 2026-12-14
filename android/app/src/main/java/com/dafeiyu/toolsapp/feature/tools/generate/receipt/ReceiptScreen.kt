package com.dafeiyu.toolsapp.feature.tools.generate.receipt

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import java.math.BigDecimal

@Composable
fun FunReceiptScreen() {
    val context = LocalContext.current
    var title by remember { mutableStateOf("一杯好心情") }
    var itemsText by remember {
        mutableStateOf(
            "一杯慢下来的时间 | 12.50\n路边捡到的好心情 | 0\n和朋友多聊五分钟\n一场刚刚好的晚风 | 6.80",
        )
    }
    var dateText by remember { mutableStateOf("2026-11-14") }
    var footer by remember { mutableStateOf("把普通的一天，装进一点想象。") }

    val parsed = remember(itemsText) { ReceiptKit.parse(itemsText) }
    val ok = parsed.items.isNotEmpty() && parsed.errors.isEmpty() &&
        title.isNotBlank() && title.length <= 40 && footer.length <= 80
    val bitmap = remember(title, itemsText, dateText, footer, ok) {
        if (ok) renderReceipt(title.trim(), dateText.trim(), footer.trim(), parsed) else null
    }

    GenScaffold(ReceiptKit.TITLE) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 40) title = it },
                label = { Text("${ReceiptKit.NAME} · ${ReceiptKit.NAME_HINT}") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = itemsText,
                onValueChange = { itemsText = it },
                label = { Text(ReceiptKit.ITEMS) },
                supportingText = { Text(ReceiptKit.ITEMS_HINT) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 5,
            )
            Text(ReceiptKit.ITEMS_SAMPLE, style = MaterialTheme.typography.bodySmall)
            parsed.errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
            if (parsed.items.isNotEmpty() && parsed.errors.isEmpty()) {
                Text(
                    "虚构合计：" + ReceiptKit.format(parsed.total),
                    fontWeight = FontWeight.Medium,
                )
            }
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text(ReceiptKit.DATE) },
                supportingText = { Text(ReceiptKit.DATE_HINT) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = footer,
                onValueChange = { if (it.length <= 80) footer = it },
                label = { Text("${ReceiptKit.FOOTER} · ${ReceiptKit.FOOTER_HINT}") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            if (!ok) {
                Text(ReceiptKit.NEED_ONE, style = MaterialTheme.typography.bodySmall)
            } else if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = ReceiptKit.TITLE,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = {
                    ImageIo.saveImage(
                        context,
                        "fun_receipt.png",
                        "image/png",
                        ImageIo.encode(bitmap, Bitmap.CompressFormat.PNG, 100),
                    )
                }) {
                    Text(ReceiptKit.EXPORT)
                }
            }
        }
    }
}

private fun renderReceipt(
    title: String,
    date: String,
    footer: String,
    parsed: ReceiptKit.ParseResult,
): Bitmap {
    val width = 720
    val pad = 48
    val rowH = 44
    val footerLines = wrap(footer, 24)
    val height = 240 + rowH * parsed.items.size + footerLines.size * 34 + 160
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.parseColor("#FFFFFDF6"))
    val mono = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    val ink = Paint().apply { color = Color.parseColor("#FF222222") }
    val gray = Paint().apply { color = Color.parseColor("#FF666666") }

    val titlePaint = Paint(ink).apply {
        textSize = 40f
        typeface = monoBold
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(title, width / 2f, 96f, titlePaint)
    val sub = Paint(gray).apply {
        textSize = 22f
        typeface = mono
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("· " + ReceiptKit.FAKE_NOTE + " ·", width / 2f, 134f, sub)
    if (date.isNotEmpty()) canvas.drawText(date, width / 2f, 166f, sub)

    fun dash(y: Float) {
        val dashPaint = Paint().apply {
            color = Color.parseColor("#FFAAAAAA")
            strokeWidth = 2f
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(8f, 8f), 0f)
        }
        canvas.drawLine(pad.toFloat(), y, (width - pad).toFloat(), y, dashPaint)
    }

    dash(186f)
    var y = 224f
    val itemPaint = Paint(ink).apply { textSize = 24f; typeface = mono }
    val amountPaint = Paint(ink).apply {
        textSize = 24f
        typeface = mono
        textAlign = Paint.Align.RIGHT
    }
    for (item in parsed.items) {
        val dotsStart = pad + 24f * item.name.length.toFloat().coerceAtMost(14f) + 70f
        canvas.drawText(item.name, pad.toFloat(), y, itemPaint)
        if (item.amount != null) {
            val amount = ReceiptKit.format(item.amount)
            val amountLeft = width - pad - amountPaint.measureText(amount) - 12f
            var dx = dotsStart
            val dot = Paint(gray).apply { textSize = 24f; typeface = mono }
            while (dx < amountLeft) {
                canvas.drawText("·", dx, y, dot)
                dx += 14f
            }
            canvas.drawText(amount, (width - pad).toFloat(), y, amountPaint)
        }
        y += rowH
    }
    dash(y - 8f)
    y += 32f
    val totalPaint = Paint(ink).apply { textSize = 28f; typeface = monoBold }
    canvas.drawText("虚构合计", pad.toFloat(), y, totalPaint)
    val totalRight = Paint(ink).apply {
        textSize = 30f
        typeface = monoBold
        textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(ReceiptKit.format(parsed.total), (width - pad).toFloat(), y, totalRight)
    y += 52f
    if (footerLines.isNotEmpty()) {
        val footerPaint = Paint(gray).apply {
            textSize = 24f
            typeface = mono
            textAlign = Paint.Align.CENTER
        }
        for (line in footerLines) {
            canvas.drawText(line, width / 2f, y, footerPaint)
            y += 34f
        }
    }
    y += 16f
    val copyPaint = Paint(gray).apply {
        textSize = 20f
        typeface = mono
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(ReceiptKit.COPYRIGHT, width / 2f, y, copyPaint)
    y += 28f
    val mark = Paint().apply {
        color = Color.parseColor("#FFCFCFCF")
        textSize = 20f
        typeface = mono
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(ReceiptKit.FAKE_NOTE, width / 2f, y, mark)

    canvas.drawPath(
        Path().apply {
            moveTo(0f, 12f); lineTo(width.toFloat(), 12f)
        },
        Paint().apply { color = Color.parseColor("#22000000"); strokeWidth = 2f },
    )
    return bitmap
}

private fun wrap(text: String, max: Int): List<String> {
    if (text.isEmpty()) return emptyList()
    val out = ArrayList<String>()
    var index = 0
    while (index < text.length) {
        val end = (index + max).coerceAtMost(text.length)
        out += text.substring(index, end)
        index = end
    }
    return out
}
