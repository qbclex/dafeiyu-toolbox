package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 图片元数据 —— `jx9`；读取 EXIF、无损改三项、导出无元数据副本。 */
@Composable
fun ImageMetadataScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var fields by remember { mutableStateOf<List<ExifKit.Field>>(emptyList()) }
    var artist by remember { mutableStateOf("") }
    var copyright by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        uri = picked
        scope.launch {
            val tags = withContext(Dispatchers.IO) { ExifIo.read(context, picked) }
            fields = ExifKit.fields(tags)
            artist = tags["Artist"].orEmpty()
            copyright = tags["Copyright"].orEmpty()
            description = tags["ImageDescription"].orEmpty()
            bitmap = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, picked, 1024) }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ExifKit.META_TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(bitmap, ExifKit.EMPTY)
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (uri == null) "选择 JPEG 图片" else "更换图片")
            }
            if (uri != null) {
                if (fields.isEmpty()) {
                    Text(ExifKit.NO_EXIF)
                } else {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (field in fields) {
                                Text("${field.label}：${field.value}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Text(ExifKit.EDIT_NOTE, style = MaterialTheme.typography.labelSmall)
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text(ExifKit.AUTHOR) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = copyright, onValueChange = { copyright = it }, label = { Text(ExifKit.COPYRIGHT) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(ExifKit.DESCRIPTION) }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val target = uri ?: return@Button
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                ExifIo.write(
                                    context,
                                    target,
                                    mapOf(
                                        "Artist" to artist,
                                        "Copyright" to copyright,
                                        "ImageDescription" to description,
                                    ),
                                )
                            }
                            toast(context, if (ok) ExifKit.SAVED else "保存失败")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(ExifKit.SAVE_META) }
                Button(
                    onClick = {
                        val target = uri ?: return@Button
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                val stripped = ExifIo.stripCopy(context, target) ?: return@withContext false
                                val bytes = ImageIo.encode(stripped, Bitmap.CompressFormat.JPEG, 95)
                                ImageIo.saveImage(context, ExifKit.stripFileName("image.jpg"), "image/jpeg", bytes) != null
                            }
                            toast(context, if (saved) "已导出无元数据副本" else "导出失败")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(ExifKit.STRIP) }
                Text(ExifKit.STRIP_NOTE, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
