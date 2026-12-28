package com.dafeiyu.toolsapp.feature.tools.generate.qr

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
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
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 二维码工具 —— `ss5`/`n69`。 */
@Composable
fun QrCodeScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var input by remember { mutableStateOf("https://github.com/qbclex/dafeiyu-toolbox") }
    var image by remember { mutableStateOf<GenPixels.GenImage?>(null) }
    var result by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) { decodeQr(context, picked) }
            if (decoded == null) {
                error = QrKit.FAIL
                result = ""
            } else {
                result = decoded
                error = ""
            }
        }
    }

    GenScaffold(QrKit.TITLE) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(QrKit.GENERATE) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(QrKit.PARSE) })
        }
        if (tab == 0) {
            GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = "二维码")
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(QrKit.INPUT) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (input.isNotBlank()) Text(QrKit.typeText(input), style = MaterialTheme.typography.labelSmall)
            Button(
                onClick = {
                    val generated = encodeQr(input)
                    if (generated == null) {
                        toast(context, QrKit.PARSE_FAIL)
                    } else {
                        image = generated
                    }
                },
                enabled = input.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(QrKit.MAKE) }
            Button(
                onClick = {
                    val img = image ?: return@Button
                    toast(context, if (saveGenImage(context, img, "qrcode.png")) "已导出 qrcode.png" else "导出失败")
                },
                enabled = image != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(QrKit.EXPORT) }
            if (image == null) Text(QrKit.EMPTY, style = MaterialTheme.typography.labelSmall)
        } else {
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(QrKit.PICK)
            }
            if (error.isNotEmpty()) Text(error)
            if (result.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Text(QrKit.RESULT, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleSmall)
                    SelectionContainer {
                        Text(result, modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp))
                    }
                }
                Text(QrKit.typeText(result), style = MaterialTheme.typography.labelSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(result))
                            toast(context, "已复制")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("复制结果") }
                    Button(
                        onClick = {
                            input = result
                            tab = 0
                            image = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("转为生成") }
                }
            }
        }
    }
}

private fun encodeQr(text: String): GenPixels.GenImage? {
    if (text.isBlank()) return null
    return runCatching {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 640, 640)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h) { i ->
            if (matrix.get(i % w, i / w)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        GenPixels.GenImage(w, h, pixels)
    }.getOrNull()
}

private fun decodeQr(context: android.content.Context, uri: android.net.Uri): String? = runCatching {
    val bitmap = ImageIo.loadBitmap(context, uri, 1024) ?: return null
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val source = RGBLuminanceSource(w, h, pixels)
    val binary = BinaryBitmap(HybridBinarizer(source))
    MultiFormatReader().decodeWithState(binary).text
}.getOrNull()
