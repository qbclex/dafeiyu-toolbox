package com.dafeiyu.toolsapp.feature.tools.color

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 调色板 —— `zad`：HSV + 透明度滑杆取色，HEX / ARGB / RGB 三种格式复制。 */
@Composable
fun ColorPickerToolScreen() {
    val context = LocalContext.current
    var hue by remember { mutableStateOf(200f) }
    var saturation by remember { mutableStateOf(0.75f) }
    var value by remember { mutableStateOf(0.55f) }
    var alpha by remember { mutableStateOf(1f) }

    val argb = ColorCore.hsvToArgb(hue, saturation, value, alpha)
    val rgb = ColorCore.rgbOf(argb.toLong() and 0xFFFFFFFFL)
    val hex = ColorCore.hexOf(rgb)
    val argbText = String.format(java.util.Locale.US, "#%08X", argb)

    fun copy(text: String, label: String) {
        writeClipboardText(context, text)
        toast(context, "已复制 $label")
    }

    Scaffold(topBar = { TopAppBar(title = { Text("调色板") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(argb)),
            )

            SliderRow("色相", "${ColorCore.formatOneDecimal(hue)}°", hue, 0f, 360f) { hue = it }
            SliderRow(
                "饱和",
                "${ColorCore.formatOneDecimal(saturation * 100f)}%",
                saturation, 0f, 1f,
            ) { saturation = it }
            SliderRow(
                "明度",
                "${ColorCore.formatOneDecimal(value * 100f)}%",
                value, 0f, 1f,
            ) { value = it }
            SliderRow(
                "透明",
                "${ColorCore.formatOneDecimal(alpha * 100f)}%",
                alpha, 0f, 1f,
            ) { alpha = it }

            CopyCard("HEX", hex) { copy(hex, "HEX") }
            CopyCard("ARGB", argbText) { copy(argbText, "ARGB") }
            CopyCard("RGB", ColorCore.rgbText(rgb)) { copy(ColorCore.rgbText(rgb), "RGB") }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    from: Float,
    to: Float,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.bodyMedium)
        }
        Slider(value = value, onValueChange = onChange, valueRange = from..to)
    }
}

@Composable
private fun CopyCard(label: String, value: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
