package com.dafeiyu.toolsapp.feature.collage

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.games.SiteWebBody
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun save(context: android.content.Context, name: String, bitmap: Bitmap, onDone: (Boolean) -> Unit) {
    val bytes = ImageIo.encode(bitmap, Bitmap.CompressFormat.PNG, 100)
    val saved = ImageIo.saveImage(context, name, "image/png", bytes)
    onDone(saved != null)
}

/** 自由拼贴 / 拍立得故事页 —— `zx5.a`。 */
@Composable
fun FreeCollageToolScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var images by remember { mutableStateOf(listOf<Bitmap>()) }
    var layout by remember { mutableStateOf(0) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        images = uris.take(9).mapNotNull { ImageIo.loadBitmap(context, it, 1600) }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("自由拼贴") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(12.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CollageKit.COLLAGE_LAYOUTS) { name ->
                    val idx = CollageKit.COLLAGE_LAYOUTS.indexOf(name)
                    FilterChip(selected = layout == idx, onClick = { layout = idx }, label = { Text(name) })
                }
            }
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.padding(vertical = 8.dp)) {
                Text(if (images.isEmpty()) "选择图片" else "重新选择（${images.size}）")
            }
            Box(Modifier.fillMaxWidth().weight(1f).background(Color.White)) {
                when (layout) {
                    0, 1 -> Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        images.chunked(2).forEach { rowImages ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowImages.forEach { bmp ->
                                    Image(
                                        bmp.asImageBitmap(), null,
                                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)),
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                if (rowImages.size == 1) Box(Modifier.weight(1f))
                            }
                        }
                    }
                    2 -> Row(Modifier.fillMaxSize().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        images.forEach { bmp ->
                            Image(
                                bmp.asImageBitmap(), null,
                                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    else -> Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        images.forEach { bmp ->
                            Image(
                                bmp.asImageBitmap(), null,
                                Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    if (images.isEmpty()) {
                        toast(context, "请先选择图片")
                        return@Button
                    }
                    scope.launch {
                        val out = withContext(Dispatchers.Default) { renderCollage(images, layout) }
                        save(context, "collage_${System.currentTimeMillis()}.png", out) { ok ->
                            toast(context, if (ok) "已保存到相册/大肥鱼" else "保存失败")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) { Text("导出拼贴") }
        }
    }
}

private fun renderCollage(images: List<Bitmap>, layout: Int): Bitmap {
    val width = 1080
    val gap = 16
    val height = when (layout) {
        2 -> width / 2
        else -> width * 3 / 4
    }
    val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    canvas.drawColor(android.graphics.Color.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    when (layout) {
        2 -> {
            val cellW = (width - gap * (images.size + 1)) / images.size.coerceAtLeast(1)
            images.forEachIndexed { i, bmp ->
                val dst = android.graphics.Rect(
                    gap + i * (cellW + gap), gap,
                    gap + i * (cellW + gap) + cellW, height - gap,
                )
                canvas.drawBitmap(bmp, null, dst, paint)
            }
        }
        else -> {
            val cols = if (layout == 3) 1 else 2
            val cellW = (width - gap * (cols + 1)) / cols
            val rows = (images.size + cols - 1) / cols
            val cellH = if (layout == 3) (height - gap * (rows + 1)) / rows.coerceAtLeast(1) else cellW
            images.forEachIndexed { i, bmp ->
                val r = i / cols
                val c = i % cols
                val dst = android.graphics.Rect(
                    gap + c * (cellW + gap), gap + r * (cellH + gap),
                    gap + c * (cellW + gap) + cellW, gap + r * (cellH + gap) + cellH,
                )
                canvas.drawBitmap(bmp, null, dst, paint)
            }
        }
    }
    return out
}

@Composable
fun PolaroidStoryScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var image by remember { mutableStateOf<Bitmap?>(null) }
    var caption by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) image = ImageIo.loadBitmap(context, uri, 1600)
    }

    Scaffold(topBar = { TopAppBar(title = { Text(CollageKit.POLAROID_TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Button(onClick = { picker.launch("image/*") }) { Text(if (image == null) "选择照片" else "更换照片") }
            Card(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Column(Modifier.background(Color.White).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Color(0xFFEEEEEE))) {
                        image?.let {
                            Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Text(
                        CollageKit.polaroidCaption(caption),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Black,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text(CollageKit.POLAROID_CAPTION) },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val src = image
                    if (src == null) {
                        toast(context, "请先选择照片")
                        return@Button
                    }
                    scope.launch {
                        val out = withContext(Dispatchers.Default) {
                            val w = 1080
                            val h = 1440
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = android.graphics.Canvas(bmp)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            val margin = (w * CollageKit.POLAROID_BORDER).toInt()
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                            canvas.drawBitmap(src, null, android.graphics.Rect(margin, margin, w - margin, w - margin), paint)
                            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = android.graphics.Color.BLACK
                                textSize = 54f
                                textAlign = Paint.Align.CENTER
                            }
                            canvas.drawText(
                                CollageKit.polaroidCaption(caption),
                                w / 2f,
                                w + 100f,
                                textPaint,
                            )
                            bmp
                        }
                        save(context, "polaroid_${System.currentTimeMillis()}.png", out) { ok ->
                            toast(context, if (ok) "已保存到相册/大肥鱼" else "保存失败")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) { Text("导出拍立得") }
        }
    }
}

@Composable
fun ImageStitchScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var images by remember { mutableStateOf(listOf<Bitmap>()) }
    var vertical by remember { mutableStateOf(true) }
    var gap by remember { mutableStateOf(CollageKit.DEFAULT_GAP.toFloat()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        images = uris.take(12).mapNotNull { ImageIo.loadBitmap(context, it, 2000) }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("长图拼接") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vertical, onClick = { vertical = true }, label = { Text(CollageKit.STITCH_VERTICAL) })
                FilterChip(selected = !vertical, onClick = { vertical = false }, label = { Text(CollageKit.STITCH_HORIZONTAL) })
            }
            Text("间距 ${gap.toInt()} px", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
            Slider(value = gap, onValueChange = { gap = it }, valueRange = 0f..48f)
            Button(onClick = { picker.launch("image/*") }) { Text(if (images.isEmpty()) "选择图片" else "重新选择（${images.size}）") }
            if (images.isNotEmpty()) {
                Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    images.forEach {
                        Image(
                            it.asImageBitmap(), null,
                            Modifier.fillMaxWidth().height(if (vertical) 140.dp else 80.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
            }
            Button(
                onClick = {
                    if (images.size < 2) {
                        toast(context, "至少选择两张图片")
                        return@Button
                    }
                    scope.launch {
                        val out = withContext(Dispatchers.Default) { renderStitch(images, vertical, gap.toInt()) }
                        save(context, "stitch_${System.currentTimeMillis()}.png", out) { ok ->
                            toast(context, if (ok) "已保存到相册/大肥鱼" else "保存失败")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("导出拼接图") }
            Text(
                CollageKit.STITCH_EXPORT_NOTICE,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private fun renderStitch(images: List<Bitmap>, vertical: Boolean, gap: Int): Bitmap {
    val maxWidth = 1080
    val scaled = images.map {
        val w = maxWidth
        val h = (it.height.toFloat() / it.width * w).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(it, w, h, true)
    }
    return if (vertical) {
        val height = scaled.sumOf { it.height } + gap * (scaled.size - 1)
        val bmp = Bitmap.createBitmap(maxWidth, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        var y = 0
        scaled.forEach {
            canvas.drawBitmap(it, 0f, y.toFloat(), null)
            y += it.height + gap
        }
        bmp
    } else {
        val height = scaled.minOf { it.height }
        val width = scaled.sumOf { it.width } + gap * (scaled.size - 1)
        val bmp = Bitmap.createBitmap(width.coerceAtMost(8192), height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        var x = 0
        scaled.forEach {
            canvas.drawBitmap(it, x.toFloat(), 0f, null)
            x += it.width + gap
        }
        bmp
    }
}

/** 带壳截图 —— `wha.e`：渐变画报底 / 多画布比例。 */
@Composable
fun ScreenshotFrameScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var image by remember { mutableStateOf<Bitmap?>(null) }
    var colorIndex by remember { mutableStateOf(0) }
    var themeIndex by remember { mutableStateOf(0) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) image = ImageIo.loadBitmap(context, uri, 2000)
    }

    Scaffold(topBar = { TopAppBar(title = { Text("带壳截图") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(12.dp)) {
            Button(onClick = { picker.launch("image/*") }) { Text(if (image == null) "选择截图" else "更换截图") }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CollageKit.FRAME_THEMES.forEachIndexed { i, name ->
                    FilterChip(selected = themeIndex == i, onClick = { themeIndex = i }, label = { Text(name) })
                }
            }
            LazyRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CollageKit.FRAME_COLORS) { color ->
                    val idx = CollageKit.FRAME_COLORS.indexOf(color)
                    FilterChip(selected = colorIndex == idx, onClick = { colorIndex = idx }, label = { Text(color.name) })
                }
            }
            Box(
                Modifier.fillMaxWidth().padding(vertical = 14.dp).aspectRatio(0.75f)
                    .background(Color(CollageKit.FRAME_COLORS[colorIndex].argb)),
                contentAlignment = Alignment.Center,
            ) {
                image?.let {
                    Image(
                        it.asImageBitmap(), null,
                        Modifier.fillMaxWidth(0.78f).fillMaxSize(0.86f).clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            Button(
                onClick = {
                    val src = image
                    if (src == null) {
                        toast(context, "请先选择截图")
                        return@Button
                    }
                    scope.launch {
                        val out = withContext(Dispatchers.Default) {
                            val w = 1080
                            val h = 1440
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = android.graphics.Canvas(bmp)
                            canvas.drawColor(CollageKit.FRAME_COLORS[colorIndex].argb.toInt())
                            val marginX = (w * 0.11f).toInt()
                            val marginY = (h * 0.07f).toInt()
                            val dst = android.graphics.Rect(marginX, marginY, w - marginX, h - marginY)
                            canvas.drawBitmap(src, null, dst, Paint(Paint.ANTI_ALIAS_FLAG))
                            bmp
                        }
                        save(context, "frame_${System.currentTimeMillis()}.png", out) { ok ->
                            toast(context, if (ok) "已保存到相册/大肥鱼" else "保存失败")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("导出带壳截图") }
            Text(
                CollageKit.FRAME_EXPORT_NOTICE,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** 后盖贴纸集 —— `tm5.P`：stickertop.art 成品展示。 */
@Composable
fun StickerTopScreen() = SiteWebBody("后盖贴纸集", "https://stickertop.art/")
