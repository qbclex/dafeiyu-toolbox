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

/** 曲线调色 —— `ut9`；RGB/独立通道五点曲线。 */
@Composable
fun CurvesToolScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var output by remember { mutableStateOf<Bitmap?>(null) }
    var channel by remember { mutableStateOf(CurvesKit.Channel.RGB) }
    var outputs by remember { mutableStateOf(CurvesKit.defaultOutputs) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            source = withContext(Dispatchers.IO) { ImageIo.loadBitmap(context, uri) }
            output = null
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(CurvesKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PreviewImage(output ?: source, "选择图片后调曲线")
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (source == null) "选择图片" else "更换图片")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (item in CurvesKit.Channel.entries) {
                    FilterChip(selected = channel == item, onClick = { channel = item }, label = { Text(item.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (preset in CurvesKit.presets) {
                    FilterChip(
                        selected = outputs == preset.outputs,
                        onClick = { outputs = preset.outputs },
                        label = { Text(preset.label) },
                    )
                }
            }
            for (i in CurvesKit.inputs.indices) {
                Text("${CurvesKit.POINT_LABEL} ${i + 1}（输入 ${CurvesKit.inputs[i]} → 输出 ${outputs[i]}）")
                Slider(
                    value = outputs[i].toFloat(),
                    onValueChange = { value ->
                        outputs = outputs.toMutableList().also { it[i] = value.toInt() }
                    },
                    valueRange = 0f..255f,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val bitmap = source ?: return@Button
                        scope.launch {
                            output = withContext(Dispatchers.IO) {
                                val pixels = ImageIo.toPixels(bitmap)
                                val mapped = CurvesKit.apply(pixels, channel, outputs)
                                ImageIo.fromPixels(mapped, bitmap.width, bitmap.height)
                            }
                            toast(context, "曲线已应用")
                        }
                    },
                    enabled = source != null,
                    modifier = Modifier.weight(1f),
                ) { Text(CurvesKit.APPLY) }
                TextButton(onClick = { outputs = CurvesKit.defaultOutputs; output = null }) {
                    Text(CurvesKit.RESET)
                }
            }
            Button(
                onClick = {
                    val target = output ?: return@Button
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val bytes = ImageIo.encode(target, Bitmap.CompressFormat.PNG)
                            ImageIo.saveImage(context, "curves_${System.currentTimeMillis()}.png", "image/png", bytes)
                        }
                        toast(context, "已保存到 下载/大肥鱼")
                    }
                },
                enabled = output != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存结果") }
            Text(CurvesKit.CHANNEL_HINT, style = MaterialTheme.typography.labelSmall)
        }
    }
}
