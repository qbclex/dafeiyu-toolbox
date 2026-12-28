package com.dafeiyu.toolsapp.feature.files.pdf

import androidx.activity.compose.BackHandler

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.core.content.FileProvider
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val PREFS = "pdf_library"
private const val KEY_DOCS = "docs_json"

/** PDF阅读器 —— 对齐 `m5d`：导入到私有书库（files/pdfs）、分页阅读、分享与失效清理。 */
@Composable
fun PdfListScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var docs by remember { mutableStateOf(loadDocs(context)) }
    var selected by remember { mutableStateOf<PdfDoc?>(null) }
    BackHandler(enabled = selected != null) { selected = null }

    LaunchedEffect(Unit) {
        val (kept, cleaned) = PdfKit.removeMissing(docs) { File(it.storedPath).exists() }
        if (cleaned > 0) {
            docs = kept
            saveDocs(context, kept)
            toast(context, PdfKit.cleanedMessage(cleaned))
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) { importPdf(context, uri) }
            result.onSuccess { doc ->
                val list = docs + doc
                docs = list
                saveDocs(context, list)
            }.onFailure { toast(context, PdfKit.OPEN_FAILED + (it.message ?: PdfKit.UNKNOWN)) }
        }
    }

    val current = selected
    if (current != null) {
        PdfReader(
            doc = current,
            onBack = { selected = null },
            onDeleted = {
                File(current.storedPath).delete()
                val list = docs.filterNot { it.id == current.id }
                docs = list
                saveDocs(context, list)
                selected = null
                toast(context, PdfKit.DELETE)
            },
            onShare = { sharePdf(context, current) },
        )
        return
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(PdfKit.TITLE) }, actions = {
            TextButton(onClick = { picker.launch("application/pdf") }) { Text(PdfKit.IMPORT) }
        })
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            if (docs.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(PdfKit.EMPTY_TITLE, style = MaterialTheme.typography.titleMedium)
                    Text(PdfKit.EMPTY_DESC, style = MaterialTheme.typography.bodyMedium)
                    FilledTonalButton(onClick = { picker.launch("application/pdf") }) { Text(PdfKit.IMPORT) }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(docs, key = { it.id }) { doc ->
                        Card(Modifier.fillMaxWidth().clickable {
                            if (!File(doc.storedPath).exists()) {
                                toast(context, PdfKit.MISSING_REFRESH)
                                val (kept, _) = PdfKit.removeMissing(docs) { File(it.storedPath).exists() }
                                docs = kept
                                saveDocs(context, kept)
                            } else {
                                selected = doc
                            }
                        }) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(doc.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${doc.pageCount}${PdfKit.PAGE} · ${PdfKit.sizeText(doc.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(doc.addedAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfReader(doc: PdfDoc, onBack: () -> Unit, onDeleted: () -> Unit, onShare: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(doc.id, page) {
        val rendered = withContext(Dispatchers.IO) {
            runCatching { renderPage(File(doc.storedPath), page) }
        }
        bitmap = rendered.getOrNull()
        error = rendered.exceptionOrNull()?.let { PdfKit.OPEN_FAILED + (it.message ?: PdfKit.UNKNOWN) }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(doc.name) }, navigationIcon = {
            TextButton(onClick = onBack) { Text("返回") }
        }, actions = {
            TextButton(onClick = onShare) { Text(PdfKit.SHARE) }
            TextButton(onClick = onDeleted) { Text(PdfKit.DELETE) }
        })
    }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val rendered = bitmap
            if (rendered != null) {
                Image(
                    bitmap = rendered.asImageBitmap(),
                    contentDescription = PdfKit.READER_TITLE,
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth,
                )
            } else if (error == null) {
                Text("正在渲染…", style = MaterialTheme.typography.bodyMedium)
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    enabled = page > 0,
                    onClick = { page = PdfKit.nextPage(page + 1, doc.pageCount, forward = false) },
                ) { Text("上一页") }
                Text(PdfKit.pageLabel(page + 1, doc.pageCount))
                TextButton(
                    enabled = page < doc.pageCount - 1,
                    onClick = { page = PdfKit.nextPage(page + 1, doc.pageCount, forward = true) },
                ) { Text("下一页") }
            }
        }
    }
}

private fun renderPage(file: File, index: Int): Bitmap {
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            require(index in 0 until renderer.pageCount) { PdfKit.PAGE_INVALID }
            renderer.openPage(index).use { page ->
                val width = 1440
                val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                return bitmap
            }
        }
    }
}

private fun importPdf(context: Context, uri: Uri): Result<PdfDoc> = runCatching {
    val dir = File(context.filesDir, "pdfs").apply { mkdirs() }
    val id = UUID.randomUUID().toString()
    val dest = File(dir, "$id.pdf")
    val input = context.contentResolver.openInputStream(uri) ?: error(PdfKit.OPEN_FAILED)
    input.use { source -> dest.outputStream().use { sink -> source.copyTo(sink) } }
    val pageCount = ParcelFileDescriptor.open(dest, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
        PdfRenderer(descriptor).use { it.pageCount }
    }
    PdfDoc(
        id = id,
        name = displayName(context.contentResolver, uri) ?: dest.name,
        sizeBytes = dest.length(),
        pageCount = pageCount,
        addedAt = System.currentTimeMillis(),
        storedPath = dest.absolutePath,
    )
}

private fun displayName(resolver: ContentResolver, uri: Uri): String? {
    if (uri.scheme == ContentResolver.SCHEME_FILE) return uri.lastPathSegment
    return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}

private fun sharePdf(context: Context, doc: PdfDoc) {
    runCatching {
        val file = File(doc.storedPath)
        require(file.exists()) { PdfKit.MISSING }
        val uri = FileProvider.getUriForFile(context, "com.dafeiyu.toolsapp.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, doc.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, PdfKit.SHARE))
    }.onFailure { toast(context, PdfKit.SHARE_FAILED + (it.message ?: PdfKit.UNKNOWN)) }
}

private fun loadDocs(context: Context): List<PdfDoc> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_DOCS, null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    PdfDoc(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        sizeBytes = obj.optLong("sizeBytes"),
                        pageCount = obj.optInt("pageCount"),
                        addedAt = obj.optLong("addedAt"),
                        storedPath = obj.optString("storedPath"),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveDocs(context: Context, docs: List<PdfDoc>) {
    val array = JSONArray()
    for (doc in docs) {
        array.put(JSONObject().apply {
            put("id", doc.id)
            put("name", doc.name)
            put("sizeBytes", doc.sizeBytes)
            put("pageCount", doc.pageCount)
            put("addedAt", doc.addedAt)
            put("storedPath", doc.storedPath)
        })
    }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_DOCS, array.toString()).apply()
}
