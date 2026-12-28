package com.dafeiyu.toolsapp.feature.tools.generate

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels.GenImage
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo

/** 组 H 共用界面：标题栏 + 预览图 + 导出。 */
@Composable
fun GenScaffold(title: String, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(12.dp)
                .verticalScroll(rememberScrollState()),
            content = content,
        )
    }
}

@Composable
fun GenPreview(image: GenImage?, modifier: Modifier = Modifier.fillMaxWidth(), contentDescription: String? = null) {
    if (image == null) return
    val bitmap = remember(image) {
        ImageIo.fromPixels(image.pixels, image.width, image.height).asImageBitmap()
    }
    Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        alignment = Alignment.Center,
    )
}

fun saveGenImage(context: Context, image: GenImage, name: String): Boolean {
    val bitmap = ImageIo.fromPixels(image.pixels, image.width, image.height)
    val bytes = ImageIo.encode(bitmap, Bitmap.CompressFormat.PNG, 100)
    return ImageIo.saveImage(context, name, "image/png", bytes) != null
}

fun saveGenSvg(context: Context, name: String, svg: String): Boolean =
    ImageIo.saveText(context, name, svg) != null
