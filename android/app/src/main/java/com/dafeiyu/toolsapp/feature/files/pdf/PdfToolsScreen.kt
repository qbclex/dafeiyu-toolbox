package com.dafeiyu.toolsapp.feature.files.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream

/** PDF图片互转 —— 对齐 `ay5.i` + `ry2`：图片转 PDF / PDF 转 PNG / 多页合并长图。 */
@Composable
fun PdfToolsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(PdfToolMode.IMAGES_TO_PDF) }
    var images by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pdf by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            images = uris
            status = null
        }
    }
    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pdf = uri
            status = null
        }
    }

    fun runTask(task: suspend () -> String) {
        if (busy) return
        busy = true
        scope.launch {
            status = withContext(Dispatchers.IO) { runCatching { task() } }
                .getOrElse { message ->
                    if (message is OutOfMemoryError) PdfToolsKit.EXPORT_OOM
                    else PdfToolsKit.EXPORT_PDF_FAIL + (message.message ?: PdfToolsKit.CHECK_PERMISSION)
                }
            busy = false
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(PdfToolsKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PdfToolMode.entries.size) { index ->
                    val candidate = PdfToolMode.entries[index]
                    FilterChip(
                        selected = mode == candidate,
                        onClick = { mode = candidate; status = null },
                        label = { Text(candidate.label) },
                    )
                }
            }
            Text(PdfToolsKit.modeHint(mode), style = MaterialTheme.typography.bodySmall)

            when (mode) {
                PdfToolMode.IMAGES_TO_PDF -> {
                    FilledTonalButton(onClick = { pickImages.launch("image/*") }) { Text(PdfToolsKit.PICK_IMAGES) }
                    Text("已选 ${images.size} ${PdfToolsKit.IMAGE_COUNT}", style = MaterialTheme.typography.bodyMedium)
                    if (images.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(images) { _, uri ->
                                Image(
                                    bitmap = remember(uri) {
                                        runCatching { context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) }
                                            .getOrNull()?.asImageBitmap()
                                    } ?: return@itemsIndexed,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxWidth(0.3f),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        enabled = images.isNotEmpty() && !busy,
                        onClick = {
                            val picked = images
                            runTask {
                                val name = PdfToolsKit.outputPdfName(System.currentTimeMillis())
                                exportImagesAsPdf(context, picked, name)
                                PdfToolsKit.SAVE_OK_PDF
                            }
                        },
                    ) { Text(if (busy) "正在导出…" else PdfToolsKit.GENERATE) }
                    Text(PdfToolsKit.PDF_NOTE, style = MaterialTheme.typography.bodySmall)
                }

                PdfToolMode.PDF_TO_IMAGES, PdfToolMode.MERGE_LONG_IMAGE -> {
                    FilledTonalButton(onClick = { pickPdf.launch("application/pdf") }) { Text(PdfToolsKit.PICK_PDF) }
                    Text(
                        pdf?.let { displayName(context, it) } ?: "尚未选择 PDF",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    FilledTonalButton(
                        enabled = pdf != null && !busy,
                        onClick = {
                            val picked = pdf ?: return@FilledTonalButton
                            val currentMode = mode
                            runTask {
                                val file = copyToCache(context, picked)
                                val name = displayName(context, picked)
                                if (currentMode == PdfToolMode.PDF_TO_IMAGES) {
                                    val count = exportPdfAsImages(context, file, name)
                                    "已导出 $count 张 PNG 到 Download/大肥鱼"
                                } else {
                                    exportLongImage(context, file, name)
                                    "已保存长图到 Download/大肥鱼"
                                }
                            }
                        },
                    ) { Text(if (busy) "正在处理…" else PdfToolsKit.GENERATE) }
                    Text(PdfToolsKit.modeHint(mode), style = MaterialTheme.typography.bodySmall)
                }
            }

            status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(PdfToolsKit.PERMISSION, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun exportImagesAsPdf(context: Context, uris: List<Uri>, name: String) {
    val document = PdfDocument()
    try {
        uris.forEachIndexed { index, uri ->
            val bitmap = context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
                ?: error("图片读取失败")
            val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, index + 1).create()
            val page = document.startPage(pageInfo)
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            document.finishPage(page)
            bitmap.recycle()
        }
        saveStream(context, name, "application/pdf") { out -> document.writeTo(out) }
    } finally {
        document.close()
    }
}

private fun exportPdfAsImages(context: Context, file: File, pdfName: String): Int {
    var count = 0
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            for (index in 0 until renderer.pageCount) {
                renderer.openPage(index).use { page ->
                    val width = 1440
                    val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val bytes = ByteArrayOutputStream().use { buffer ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, buffer)
                        buffer.toByteArray()
                    }
                    bitmap.recycle()
                    saveBytes(context, PdfToolsKit.extractedName(pdfName, index + 1), "image/png", bytes)
                    count++
                }
            }
        }
    }
    return count
}

private fun exportLongImage(context: Context, file: File, pdfName: String) {
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            val aspects = (0 until renderer.pageCount).map { index ->
                renderer.openPage(index).use { it.height.toFloat() / it.width }
            }
            require(aspects.isNotEmpty()) { "PDF 没有页面" }
            val aspectSum = aspects.sum()
            val width = (28_000f / aspectSum).toInt().coerceIn(160, 1440)
            val heights = aspects.map { (it * width).toInt().coerceAtLeast(1) }
            val layout = PdfToolsKit.mergeLayout(List(aspects.size) { width }, heights)
            val canvasBitmap = Bitmap.createBitmap(layout.width, layout.height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(canvasBitmap)
            canvas.drawColor(Color.WHITE)
            for (index in 0 until renderer.pageCount) {
                renderer.openPage(index).use { page ->
                    val pageBitmap = Bitmap.createBitmap(width, heights[index], Bitmap.Config.ARGB_8888)
                    pageBitmap.eraseColor(Color.WHITE)
                    page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    canvas.drawBitmap(pageBitmap, 0f, layout.offsets[index].toFloat(), null)
                    pageBitmap.recycle()
                }
            }
            val bytes = ByteArrayOutputStream().use { buffer ->
                canvasBitmap.compress(Bitmap.CompressFormat.PNG, 100, buffer)
                buffer.toByteArray()
            }
            canvasBitmap.recycle()
            saveBytes(context, PdfToolsKit.longImageName(pdfName), "image/png", bytes)
        }
    }
}

private fun saveStream(context: Context, name: String, mime: String, write: (OutputStream) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) error("当前系统版本不支持")
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
    }
    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: error("无法创建文件")
    context.contentResolver.openOutputStream(uri)?.use(write) ?: error("无法写入文件")
    com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, name, "PDF 工具")
}

private fun saveBytes(context: Context, name: String, mime: String, bytes: ByteArray) {
    saveStream(context, name, mime) { it.write(bytes) }
}

private fun copyToCache(context: Context, uri: Uri): File {
    val file = File(context.cacheDir, "pdf_import_${System.currentTimeMillis()}.pdf")
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    } ?: error(PdfKit.OPEN_FAILED)
    return file
}

private fun displayName(context: Context, uri: Uri): String {
    if (uri.scheme == "file") return uri.lastPathSegment ?: "document.pdf"
    return context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        ?: "document.pdf"
}
