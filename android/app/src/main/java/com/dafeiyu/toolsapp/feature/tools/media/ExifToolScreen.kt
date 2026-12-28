package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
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

/** EXIF 工具 —— `su9`；按拍摄/编辑/位置分组展示，并导出无元数据副本。 */
@Composable
fun ExifToolScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var tags by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        uri = picked
        scope.launch {
            tags = withContext(Dispatchers.IO) { ExifIo.read(context, picked) }
            bitmap = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, picked, 1024) }
        }
    }

    val shooting = remember(tags) { ExifKit.fields(tags.filterKeys { it !in EXF_TOOL_META }) }
    val meta = remember(tags) { ExifKit.fields(tags.filterKeys { it in EXF_TOOL_META }) }
    val gps = remember(tags) { ExifKit.fields(tags.filterKeys { it.startsWith("GPS") }) }

    Scaffold(topBar = { TopAppBar(title = { Text(ExifKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(bitmap, ExifKit.EMPTY)
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (uri == null) "选择图片" else "更换图片")
            }
            if (uri != null) {
                if (tags.isEmpty()) Text(ExifKit.NO_EXIF)
                TagGroup("拍摄信息", shooting)
                TagGroup("作者与版权", meta)
                TagGroup("位置信息", gps.ifEmpty { listOf(ExifKit.Field("GPS", "GPS", "无位置记录")) })
                if (ExifKit.hasGps(tags)) {
                    Text("该图片包含 GPS 位置，导出副本会抹除。", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = {
                        val target = uri ?: return@Button
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                val stripped = ExifIo.stripCopy(context, target) ?: return@withContext false
                                val bytes = ImageIo.encode(stripped, Bitmap.CompressFormat.JPEG, 95)
                                ImageIo.saveImage(context, ExifKit.stripFileName("photo.jpg"), "image/jpeg", bytes) != null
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

private val EXF_TOOL_META = setOf("Artist", "Copyright", "ImageDescription")

@Composable
private fun TagGroup(title: String, fields: List<ExifKit.Field>) {
    if (fields.isEmpty()) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            for (field in fields) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(field.label, style = MaterialTheme.typography.bodySmall)
                    Text(field.value, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}
