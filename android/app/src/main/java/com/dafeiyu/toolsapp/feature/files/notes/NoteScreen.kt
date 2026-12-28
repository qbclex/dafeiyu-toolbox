package com.dafeiyu.toolsapp.feature.files.notes

import androidx.activity.compose.BackHandler

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val PREFS = "mark_notes_store"
private const val KEY_NOTES = "notes_json"

/** Mark笔记 —— 对齐 `tm5.J` / `kz7`：全部/置顶/收藏筛选、搜索、Markdown 编辑与预览、导出。 */
@Composable
fun NoteScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var notes by remember { mutableStateOf(loadNotes(context)) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NoteFilter.ALL) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var editingTitle by remember { mutableStateOf("") }
    var editingBody by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf(false) }
    BackHandler(enabled = selectedId != null || preview) {
        if (preview) preview = false else selectedId = null
    }

    fun persist(list: List<Note>) {
        notes = list
        saveNotes(context, list)
    }

    fun open(note: Note) {
        selectedId = note.id
        editingTitle = note.title
        editingBody = note.contentMarkdown
        preview = false
    }

    fun saveCurrent(): Note? {
        val id = selectedId ?: return null
        val now = System.currentTimeMillis()
        val existing = notes.firstOrNull { it.id == id } ?: return null
        val updated = existing.copy(
            title = editingTitle.trim(),
            contentMarkdown = editingBody,
            contentHtml = NoteKit.markdownToHtml(editingBody),
            updatedAt = now,
        )
        persist(notes.map { if (it.id == id) updated else it })
        return updated
    }

    val selected = selectedId?.let { id -> notes.firstOrNull { it.id == id } }
    val visible = NoteKit.filter(notes, query, filter)

    Scaffold(topBar = {
        TopAppBar(title = {
            Text(if (selected != null) NoteKit.SUBTITLE else NoteKit.TITLE)
        }, actions = {
            if (selected != null) {
                TextButton(onClick = {
                    selectedId = null
                }) { Text("列表") }
            }
        })
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            if (selected == null) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(NoteKit.SEARCH_HINT) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NoteFilter.entries) { candidate ->
                            val count = when (candidate) {
                                NoteFilter.ALL -> notes.size
                                NoteFilter.PINNED -> notes.count { it.isPinned }
                                NoteFilter.FAVORITE -> notes.count { it.isFavorite }
                            }
                            FilterChip(
                                selected = filter == candidate,
                                onClick = { filter = candidate },
                                label = { Text(NoteKit.filterLabel(candidate, count)) },
                            )
                        }
                    }
                    FilledTonalButton(onClick = {
                        val created = NoteKit.emptyNote(UUID.randomUUID().toString())
                        persist(notes + created)
                        open(created)
                    }) { Text(NoteKit.NEW_NOTE) }
                }
                if (visible.isEmpty()) {
                    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(NoteKit.EMPTY_TITLE, style = MaterialTheme.typography.titleMedium)
                        Text(NoteKit.EMPTY_DESC, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(visible, key = { it.id }) { note ->
                            Card(Modifier.fillMaxWidth().clickable { open(note) }) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(NoteKit.displayTitle(note), style = MaterialTheme.typography.titleSmall)
                                        if (note.isPinned) Text(NoteKit.PINNED, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(NoteKit.excerpt(note), style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        NoteKit.updatedText(System.currentTimeMillis(), note.updatedAt) +
                                            if (note.isFavorite) " · ${NoteKit.FAVORITE}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = editingTitle,
                        onValueChange = { editingTitle = it },
                        label = { Text(NoteKit.TITLE_HINT) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val now = System.currentTimeMillis()
                            persist(notes.map {
                                if (it.id == selected.id) it.copy(isPinned = !it.isPinned, updatedAt = now) else it
                            })
                        }) { Text(if (selected.isPinned) "取消置顶" else "置顶") }
                        TextButton(onClick = {
                            val now = System.currentTimeMillis()
                            persist(notes.map {
                                if (it.id == selected.id) it.copy(isFavorite = !it.isFavorite, updatedAt = now) else it
                            })
                        }) { Text(if (selected.isFavorite) "取消收藏" else "收藏") }
                        TextButton(onClick = { preview = !preview }) { Text(if (preview) NoteKit.EDIT else NoteKit.PREVIEW) }
                    }

                    if (preview) {
                        val draft = Note(
                            id = selected.id,
                            title = editingTitle,
                            contentMarkdown = editingBody,
                            contentHtml = NoteKit.markdownToHtml(editingBody),
                        )
                        NotePreview(draft)
                    } else {
                        OutlinedTextField(
                            value = editingBody,
                            onValueChange = { editingBody = it },
                            label = { Text(NoteKit.BODY_HINT) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 10,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        )
                        Text(NoteKit.LINK_HINT, style = MaterialTheme.typography.labelSmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            val saved = saveCurrent()
                            if (saved != null) toast(context, "已保存")
                        }) { Text(NoteKit.SAVE) }
                        TextButton(onClick = {
                            scope.launch {
                                saveCurrent()?.let { note ->
                                    val result = withContext(Dispatchers.IO) {
                                        saveText(context, NoteKit.exportFileName(note), note.contentMarkdown)
                                    }
                                    toast(context, result)
                                }
                            }
                        }) { Text(NoteKit.EXPORT) }
                        TextButton(onClick = {
                            persist(notes.filterNot { it.id == selected.id })
                            selectedId = null
                            toast(context, NoteKit.DELETED)
                        }) { Text(NoteKit.DELETE) }
                    }
                    Text(NoteKit.EXPORT_PERMISSION, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun NotePreview(note: Note) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(NoteKit.displayTitle(note), style = MaterialTheme.typography.titleMedium)
        for (block in NoteKit.previewBlocks(note.contentMarkdown)) {
            when (block) {
                is MdBlock.Heading -> Text(
                    block.text,
                    style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        2 -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.Bold,
                )
                is MdBlock.Paragraph -> Text(block.text, style = MaterialTheme.typography.bodyMedium)
                is MdBlock.Bullet -> Text(
                    (if (block.ordered) "• " else "· ") + block.text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 12.dp),
                )
                is MdBlock.Quote -> Text(
                    "“${block.text}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                is MdBlock.Code -> Text(
                    block.code,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.padding(start = 8.dp),
                )
                MdBlock.Divider -> Text("────────", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun loadNotes(context: Context): List<Note> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_NOTES, null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    Note(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        contentMarkdown = obj.optString("contentMarkdown"),
                        contentHtml = obj.optString("contentHtml"),
                        updatedAt = obj.optLong("updatedAt"),
                        isFavorite = obj.optBoolean("isFavorite"),
                        isPinned = obj.optBoolean("isPinned"),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveNotes(context: Context, notes: List<Note>) {
    val array = JSONArray()
    for (note in notes) {
        array.put(JSONObject().apply {
            put("id", note.id)
            put("title", note.title)
            put("contentMarkdown", note.contentMarkdown)
            put("contentHtml", note.contentHtml)
            put("updatedAt", note.updatedAt)
            put("isFavorite", note.isFavorite)
            put("isPinned", note.isPinned)
        })
    }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_NOTES, array.toString()).apply()
}

private fun saveText(context: Context, name: String, text: String): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "当前系统版本不支持"
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/markdown")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("无法创建文件")
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, name, "笔记")
        NoteKit.EXPORT_OK
    }.getOrElse { NoteKit.EXPORT_FAIL + (it.message ?: "") }
}
