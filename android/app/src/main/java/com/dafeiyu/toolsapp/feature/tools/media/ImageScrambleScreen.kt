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

/** 混淆图 —— `nx9`；希尔伯特曲线像素置换，可逆。 */
@Composable
fun ImageScrambleScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var output by remember { mutableStateOf<Bitmap?>(null) }
    var rounds by remember { mutableStateOf(1f) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            source = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            output = null
        }
    }

    fun transform(reverse: Boolean) {
        val bitmap = source ?: return
        scope.launch {
            output = withContext(Dispatchers.IO) {
                val pixels = ImageIo.toPixels(bitmap)
                val result = if (reverse) {
                    HilbertKit.unscramble(pixels, bitmap.width, bitmap.height, rounds.toInt())
                } else {
                    HilbertKit.scramble(pixels, bitmap.width, bitmap.height, rounds.toInt())
                }
                ImageIo.fromPixels(result, bitmap.width, bitmap.height)
            }
            toast(context, if (reverse) "已还原" else "已混淆")
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(HilbertKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(output ?: source, HilbertKit.EMPTY)
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (source == null) "选择图片" else "更换图片")
            }
            Text("${HilbertKit.ROUNDS}：${rounds.toInt()}")
            Slider(value = rounds, onValueChange = { rounds = it }, valueRange = 1f..8f, steps = 6)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { transform(false) }, enabled = source != null, modifier = Modifier.weight(1f)) {
                    Text(HilbertKit.SCRAMBLE)
                }
                Button(onClick = { transform(true) }, enabled = output != null, modifier = Modifier.weight(1f)) {
                    Text(HilbertKit.RESTORE)
                }
            }
            Button(
                onClick = {
                    val target = output ?: return@Button
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val bytes = ImageIo.encode(target, Bitmap.CompressFormat.PNG)
                            ImageIo.saveImage(context, "scramble_${System.currentTimeMillis()}.png", "image/png", bytes)
                        }
                        toast(context, "已保存到 下载/大肥鱼")
                    }
                },
                enabled = output != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存结果") }
            Text(HilbertKit.NOTE, style = MaterialTheme.typography.labelSmall)
        }
    }
}
