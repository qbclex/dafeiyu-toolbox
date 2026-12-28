package com.dafeiyu.toolsapp.feature.text.fontweight

import android.graphics.Typeface
import android.net.Uri
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File

/** 字重测试屏 —— `zd4`：字重 100-900、字号 12-40sp、字族、斜体、字体文件导入。 */
@Composable
fun FontWeightScreen() {
    val context = LocalContext.current
    var weight by remember { mutableFloatStateOf(400f) }
    var size by remember { mutableFloatStateOf(16f) }
    var familyIndex by remember { mutableStateOf(0) }
    var italic by remember { mutableStateOf(false) }
    var fontFile by remember { mutableStateOf<File?>(null) }
    var fontName by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val name = queryDisplayName(context, uri) ?: "导入字体"
                if (!FontWeightCatalog.isImportable(name)) {
                    android.widget.Toast.makeText(context, "仅支持 ttf/otf/ttc/otc", android.widget.Toast.LENGTH_SHORT).show()
                    return@runCatching
                }
                val target = File(context.cacheDir, "font_import.${name.substringAfterLast('.')}")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                fontFile = target
                fontName = name
            }
        }
    }

    val typeface = remember(weight, familyIndex, italic, fontFile) {
        val familyName = when (familyIndex) {
            1 -> "serif"
            2 -> "monospace"
            else -> "sans-serif"
        }
        runCatching {
            fontFile?.let { Typeface.createFromFile(it) }
                ?: createWeightTypeface(familyName, weight.toInt(), italic)
        }.getOrDefault(Typeface.DEFAULT)
    }

    Scaffold(topBar = { TopAppBar(title = { Text("字重测试") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AndroidView(
                factory = { ctx ->
                    TextView(ctx).apply {
                        setTextColor(0xFF1B1B1F.toInt())
                        setLineSpacing(0f, 1.6f)
                    }
                },
                update = { view ->
                    view.typeface = typeface
                    view.textSize = size
                    view.text = FontWeightCatalog.sampleText(weight.toInt())
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
            )
            Text("字重：${weight.toInt()}", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = weight,
                onValueChange = { weight = it },
                valueRange = 100f..900f,
                steps = 7,
            )
            Text("字号：${size.toInt()}sp", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = size,
                onValueChange = { size = it },
                valueRange = 12f..40f,
                steps = 27,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontWeightCatalog.families.forEachIndexed { index, label ->
                    FilterChip(
                        selected = familyIndex == index,
                        onClick = { familyIndex = index },
                        label = { Text(label) },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(FontWeightCatalog.LABEL_ITALIC)
                Switch(checked = italic, onCheckedChange = { italic = it })
            }
            Text(FontWeightCatalog.currentFont(fontName), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("选择字体文件") }
                OutlinedButton(onClick = {
                    fontFile = null
                    fontName = null
                }, enabled = fontFile != null) { Text("恢复系统字体") }
            }
        }
    }
}

private fun createWeightTypeface(family: String, weight: Int, italic: Boolean): Typeface =
    runCatching {
        Typeface::class.java
            .getMethod("create", String::class.java, Int::class.javaPrimitiveType, java.lang.Boolean.TYPE)
            .invoke(null, family, weight.coerceIn(100, 900), italic) as Typeface
    }.getOrElse {
        Typeface.create(family, if (italic) Typeface.ITALIC else Typeface.NORMAL)
    }

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    val projection = arrayOf(android.provider.OpenableColumns.DISPLAY_NAME)
    return context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}
