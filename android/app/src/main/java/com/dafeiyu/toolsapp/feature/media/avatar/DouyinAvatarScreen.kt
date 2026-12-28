package com.dafeiyu.toolsapp.feature.media.avatar

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import com.dafeiyu.toolsapp.feature.tools.media.PreviewImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DouyinAvatarScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var avatarUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text(MediaAvatarKit.DOUYIN_TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(MediaAvatarKit.DOUYIN_HINT) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    enabled = !loading && link.isNotBlank(),
                    onClick = {
                        loading = true
                        status = ""
                        bitmap = null
                        avatarUrl = ""
                        scope.launch {
                            val url = withContext(Dispatchers.IO) {
                                val page = NewsNet.get(link.trim(), userAgent = NewsNet.UA_MOBILE).getOrNull()
                                page?.let { MediaAvatarKit.findDouyinAvatar(it) }
                            }
                            if (url == null) {
                                loading = false
                                status = MediaAvatarKit.DOUYIN_FAIL
                                return@launch
                            }
                            avatarUrl = url
                            val bytes = withContext(Dispatchers.IO) { MediaNet.getBytes(url).getOrNull() }
                            loading = false
                            bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                            if (bitmap == null) status = MediaAvatarKit.DOUYIN_FAIL
                        }
                    },
                ) { Text(MediaAvatarKit.DOUYIN_FETCH) }
                if (bitmap != null) {
                    Button(onClick = {
                        val image = bitmap ?: return@Button
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                ImageIo.saveImage(
                                    context,
                                    MediaAvatarKit.avatarFileName("抖音"),
                                    "image/jpeg",
                                    ImageIo.encode(image, Bitmap.CompressFormat.JPEG),
                                )
                            }
                            status = if (saved != null) "已保存到 Download/大肥鱼" else MediaAvatarKit.SAVE_PERMISSION
                        }
                    }) { Text(MediaAvatarKit.SAVE) }
                }
            }
            PreviewImage(bitmap, "粘贴分享链接后获取头像")
            if (avatarUrl.isNotBlank()) {
                Text(avatarUrl, style = MaterialTheme.typography.labelSmall)
            }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
