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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 滤镜调色 —— 预设来自 `o44`（10 值），滑杆为曝光/对比/饱和/色温/暗角。 */
@Composable
fun FilterStudioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var output by remember { mutableStateOf<Bitmap?>(null) }
    var preset by remember { mutableStateOf(FilterPreset.NONE) }
    var adjust by remember { mutableStateOf(ImageFilterKit.Adjust()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            source = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            output = null
            preset = FilterPreset.NONE
            adjust = ImageFilterKit.Adjust()
        }
    }

    fun render() {
        val bitmap = source ?: return
        scope.launch {
            output = withContext(Dispatchers.IO) {
                val pixels = ImageIo.toPixels(bitmap)
                val filtered = ImageFilterKit.applyPreset(pixels, bitmap.width, preset)
                val adjusted = ImageFilterKit.adjust(filtered, bitmap.width, bitmap.height, adjust)
                ImageIo.fromPixels(adjusted, bitmap.width, bitmap.height)
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("滤镜调色") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewImage(output ?: source, "选择图片后调色")
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (source == null) "选择图片" else "更换图片")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (item in FilterPreset.entries) {
                    FilterChip(selected = preset == item, onClick = { preset = item }, label = { Text(item.label.take(4)) })
                }
            }
            Text(ImageFilterKit.EXPOSURE)
            Slider(value = adjust.exposure, onValueChange = { adjust = adjust.copy(exposure = it) }, valueRange = -1f..1f)
            Text(ImageFilterKit.CONTRAST)
            Slider(value = adjust.contrast, onValueChange = { adjust = adjust.copy(contrast = it) }, valueRange = -1f..1f)
            Text(ImageFilterKit.SATURATION)
            Slider(value = adjust.saturation, onValueChange = { adjust = adjust.copy(saturation = it) }, valueRange = -1f..1f)
            Text(ImageFilterKit.TEMPERATURE)
            Slider(value = adjust.temperature, onValueChange = { adjust = adjust.copy(temperature = it) }, valueRange = -1f..1f)
            Text(ImageFilterKit.VIGNETTE)
            Slider(value = adjust.vignette, onValueChange = { adjust = adjust.copy(vignette = it) }, valueRange = 0f..1f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { render() }, enabled = source != null, modifier = Modifier.weight(1f)) {
                    Text("应用")
                }
                TextButton(onClick = { adjust = ImageFilterKit.Adjust(); output = null }) {
                    Text(ImageFilterKit.RESET)
                }
            }
            Button(
                onClick = {
                    val target = output ?: return@Button
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val bytes = ImageIo.encode(target, Bitmap.CompressFormat.JPEG, 95)
                            ImageIo.saveImage(context, "filter_${System.currentTimeMillis()}.jpg", "image/jpeg", bytes)
                        }
                        toast(context, "已保存到 下载/大肥鱼")
                    }
                },
                enabled = output != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存结果") }
            Text(
                "预设与滑杆叠加生效；预览在设备端计算，不上传图片。",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
