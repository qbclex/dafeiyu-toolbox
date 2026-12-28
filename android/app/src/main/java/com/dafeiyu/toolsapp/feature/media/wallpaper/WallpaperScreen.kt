package com.dafeiyu.toolsapp.feature.media.wallpaper

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import com.dafeiyu.toolsapp.feature.tools.media.PreviewImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperScreen(lock: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(lock) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val manager = WallpaperManager.getInstance(context)
                val flag = if (lock) WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM
                val drawable = manager.getDrawable(flag) ?: return@runCatching null
                when (drawable) {
                    is BitmapDrawable -> drawable.bitmap
                    else -> Bitmap.createBitmap(
                        drawable.intrinsicWidth.coerceAtLeast(1),
                        drawable.intrinsicHeight.coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888,
                    ).also { canvas -> drawable.setBounds(0, 0, canvas.width, canvas.height); drawable.draw(Canvas(canvas)) }
                }
            }
        }
        loaded.onSuccess { bitmap = it }.onFailure { status = WallpaperKit.PERMISSION }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(WallpaperKit.title(lock)) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(WallpaperKit.label(lock), style = MaterialTheme.typography.bodySmall)
            PreviewImage(bitmap, WallpaperKit.EMPTY)
            Button(
                enabled = bitmap != null,
                onClick = {
                    val image = bitmap ?: return@Button
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            ImageIo.saveImage(
                                context,
                                WallpaperKit.fileName(lock, System.currentTimeMillis()),
                                "image/jpeg",
                                ImageIo.encode(image, Bitmap.CompressFormat.JPEG, 95),
                            )
                        }
                        status = if (saved != null) WallpaperKit.DONE else WallpaperKit.PERMISSION
                    }
                },
            ) { Text(WallpaperKit.SAVE) }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
