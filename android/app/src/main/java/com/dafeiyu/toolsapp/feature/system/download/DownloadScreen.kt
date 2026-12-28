package com.dafeiyu.toolsapp.feature.system.download

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.ui.shell.AppCard
import com.dafeiyu.toolsapp.ui.shell.AppSurface
import com.dafeiyu.toolsapp.ui.shell.FishColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 下载管理（v1.10.0 方案 B）：
 *  - Download/大肥鱼：SAF 目录授权（[DownloadRepository]）
 *  - Music/大肥鱼工具箱、Pictures/大肥鱼、Pictures/大肥鱼工具箱：媒体库扫描（[DownloadMediaRepository]）
 * 支持按来源 / 类型筛选、搜索、打开、分享、长按多选与批量删除；
 * 文件旁的「来自 某工具」由 [DownloadCenter] 记录。
 */
@Composable
fun DownloadScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val repo = remember(context) { DownloadRepository(context) }
    val mediaRepo = remember(context) { DownloadMediaRepository(context) }
    val scope = rememberCoroutineScope()
    val sdk = repo.sdkInt

    var files by remember { mutableStateOf<List<DownloadFileItem>>(emptyList()) }
    var warnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    var downloadReady by remember { mutableStateOf(repo.hasAccess()) }
    var mediaReady by remember { mutableStateOf(mediaRepo.hasAccess()) }
    var showRequest by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    var query by remember { mutableStateOf("") }
    var source by remember { mutableStateOf<DownloadSource?>(null) }
    var type by remember { mutableStateOf(DownloadType.ALL) }
    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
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

    fun openSystemSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        runCatching { context.startActivity(intent) }
    }

    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val ok = uri != null && repo.takeTree(uri)
        downloadReady = repo.hasAccess()
        if (ok) {
            refreshTick++
        } else {
            toast("未授权 Download/大肥鱼 目录，可稍后重新授权")
        }
    }
    val mediaPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        mediaReady = mediaRepo.hasAccess()
        refreshTick++
        if (!mediaReady) toast("未授予媒体读取权限，音乐和图片目录暂不可查看")
        if (!downloadReady) {
            runCatching { treeLauncher.launch(repo.initialTreeUri()) }
                .onFailure { toast("无法打开文件夹选择器") }
        }
    }
    val legacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        downloadReady = repo.hasAccess()
        mediaReady = mediaRepo.hasAccess()
        if (downloadReady) refreshTick++ else toast("未授予存储权限，无法读取下载文件")
    }

    fun startAuth() {
        if (sdk <= DownloadAccess.LEGACY_MAX_SDK) {
            legacyLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            return
        }
        when {
            !mediaRepo.hasAccess() -> mediaPermLauncher.launch(mediaRepo.permissions())
            !repo.hasAccess() -> runCatching { treeLauncher.launch(repo.initialTreeUri()) }
                .onFailure { toast("无法打开文件夹选择器") }
            else -> refreshTick++
        }
    }

    fun authDownloadOnly() {
        if (sdk <= DownloadAccess.LEGACY_MAX_SDK) {
            if (repo.hasLegacyRead()) refreshTick++ else openSystemSettings()
        } else {
            runCatching { treeLauncher.launch(repo.initialTreeUri()) }
                .onFailure { toast("无法打开文件夹选择器") }
        }
    }

    fun authMediaOnly() {
        if (sdk <= DownloadAccess.LEGACY_MAX_SDK) {
            legacyLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else {
            mediaPermLauncher.launch(mediaRepo.permissions())
        }
    }

    LaunchedEffect(Unit) {
        downloadReady = repo.hasAccess()
        mediaReady = mediaRepo.hasAccess()
        if (!downloadReady && !mediaReady) showRequest = true
        refreshTick++
    }

    LaunchedEffect(refreshTick, downloadReady, mediaReady) {
        if (!downloadReady && !mediaReady) {
            files = emptyList()
            return@LaunchedEffect
        }
        loading = true
        val (downloadResult, mediaFiles) = withContext(Dispatchers.IO) {
            val d = if (downloadReady) {
                repo.scan()
            } else {
                DownloadRepository.ScanResult(emptyList(), emptyList())
            }
            val m = if (mediaReady) mediaRepo.scan() else emptyList()
            d to m
        }
        files = DownloadCenter.attachLabels(context, downloadResult.files + mediaFiles)
            .sortedByDescending { it.lastModified }
        warnings = downloadResult.warnings
        errorText = downloadResult.error
        loading = false
        if (downloadResult.error != null) showError = true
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
            val success = withContext(Dispatchers.IO) {
                items.all { runCatching { repo.delete(it) }.getOrDefault(false) }
            }
            val hasWrite = repo.hasWriteAccess()
            val hasDownloadSource = items.any { it.source == DownloadSource.DOWNLOAD }
            val message = when {
                success && batch -> DownloadCopy.batchDeleted(items.size)
                success -> DownloadCopy.SINGLE_DELETED
                batch && hasDownloadSource -> DownloadDeleteRules.batch(false, items.size, sdk, hasWrite).message
                !batch && hasDownloadSource -> DownloadDeleteRules.single(false, sdk, hasWrite).message
                batch -> DownloadCopy.PARTIAL_DELETE_FAILED
                else -> "删除失败：只有本应用创建的文件才能直接删除"
            }
            toast(message)
            if (success || (!hasDownloadSource)) {
                refreshTick++
                downloadReady = repo.hasAccess()
            } else {
                downloadReady = repo.hasAccess()
                refreshTick++
            }
            if (batch) exitSelection()
        }
    }

    BackHandler(enabled = selected.isNotEmpty()) { exitSelection() }
    BackHandler(enabled = selected.isEmpty() && query.isNotEmpty()) { query = "" }

    val visible = remember(files, query, source, type) {
        val q = query.trim()
        files.filter { item ->
            (source == null || item.source == source) &&
                (type == DownloadType.ALL || DownloadFileTypes.classify(item.mimeType, item.name) == type) &&
                (q.isEmpty() || item.name.contains(q, ignoreCase = true))
        }.sortedByDescending { it.lastModified }
    }
    val grouped = remember(visible) { visible.groupBy { it.source } }
    val totalSize = remember(files) { files.sumOf { it.size } }
    val summary = when {
        loading && files.isEmpty() -> "正在扫描文件…"
        files.isEmpty() -> "汇总各工具下载与导出的文件"
        else -> "共 ${files.size} 个文件 · ${DownloadList.humanSize(totalSize)}"
    }
    val filtered = query.isNotBlank() || type != DownloadType.ALL || source != null

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        if (selectionMode) {
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable { exitSelection() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, contentDescription = DownloadCopy.CLEAR_SELECTION)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    DownloadCopy.selectionTitle(selected.size),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { shareItems(DownloadList.selected(files, selected)) },
                    enabled = selected.isNotEmpty(),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = DownloadCopy.BATCH_SHARE)
                }
                IconButton(
                    onClick = { pendingBatch = true },
                    enabled = selected.isNotEmpty(),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = DownloadCopy.BATCH_DELETE)
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text("下载管理", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        summary,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("刷新") },
                            onClick = { menuOpen = false; refreshTick++ },
                        )
                        DropdownMenuItem(
                            text = { Text("重新授权 Download/大肥鱼") },
                            onClick = { menuOpen = false; authDownloadOnly() },
                        )
                        if (sdk > DownloadAccess.LEGACY_MAX_SDK) {
                            DropdownMenuItem(
                                text = { Text("授予媒体读取权限") },
                                onClick = { menuOpen = false; authMediaOnly() },
                            )
                        }
                    }
                }
            }
        }

        // 搜索框（常驻胶囊）
        AppSurface(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Row(
                Modifier.padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    modifier = Modifier.weight(1f).padding(vertical = 11.dp),
                    textStyle = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                DownloadCopy.SEARCH_PLACEHOLDER,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    },
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "清空搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
            }
        }

        // 来源筛选
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "src_all") {
                SourceChip("全部", source == null) { source = null }
            }
            items(DownloadSource.entries.toList(), key = { it.key }) { src ->
                SourceChip(src.label, source == src) {
                    source = if (source == src) null else src
                }
            }
        }

        // 类型筛选
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 2.dp),
        ) {
            items(DownloadType.entries.toList(), key = { it.name }) { t ->
                SourceChip(t.label, type == t) {
                    type = if (type == t) DownloadType.ALL else t
                }
            }
        }

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
            )
        }

        when {
            loading && files.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            ) {
                if (sdk > DownloadAccess.LEGACY_MAX_SDK && !downloadReady) {
                    item(key = "auth_download") {
                        AuthBanner(
                            text = "未授权 Download/大肥鱼 目录，下载文件暂不可见",
                            action = "去授权",
                            onClick = { authDownloadOnly() },
                        )
                    }
                }
                if (!mediaReady) {
                    item(key = "auth_media") {
                        AuthBanner(
                            text = "未授予媒体读取权限，音乐 / 图片目录暂不可见",
                            action = "去授权",
                            onClick = { authMediaOnly() },
                        )
                    }
                }
                if (warnings.isNotEmpty()) {
                    item(key = "warnings") {
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            warnings.forEach {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (visible.isEmpty()) {
                    item(key = "empty") { DownloadEmpty(filtered = filtered, loading = loading) }
                } else {
                    DownloadSource.entries.forEach { src ->
                        val list = grouped[src].orEmpty()
                        if (list.isNotEmpty()) {
                            item(key = "header_${src.key}") {
                                SourceHeader(src, list.size, list.sumOf { it.size })
                            }
                            items(list, key = { "${src.key}_${it.key()}" }) { item ->
                                DownloadCard(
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
                                    onOpen = { openItem(item) },
                                    onShare = { shareItems(listOf(item)) },
                                    onDelete = { pendingSingle = item },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRequest) {
        AlertDialog(
            onDismissRequest = { showRequest = false },
            title = { Text("汇总你的下载文件") },
            text = {
                Text(
                    if (sdk <= DownloadAccess.LEGACY_MAX_SDK) {
                        "下载管理会汇总各工具保存在 Download/大肥鱼、Music/大肥鱼工具箱、Pictures/大肥鱼、" +
                            "Pictures/大肥鱼工具箱 里的文件，需要「读取存储」权限。"
                    } else {
                        "下载管理会汇总各工具保存在以下文件夹里的文件：\n" +
                            "· Download/大肥鱼（需要选择该文件夹授权）\n" +
                            "· Music/大肥鱼工具箱、Pictures/大肥鱼、Pictures/大肥鱼工具箱（需要媒体读取权限）\n\n" +
                            "授权后可以在这里搜索、打开、分享或删除这些文件，也可以只授权其中一部分。"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRequest = false
                    startAuth()
                }) { Text("去授权") }
            },
            dismissButton = {
                TextButton(onClick = { showRequest = false }) { Text(DownloadCopy.REQUEST_LATER) }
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
private fun SourceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 13.sp) },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = null,
    )
}

@Composable
private fun AuthBanner(text: String, action: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClick) { Text(action, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun SourceHeader(src: DownloadSource, count: Int, size: Long) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            src.label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "${src.location} · $count 个 · ${DownloadList.humanSize(size)}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DownloadEmpty(filtered: Boolean, loading: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.InsertDriveFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            if (filtered) DownloadCopy.EMPTY_FILTERED_TITLE else DownloadCopy.EMPTY_TITLE,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (filtered) {
                DownloadCopy.EMPTY_FILTERED_SUBTITLE
            } else {
                "各工具导出的文件会保存在：\nDownload/大肥鱼 · Music/大肥鱼工具箱\nPictures/大肥鱼 · Pictures/大肥鱼工具箱"
            },
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadCard(
    item: DownloadFileItem,
    selectionMode: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val type = DownloadFileTypes.classify(item.mimeType, item.name)
    val tint = typeTint(type)
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        corner = 16.dp,
    ) {
        Row(
            Modifier
                .background(if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectionMode) {
                Checkbox(checked = checked, onCheckedChange = { onClick() })
                Spacer(Modifier.width(4.dp))
            } else {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(typeIcon(type), contentDescription = type.label, tint = tint, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val meta = buildString {
                    append(DownloadList.humanSize(item.size))
                    append(" · ")
                    append(type.label)
                    item.toolLabel?.let { append(" · 来自 ").append(it) }
                }
                Text(
                    meta,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!selectionMode) {
                val time = formatTime(item.lastModified)
                if (time.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        time,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "更多",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("打开") },
                            onClick = { menu = false; onOpen() },
                        )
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
}

private fun formatTime(millis: Long): String {
    if (millis <= 0L) return ""
    return runCatching { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis)) }.getOrDefault("")
}

@Composable
private fun typeTint(type: DownloadType): Color = when (type) {
    DownloadType.IMAGE -> FishColors.Green
    DownloadType.VIDEO -> FishColors.Orange
    DownloadType.AUDIO -> FishColors.Blue
    DownloadType.DOCUMENT -> FishColors.SeaDeep
    DownloadType.ARCHIVE -> FishColors.Red
    DownloadType.APK -> MaterialTheme.colorScheme.primary
    DownloadType.ALL, DownloadType.OTHER -> FishColors.Blue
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