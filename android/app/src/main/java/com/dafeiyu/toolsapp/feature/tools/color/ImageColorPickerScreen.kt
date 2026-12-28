package com.dafeiyu.toolsapp.feature.tools.color

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlin.math.min
import kotlin.math.roundToInt

/** 图片取色 —— `pd7`：选图后可缩放查看，点击像素读取颜色并复制。 */
@Composable
fun ImageColorPickerScreen() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var picked by remember { mutableStateOf<String?>(null) }
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 6f)
        offset += panChange
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            bitmap = ImageColorModel.loadBitmap(context, uri)
            scale = 1f
            offset = Offset.Zero
            picked = null
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("图片取色") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("从图片中准确读取颜色", style = MaterialTheme.typography.titleMedium)
            Text(
                "支持双指放大查看细节，取色点始终对应实际像素",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = { launcher.launch("image/*") }) { Text("选择图片") }

            BoxWithConstraints(
                Modifier.fillMaxWidth().height(360.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val bmp = bitmap
                val boxW = constraints.maxWidth.toFloat()
                val boxH = constraints.maxHeight.toFloat()
                if (bmp == null) {
                    Text("待取色图片", Modifier.align(Alignment.Center))
                } else {
                    val fit = min(boxW / bmp.width, boxH / bmp.height)
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y,
                            )
                            .pointerInput(bmp) {
                                detectTapGestures { pos ->
                                    val cx = boxW / 2f
                                    val cy = boxH / 2f
                                    val localX = (pos.x - cx - offset.x) / scale + cx
                                    val localY = (pos.y - cy - offset.y) / scale + cy
                                    val left = (boxW - bmp.width * fit) / 2f
                                    val top = (boxH - bmp.height * fit) / 2f
                                    val px = ((localX - left) / fit).roundToInt()
                                        .coerceIn(0, bmp.width - 1)
                                    val py = ((localY - top) / fit).roundToInt()
                                        .coerceIn(0, bmp.height - 1)
                                    picked = ImageColorModel.pixelHex(bmp, px, py)
                                }
                            }
                            .transformable(transformState),
                    )
                }
            }

            picked?.let { hex ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                            .background(Color(android.graphics.Color.parseColor(hex))),
                    )
                    Text(hex, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        writeClipboardText(context, hex)
                        toast(context, "已复制 $hex")
                    }) { Text("复制") }
                }
            }
        }
    }
}
