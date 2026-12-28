package com.dafeiyu.toolsapp.feature.tools.color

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.readClipboardText
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/**
 * 颜色码转换 —— `pr6`：
 * 任意一组（HEX / RGB / CMYK / HSV）输入完整合法数值后，其余三组自动同步；
 * 每组自带复制（已复制 LABEL）与粘贴（剪贴板为空时提示）。
 */
@Composable
fun ColorCodeConvertScreen() {
    val context = LocalContext.current
    val initial = remember { Rgb(0x1A, 0x6B, 0x52) }
    val initialHsv = remember { ColorCore.rgbToHsv(initial) }
    val initialCmyk = remember { ColorCore.rgbToCmyk(initial) }

    var color by remember { mutableStateOf(initial) }
    var hexText by remember { mutableStateOf(ColorCore.hexOf(initial)) }
    var rText by remember { mutableStateOf(initial.r.toString()) }
    var gText by remember { mutableStateOf(initial.g.toString()) }
    var bText by remember { mutableStateOf(initial.b.toString()) }
    var cText by remember { mutableStateOf(ColorCore.formatOneDecimal(initialCmyk.c)) }
    var mText by remember { mutableStateOf(ColorCore.formatOneDecimal(initialCmyk.m)) }
    var yText by remember { mutableStateOf(ColorCore.formatOneDecimal(initialCmyk.y)) }
    var kText by remember { mutableStateOf(ColorCore.formatOneDecimal(initialCmyk.k)) }
    var hText by remember { mutableStateOf(ColorCore.formatOneDecimal(initialHsv.h)) }
    var sText by remember { mutableStateOf(ColorCore.formatOneDecimal(initialHsv.s)) }
    var vText by remember { mutableStateOf(ColorCore.formatOneDecimal(initialHsv.v)) }

    var hexError by remember { mutableStateOf(false) }
    var rgbError by remember { mutableStateOf(false) }
    var cmykError by remember { mutableStateOf(false) }
    var hsvError by remember { mutableStateOf(false) }

    fun sync(source: Int) {
        if (source != 0) {
            hexText = ColorCore.hexOf(color)
            hexError = false
        }
        if (source != 1) {
            rText = color.r.toString()
            gText = color.g.toString()
            bText = color.b.toString()
            rgbError = false
        }
        if (source != 2) {
            val cmyk = ColorCore.rgbToCmyk(color)
            cText = ColorCore.formatOneDecimal(cmyk.c)
            mText = ColorCore.formatOneDecimal(cmyk.m)
            yText = ColorCore.formatOneDecimal(cmyk.y)
            kText = ColorCore.formatOneDecimal(cmyk.k)
            cmykError = false
        }
        if (source != 3) {
            val hsv = ColorCore.rgbToHsv(color)
            hText = ColorCore.formatOneDecimal(hsv.h)
            sText = ColorCore.formatOneDecimal(hsv.s)
            vText = ColorCore.formatOneDecimal(hsv.v)
            hsvError = false
        }
    }

    fun applyHex(text: String) {
        val normalized = ColorCore.normalizeHex(text)
        if (normalized != null) {
            color = ColorCore.hexToRgb(normalized)
            sync(0)
        } else {
            hexError = text.trim().isNotEmpty()
        }
    }

    fun applyRgb() {
        val r = ColorCore.parseByte(rText)
        val g = ColorCore.parseByte(gText)
        val b = ColorCore.parseByte(bText)
        if (r != null && g != null && b != null) {
            color = Rgb(r, g, b)
            sync(1)
        } else {
            rgbError = listOf(rText, gText, bText).any { it.trim().isNotEmpty() }
        }
    }

    fun applyCmyk() {
        val c = ColorCore.parsePercent(cText, 100f)
        val m = ColorCore.parsePercent(mText, 100f)
        val y = ColorCore.parsePercent(yText, 100f)
        val k = ColorCore.parsePercent(kText, 100f)
        if (c != null && m != null && y != null && k != null) {
            color = ColorCore.cmykToRgb(c, m, y, k)
            sync(2)
        } else {
            cmykError = listOf(cText, mText, yText, kText).any { it.trim().isNotEmpty() }
        }
    }

    fun applyHsv() {
        val h = ColorCore.parsePercent(hText, 360f)
        val s = ColorCore.parsePercent(sText, 100f)
        val v = ColorCore.parsePercent(vText, 100f)
        if (h != null && s != null && v != null) {
            color = ColorCore.hsvToRgb(h, s, v)
            sync(3)
        } else {
            hsvError = listOf(hText, sText, vText).any { it.trim().isNotEmpty() }
        }
    }

    fun copy(value: String, label: String) {
        writeClipboardText(context, value)
        toast(context, "已复制 $label")
    }

    fun pasteInto(target: (String) -> Unit) {
        val text = readClipboardText(context)?.trim()
        if (text.isNullOrEmpty()) {
            toast(context, "剪贴板为空")
        } else {
            target(text)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("颜色码转换") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        Modifier.size(56.dp)
                            .background(Color(color.r, color.g, color.b), RoundedCornerShape(8.dp)),
                    )
                    Column {
                        Text(ColorCore.hexOf(color), style = MaterialTheme.typography.titleMedium)
                        Text(ColorCore.rgbText(color), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            CodeGroup(
                title = "HEX",
                error = hexError,
                onCopy = { copy(ColorCore.hexOf(color), "HEX") },
                onPaste = { pasteInto { hexText = it; applyHex(it) } },
            ) {
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { hexText = it; applyHex(it) },
                    label = { Text("十六进制") },
                    isError = hexError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            CodeGroup(
                title = "RGB",
                error = rgbError,
                onCopy = { copy(ColorCore.rgbText(color), "RGB") },
                onPaste = { pasteInto { rText = it; applyRgb() } },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("R", rText, Modifier.weight(1f)) { rText = it; applyRgb() }
                    NumberField("G", gText, Modifier.weight(1f)) { gText = it; applyRgb() }
                    NumberField("B", bText, Modifier.weight(1f)) { bText = it; applyRgb() }
                }
            }

            CodeGroup(
                title = "CMYK",
                error = cmykError,
                onCopy = { copy(ColorCore.cmykText(ColorCore.rgbToCmyk(color)), "CMYK") },
                onPaste = { pasteInto { cText = it; applyCmyk() } },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumberField("C", cText, Modifier.weight(1f)) { cText = it; applyCmyk() }
                    NumberField("M", mText, Modifier.weight(1f)) { mText = it; applyCmyk() }
                    NumberField("Y", yText, Modifier.weight(1f)) { yText = it; applyCmyk() }
                    NumberField("K", kText, Modifier.weight(1f)) { kText = it; applyCmyk() }
                }
            }

            CodeGroup(
                title = "HSV",
                error = hsvError,
                onCopy = {
                    val hsv = ColorCore.rgbToHsv(color)
                    copy(ColorCore.hsvText(hsv.h, hsv.s, hsv.v), "HSV")
                },
                onPaste = { pasteInto { hText = it; applyHsv() } },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("H", hText, Modifier.weight(1f)) { hText = it; applyHsv() }
                    NumberField("S", sText, Modifier.weight(1f)) { sText = it; applyHsv() }
                    NumberField("V", vText, Modifier.weight(1f)) { vText = it; applyHsv() }
                }
            }

            Text("说明", style = MaterialTheme.typography.titleSmall)
            Text(
                "在任意一组中输入完整且合法的数值后，其余颜色码会自动同步。" +
                    "CMYK 与 RGB 为常用印刷近似换算；HSV 使用系统标准转换。可使用复制 / 粘贴快速交换。",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun CodeGroup(
    title: String,
    error: Boolean,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    content: @Composable () -> Unit,
) {
    Card {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onCopy) { Text("复制") }
                TextButton(onClick = onPaste) { Text("粘贴") }
            }
            content()
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = modifier,
    )
}
