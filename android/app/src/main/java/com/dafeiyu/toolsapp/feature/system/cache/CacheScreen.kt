package com.dafeiyu.toolsapp.feature.system.cache

import android.content.Context
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 缓存管理屏 —— 屏入口 `m5d.b`。七类缓存、全部清理确认文案均与样本一致；
 * 非 webview 单项确认正文未在样本中单独出现，此处复用该项描述作为正文。
 */
@Composable
fun CacheScreen() {
    val context = LocalContext.current
    val controller = remember(context) {
        CacheController(
            CacheDirs(
                appCache = context.cacheDir,
                externalCache = context.externalCacheDir,
                codeCache = context.codeCacheDir,
                noBackup = context.noBackupFilesDir,
                webview = File(context.applicationInfo.dataDir, "app_webview"),
                coilDisk = File(context.cacheDir, "image_cache"),
            ),
        ) { kind ->
            when (kind) {
                CacheKind.WEBVIEW -> {
                    WebView(context).clearCache(true)
                    WebStorage.getInstance().deleteAllData()
                }
                CacheKind.RADIO -> context
                    .getSharedPreferences("radio", Context.MODE_PRIVATE)
                    .edit()
                    .remove("radio_catalog")
                    .apply()
                else -> Unit
            }
        }
    }

    var sizes by remember { mutableStateOf<Map<CacheKind, Long>>(emptyMap()) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var pendingOne by remember { mutableStateOf<CacheKind?>(null) }
    var pendingAll by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        sizes = withContext(Dispatchers.IO) { controller.sizes() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("缓存管理") },
                actions = {
                    TextButton(onClick = { pendingAll = true }) { Text("全部清理") }
                },
            )
        },
    ) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner)) {
            items(CacheKind.entries) { kind ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { pendingOne = kind }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(kind.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            kind.desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        CacheController.formatSize(sizes[kind] ?: 0L),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    TextButton(onClick = { pendingOne = kind }) { Text("清理") }
                }
                HorizontalDivider()
            }
        }
    }

    pendingOne?.let { kind ->
        AlertDialog(
            onDismissRequest = { pendingOne = null },
            title = { Text(CacheCopy.oneTitle(kind.title)) },
            text = {
                Text(
                    if (kind == CacheKind.WEBVIEW) CacheCopy.WEBVIEW_BODY else kind.desc,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        controller.clear(kind)
                        pendingOne = null
                        refreshKey++
                    },
                ) { Text(CacheCopy.CLEAR_ONE_CONFIRM) }
            },
            dismissButton = {
                TextButton(onClick = { pendingOne = null }) { Text(CacheCopy.CANCEL) }
            },
        )
    }

    if (pendingAll) {
        AlertDialog(
            onDismissRequest = { pendingAll = false },
            title = { Text(CacheCopy.CLEAR_ALL_TITLE) },
            text = { Text(CacheCopy.CLEAR_ALL_BODY) },
            confirmButton = {
                TextButton(
                    onClick = {
                        controller.clearAll()
                        pendingAll = false
                        refreshKey++
                    },
                ) { Text(CacheCopy.CLEAR_ALL_CONFIRM) }
            },
            dismissButton = {
                TextButton(onClick = { pendingAll = false }) { Text(CacheCopy.CANCEL) }
            },
        )
    }
}
