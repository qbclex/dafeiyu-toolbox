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
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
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

/** 高斯模糊 —— `rv9`。 */
@Composable
fun GaussianBlurScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var output by remember { mutableStateOf<Bitmap?>(null) }
    var radius by remember { mutableStateOf(8f) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            source = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            output = null
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(GaussianBlurKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(output ?: source, GaussianBlurKit.EMPTY)
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (source == null) "选择图片" else "更换图片")
            }
            Text("${GaussianBlurKit.RADIUS}：${radius.toInt()}")
            Slider(value = radius, onValueChange = { radius = it }, valueRange = 1f..25f)
            Button(
                onClick = {
                    val bitmap = source ?: return@Button
                    scope.launch {
                        output = withContext(Dispatchers.IO) {
                            val pixels = ImageIo.toPixels(bitmap)
                            val blurred = GaussianBlurKit.blur(pixels, bitmap.width, bitmap.height, radius.toInt())
                            ImageIo.fromPixels(blurred, bitmap.width, bitmap.height)
                        }
                        toast(context, "模糊完成")
                    }
                },
                enabled = source != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(GaussianBlurKit.APPLY) }
            Button(
                onClick = {
                    val target = output ?: return@Button
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val bytes = ImageIo.encode(target, Bitmap.CompressFormat.PNG)
                            ImageIo.saveImage(context, "blur_${System.currentTimeMillis()}.png", "image/png", bytes)
                        }
                        toast(context, "已保存到 下载/大肥鱼")
                    }
                },
                enabled = output != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存结果") }
            Text(GaussianBlurKit.NOTE, style = MaterialTheme.typography.labelSmall)
        }
    }
}
