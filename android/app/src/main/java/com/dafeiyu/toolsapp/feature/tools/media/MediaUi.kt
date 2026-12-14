package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

@Composable
fun PreviewImage(bitmap: Bitmap?, empty: String, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(220.dp).background(Color(0xFF1B1B1B)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap == null) {
            Text(empty, color = Color(0xFFCCCCCC), modifier = Modifier.padding(16.dp))
        } else {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(4.dp),
            )
        }
    }
}
