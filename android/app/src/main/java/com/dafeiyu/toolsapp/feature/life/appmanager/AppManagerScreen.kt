package com.dafeiyu.toolsapp.feature.life.appmanager

import androidx.activity.compose.BackHandler

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppManagerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var denied by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }
    var sortByTime by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<InstalledApp?>(null) }
    BackHandler(enabled = selected != null) { selected = null }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching { queryApps(context) }.getOrElse { emptyList() }
        }
        apps = loaded
        denied = loaded.isEmpty()
        loading = false
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(AppManagerKit.TITLE) }) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(AppManagerKit.SEARCH_HINT) },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        TextButton(onClick = { query = "" }) { Text(AppManagerKit.CLEAR_SEARCH) }
                    }
                },
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = !showSystem,
                    onClick = { showSystem = false },
                    label = { Text(AppManagerKit.USER_TAB) },
                )
                FilterChip(
                    selected = showSystem,
                    onClick = { showSystem = true },
                    label = { Text(AppManagerKit.SYSTEM_TAB) },
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { sortByTime = !sortByTime }) {
                    Text(
                        AppManagerKit.SORT_LABEL + " · " +
                            (if (sortByTime) AppManagerKit.SORT_TIME else AppManagerKit.SORT_NAME),
                    )
                }
            }
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
                denied -> Card(Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(AppManagerKit.LIST_PERMISSION, style = MaterialTheme.typography.titleMedium)
                        Text(AppManagerKit.ANDROID11_HINT, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }) { Text(AppManagerKit.APP_INFO) }
                    }
                }
                else -> {
                    val list = AppManagerKit.filter(apps, showSystem, query, sortByTime)
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(list, key = { it.pkg }) { app ->
                            AppRow(app = app, onClick = { selected = app })
                        }
                    }
                }
            }
        }
    }

    val current = selected
    if (current != null) {
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(current.label, style = MaterialTheme.typography.titleLarge)
                Text(current.pkg, style = MaterialTheme.typography.bodySmall)
                Text(AppManagerKit.EXPORT_PERMISSION, style = MaterialTheme.typography.bodySmall)
                AppAction(AppManagerKit.OPEN) {
                    val intent = context.packageManager.getLaunchIntentForPackage(current.pkg)
                    if (intent == null) toast(context, AppManagerKit.OPEN_FAIL)
                    else runCatching {
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure { toast(context, AppManagerKit.OPEN_FAIL) }
                    selected = null
                }
                AppAction(AppManagerKit.APP_INFO) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${current.pkg}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure { toast(context, AppManagerKit.OPEN_FAIL) }
                    selected = null
                }
                AppAction(AppManagerKit.UNINSTALL) {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_DELETE, Uri.parse("package:${current.pkg}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure { toast(context, AppManagerKit.OPEN_FAIL) }
                    selected = null
                }
                AppAction(AppManagerKit.SHARE) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, AppManagerKit.shareText(current))
                    }
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(send, AppManagerKit.SHARE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure { toast(context, AppManagerKit.SHARE_FAIL) }
                    selected = null
                }
                AppAction(AppManagerKit.EXPORT_APK) {
                    selected = null
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { exportApk(context, current) }
                        toast(context, if (ok == null) AppManagerKit.APK_OK else ok)
                    }
                }
                AppAction(AppManagerKit.EXPORT_ICON) {
                    selected = null
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { exportIcon(context, current) }
                        toast(context, if (ok == null) AppManagerKit.ICON_OK else ok)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, onClick: () -> Unit) {
    val context = LocalContext.current
    val icon by produceState<Bitmap?>(null, app.pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                drawableToBitmap(context.packageManager.getApplicationIcon(app.pkg))
            }.getOrNull()
        }
    }
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val bmp = icon
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Box(Modifier.size(40.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    app.pkg + (if (app.version.isBlank()) "" else " · " + app.version),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
            }
            Text(
                AppManagerKit.installedText(app),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun AppAction(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(text) }
}

private fun queryApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val infos = if (Build.VERSION.SDK_INT >= 33) {
        pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
    } else {
        @Suppress("DEPRECATION")
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
    }
    return infos.map { info ->
        InstalledApp(
            label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(info.packageName),
            pkg = info.packageName,
            system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            version = runCatching {
                pm.getPackageInfo(info.packageName, 0).versionName ?: ""
            }.getOrDefault(""),
            installedAt = runCatching {
                pm.getPackageInfo(info.packageName, 0).firstInstallTime
            }.getOrDefault(0L),
        )
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap
    val size = 128
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    return bmp
}

private fun exportApk(context: Context, app: InstalledApp): String? = runCatching {
    val source = context.packageManager.getApplicationInfo(app.pkg, 0).sourceDir
    val bytes = java.io.File(source).readBytes()
    saveDownload(context, AppManagerKit.apkFileName(app), "application/vnd.android.package-archive", bytes)
    null
}.getOrElse { AppManagerKit.APK_FAIL }

private fun exportIcon(context: Context, app: InstalledApp): String? = runCatching {
    val bmp = drawableToBitmap(context.packageManager.getApplicationIcon(app.pkg))
    val out = java.io.ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    saveDownload(context, AppManagerKit.iconFileName(app), "image/png", out.toByteArray())
    null
}.getOrElse { AppManagerKit.ICON_FAIL }

private fun saveDownload(context: Context, name: String, mime: String, bytes: ByteArray): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/大肥鱼")
    }
    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
    com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, name, "应用管理")
    return true
}

private fun toast(context: Context, text: String) {
    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}
