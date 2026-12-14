package com.dafeiyu.toolsapp.feature.system.download

import androidx.activity.compose.BackHandler

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 屏入口 `owc.f`（权限弹窗与骨架）+ `r41`（标题“下载管理”）。
 * 列表行、多选工具栏、分享/删除/打开逻辑来自 `owc.D/a0/l`、`nb0`、`nv2`、`he3`。
 */
@Composable
fun DownloadScreen() {
    val context = LocalContext.current
    val repo = remember(context) { DownloadRepository(context) }
    val scope = rememberCoroutineScope()
    val sdk = repo.sdkInt

    var files by remember { mutableStateOf<List<DownloadFileItem>>(emptyList()) }
    var warnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    var hasAccess by remember { mutableStateOf(repo.hasAccess()) }
    var showRequest by remember { mutableStateOf(false) }
    var showDenied by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf(DownloadType.ALL) }
    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    BackHandler(enabled = selected.isNotEmpty()) { selected = emptySet() }
    var menuOpen by remember { mutableStateOf(false) }

    var pendingSingle by remember { mutableStateOf<DownloadFileItem?>(null) }
    var pendingBatch by remember { mutableStateOf(false) }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    fun exitSelection() {
        selectionMode = false
        selected = emptySet()
    }

    fun openSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        runCatching { context.startActivity(intent) }
    }

    val legacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        hasAccess = repo.hasAccess()
        if (hasAccess) {
            refreshTick++
        } else {
            showDenied = true
        }
    }
    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val ok = uri != null && repo.takeTree(uri)
        hasAccess = repo.hasAccess()
        if (ok && hasAccess) {
            refreshTick++
        } else {
            showDenied = true
        }
    }

    LaunchedEffect(Unit) {
        hasAccess = repo.hasAccess()
        if (hasAccess) refreshTick++ else showRequest = true
    }

    LaunchedEffect(refreshTick, hasAccess) {
        if (!hasAccess) return@LaunchedEffect
        loading = true
        val result = withContext(Dispatchers.IO) { repo.scan() }
        files = result.files
        warnings = result.warnings
        errorText = result.error
        loading = false
        if (result.error != null) showError = true
    }

    fun openItem(item: DownloadFileItem) {
        val uri = repo.itemUri(item)
        if (uri == null) {
            toast(if (!item.available) DownloadCopy.OPEN_MISSING else DownloadCopy.NO_APP)
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType?.takeIf { it.isNotBlank() } ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, DownloadCopy.openChooserTitle(item.name)))
        }.onFailure { toast(DownloadCopy.NO_APP) }
    }

    fun shareItems(items: List<DownloadFileItem>) {
        val uris = items.mapNotNull { repo.itemUri(it) }
        if (uris.isEmpty()) {
            toast(DownloadCopy.OPEN_MISSING)
            return
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                this.type = items.first().mimeType?.takeIf { it.isNotBlank() } ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                this.type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            context.startActivity(Intent.createChooser(intent, DownloadCopy.shareChooserTitle(uris.size)))
        }.onFailure { toast(DownloadCopy.SHARE_FAILED) }
    }

    fun deleteItems(items: List<DownloadFileItem>, batch: Boolean) {
        if (items.isEmpty()) return
        scope.launch {
            val success = withContext(Dispatchers.IO) { items.all { repo.delete(it) } }
            val hasWrite = repo.hasWriteAccess()
            val outcome = if (batch) {
                DownloadDeleteRules.batch(success, items.size, sdk, hasWrite)
            } else {
                DownloadDeleteRules.single(success, sdk, hasWrite)
            }
            toast(outcome.message)
            if (outcome.needsReauth) {
                hasAccess = false
                showDenied = true
            } else if (success) {
                refreshTick++
            }
            if (batch) exitSelection()
        }
    }

    Scaffold(
        topBar = {
            if (selectionMode) {
                TopAppBar(
                    title = { Text(DownloadCopy.selectionTitle(selected.size)) },
                    navigationIcon = {
                        IconButton(onClick = { exitSelection() }) {
                            Icon(Icons.Filled.Close, contentDescription = DownloadCopy.CLEAR_SELECTION)
                        }
                    },
                    actions = {
                        IconButton(onClick = { shareItems(DownloadList.selected(files, selected)) }) {
                            Icon(Icons.Filled.Share, contentDescription = DownloadCopy.BATCH_SHARE)
                        }
                        IconButton(onClick = { pendingBatch = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = DownloadCopy.BATCH_DELETE)
                        }
                    },
                )
            } else {
                TopAppBar(
                    title = { Text("下载管理") },
                    actions = {
                        IconButton(onClick = {
                            searching = !searching
                            if (!searching) query = ""
                        }) {
                            Icon(Icons.Filled.Search, contentDescription = DownloadCopy.SEARCH_PLACEHOLDER)
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(DownloadCopy.deniedAction(sdk)) },
                                    onClick = {
                                        menuOpen = false
                                        if (DownloadAccess.usesLegacyStorage(sdk)) {
                                            openSettings()
                                        } else {
                                            treeLauncher.launch(repo.initialTreeUri())
                                        }
                                    },
                                )
                            }
                        }
                    },
                )
            }
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            if (searching) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(DownloadCopy.SEARCH_PLACEHOLDER) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { query = ""; searching = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "关闭搜索")
                        }
                    },
                    singleLine = true,
                )
            }

            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DownloadType.values().toList()) { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.label) },
                    )
                }
            }

            if (warnings.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    warnings.forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val visible = DownloadList.visible(files, query, type)
            when {
                !hasAccess -> PermissionPrompt(
                    body = DownloadCopy.deniedBody(sdk),
                    onRetry = { showRequest = true },
                )
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                visible.isEmpty() -> EmptyState(
                    filtered = searching && query.isNotBlank() || type != DownloadType.ALL,
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(visible, key = { it.key() }) { item ->
                        DownloadRow(
                            item = item,
                            selectionMode = selectionMode,
                            checked = item.key() in selected,
                            onClick = {
                                if (selectionMode) {
                                    val next = DownloadList.toggleSelection(selected, item.key())
                                    selected = next
                                    if (next.isEmpty()) selectionMode = false
                                } else {
                                    openItem(item)
                                }
                            },
                            onLongClick = {
                                selectionMode = true
                                selected = DownloadList.toggleSelection(selected, item.key())
                            },
                            onShare = { shareItems(listOf(item)) },
                            onDelete = { pendingSingle = item },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showRequest) {
        AlertDialog(
            onDismissRequest = { showRequest = false },
            title = {
                Text(
                    if (DownloadAccess.usesLegacyStorage(sdk)) DownloadCopy.REQUEST_TITLE_LEGACY
                    else DownloadCopy.REQUEST_TITLE_MODERN,
                )
            },
            text = { Text(DownloadCopy.requestBody(sdk, Build.VERSION.RELEASE)) },
            confirmButton = {
                TextButton(onClick = {
                    showRequest = false
                    if (DownloadAccess.usesLegacyStorage(sdk)) {
                        legacyLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                    } else {
                        treeLauncher.launch(repo.initialTreeUri())
                    }
                }) { Text(DownloadCopy.REQUEST_CONFIRM) }
            },
            dismissButton = {
                TextButton(onClick = { showRequest = false }) { Text(DownloadCopy.REQUEST_LATER) }
            },
        )
    }

    if (showDenied) {
        AlertDialog(
            onDismissRequest = { showDenied = false },
            title = { Text(DownloadCopy.DENIED_TITLE) },
            text = { Text(DownloadCopy.deniedBody(sdk)) },
            confirmButton = {
                TextButton(onClick = {
                    showDenied = false
                    if (DownloadAccess.usesLegacyStorage(sdk)) {
                        openSettings()
                    } else {
                        treeLauncher.launch(repo.initialTreeUri())
                    }
                }) { Text(DownloadCopy.deniedAction(sdk)) }
            },
            dismissButton = {
                TextButton(onClick = { showDenied = false }) { Text(DownloadCopy.REQUEST_LATER) }
            },
        )
    }

    if (showError && errorText != null) {
        AlertDialog(
            onDismissRequest = { showError = false },
            title = { Text(DownloadCopy.LOAD_FAILED) },
            text = { Text(errorText.orEmpty()) },
            confirmButton = {
                TextButton(onClick = { showError = false }) { Text(DownloadCopy.REQUEST_LATER) }
            },
        )
    }

    pendingSingle?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingSingle = null },
            title = { Text(DownloadCopy.SINGLE_DELETE_TITLE) },
            text = { Text(DownloadCopy.singleDeleteBody(target.name)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingSingle = null
                    deleteItems(listOf(target), batch = false)
                }) { Text(DownloadCopy.DELETE) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSingle = null }) { Text(DownloadCopy.CANCEL) }
            },
        )
    }

    if (pendingBatch) {
        AlertDialog(
            onDismissRequest = { pendingBatch = false },
            title = { Text(DownloadCopy.BATCH_DELETE_TITLE) },
            text = { Text(DownloadCopy.batchDeleteBody(selected.size)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingBatch = false
                    deleteItems(DownloadList.selected(files, selected), batch = true)
                }) { Text(DownloadCopy.DELETE) }
            },
            dismissButton = {
                TextButton(onClick = { pendingBatch = false }) { Text(DownloadCopy.CANCEL) }
            },
        )
    }
}

@Composable
private fun PermissionPrompt(body: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(body, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onRetry) { Text(DownloadCopy.REQUEST_CONFIRM) }
    }
}

@Composable
private fun EmptyState(filtered: Boolean) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            DownloadCopy.emptyTitle(filtered),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            DownloadCopy.emptySubtitle(filtered),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadRow(
    item: DownloadFileItem,
    selectionMode: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val type = DownloadFileTypes.classify(item.mimeType, item.name)
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Checkbox(checked = checked, onCheckedChange = { onClick() })
        } else {
            Icon(
                imageVector = typeIcon(type),
                contentDescription = type.label,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(
                item.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${DownloadList.humanSize(item.size)} · ${type.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!selectionMode) {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(DownloadCopy.SHARE) },
                        onClick = { menu = false; onShare() },
                    )
                    DropdownMenuItem(
                        text = { Text(DownloadCopy.DELETE) },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        }
    }
}

private fun typeIcon(type: DownloadType): ImageVector = when (type) {
    DownloadType.IMAGE -> Icons.Filled.Image
    DownloadType.VIDEO -> Icons.Filled.Movie
    DownloadType.DOCUMENT -> Icons.Filled.Description
    DownloadType.AUDIO -> Icons.Filled.Audiotrack
    DownloadType.ARCHIVE -> Icons.Filled.FolderZip
    DownloadType.APK -> Icons.Filled.Android
    DownloadType.ALL, DownloadType.OTHER -> Icons.Filled.InsertDriveFile
}
