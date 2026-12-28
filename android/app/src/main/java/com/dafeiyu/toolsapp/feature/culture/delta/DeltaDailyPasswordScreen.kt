package com.dafeiyu.toolsapp.feature.culture.delta

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dafeiyu.toolsapp.ui.design.Card
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DeltaDailyPasswordScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var payload by remember { mutableStateOf<DeltaKit.Payload?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        val parsed = withContext(Dispatchers.IO) {
            runCatching {
                    MediaNet.getBytes(DeltaKit.URL, readTimeoutMs = 3_000).getOrNull()
                        ?.let { bytes -> DeltaKit.parse(String(bytes, Charsets.UTF_8)) }
            }.getOrNull()
        }
        payload = parsed?.takeIf { it.entries.isNotEmpty() } ?: DeltaKit.offline()
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(DeltaKit.TITLE) },
                actions = { TextButton(onClick = { reload += 1 }) { Text("刷新") } },
            )
        },
    ) { inner ->
    LazyColumn(
        Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            loading -> item { Text("加载中…") }
            error != null -> item {
                Column {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(DeltaKit.RETRY) }
                }
            }
            payload == null || payload!!.entries.isEmpty() -> item {
                Text(DeltaKit.EMPTY, style = MaterialTheme.typography.titleMedium)
                Text(DeltaKit.NOT_UPDATED, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> {
                item {
                    val info = payload!!
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(info.date.ifBlank { "--" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${DeltaKit.TOTAL} ${info.total}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(payload!!.entries) { entry ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(entry.map.ifBlank { "--" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.password.ifBlank { "--" }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(entry.password))
                                    Toast.makeText(
                                        context,
                                        DeltaKit.COPY_PREFIX + entry.map + DeltaKit.COPY_MIDDLE + entry.password,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }) { Text("复制") }
                            }
                            if (entry.location.isNotBlank()) {
                                Text(entry.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (entry.images.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(entry.images) { url ->
                                        RemoteThumb(
                                            url,
                                            Modifier
                                                .size(88.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { openLink(context, url) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
    }
}
