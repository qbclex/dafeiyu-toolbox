package com.dafeiyu.toolsapp.feature.system.download

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.net.URLConnection

/**
 * `gf3` 扫描逻辑 + `y6.t` 删除链路的 Android 实现。
 *
 * SAF 树来自系统持久化授权（`ujd.l0`/`ujd.d0`），不额外写 prefs。
 */
class DownloadRepository(private val context: Context) {

    val sdkInt: Int = Build.VERSION.SDK_INT

    private val resolver get() = context.contentResolver

    fun hasLegacyRead(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED

    fun hasLegacyWrite(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED

    fun persistedTree(): Uri? =
        resolver.persistedUriPermissions
            .asSequence()
            .map { it.uri }
            .firstOrNull { isTargetTree(it) }

    fun hasAccess(): Boolean =
        DownloadAccess.canRead(sdkInt, hasLegacyRead(), persistedTree() != null)

    fun hasWriteAccess(): Boolean {
        val treeWrite = resolver.persistedUriPermissions.any {
            it.isWritePermission && isTargetTree(it.uri)
        }
        return DownloadAccess.canDelete(sdkInt, hasLegacyWrite(), treeWrite)
    }

    fun initialTreeUri(): Uri =
        DocumentsContract.buildTreeDocumentUri(
            EXTERNAL_STORAGE_AUTHORITY,
            DownloadCopy.TREE_ROOT_DOC_ID,
        )

    fun isTargetTree(uri: Uri): Boolean {
        if (uri.authority != EXTERNAL_STORAGE_AUTHORITY) return false
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return false
        val volume = docId.substringBefore(':', "")
        val path = docId.substringAfter(':', "").trimStart('/')
        return volume == "primary" && path == "Download/大肥鱼"
    }

    fun takeTree(uri: Uri): Boolean {
        if (!isTargetTree(uri)) return false
        return runCatching {
            resolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            hasAccess()
        }.getOrDefault(false)
    }

    data class ScanResult(
        val files: List<DownloadFileItem>,
        val warnings: List<String>,
        val error: String? = null,
    )

    fun scan(): ScanResult {
        val tree = persistedTree()
        if (tree != null) {
            val result = runCatching { scanTree(tree) }.getOrNull()
            if (result != null) return result
            return if (hasLegacyRead()) scanLegacy()
            else ScanResult(emptyList(), emptyList(), DownloadCopy.TREE_QUERY_UNAVAILABLE)
        }
        return if (hasLegacyRead()) scanLegacy() else ScanResult(emptyList(), emptyList())
    }

    private fun scanTree(tree: Uri): ScanResult {
        val files = ArrayList<DownloadFileItem>()
        val warnings = LinkedHashSet<String>()
        var seq = 0L
        var dirCount = 0
        var cappedFiles = false
        var cappedDirs = false
        var partial = false

        val pending = ArrayDeque<String>()
        pending += DocumentsContract.getTreeDocumentId(tree)
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )

        loop@ while (pending.isNotEmpty()) {
            if (dirCount >= DownloadCopy.SCAN_DIR_CAP) {
                cappedDirs = true
                break
            }
            val docId = pending.removeFirst()
            dirCount++
            val childUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            val cursor = runCatching { resolver.query(childUri, columns, null, null, null) }.getOrNull()
            if (cursor == null) {
                partial = true
                continue
            }
            cursor.use { c ->
                while (c.moveToNext()) {
                    val rowId = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    val size = if (c.isNull(2)) 0L else c.getLong(2)
                    val modified = if (c.isNull(3)) 0L else c.getLong(3)
                    val mime = c.getString(4)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        pending += rowId
                        continue
                    }
                    if (files.size >= DownloadCopy.SCAN_FILE_CAP) {
                        cappedFiles = true
                        break@loop
                    }
                    val uri = DocumentsContract.buildDocumentUriUsingTree(tree, rowId).toString()
                    files += DownloadFileItem(
                        id = seq++,
                        name = name,
                        size = size,
                        lastModified = modified,
                        mimeType = mime,
                        uri = uri,
                        path = null,
                        available = true,
                    )
                }
            }
        }

        if (partial) warnings += DownloadCopy.WARN_PARTIAL_DIRS
        if (cappedFiles) warnings += DownloadCopy.WARN_FILE_CAP
        if (cappedDirs) warnings += DownloadCopy.WARN_DIR_CAP
        if (cappedFiles || cappedDirs) warnings += DownloadCopy.WARN_SEARCH_SCOPE
        return ScanResult(files, warnings.toList())
    }

    private fun scanLegacy(): ScanResult {
        val files = ArrayList<DownloadFileItem>()
        val warnings = LinkedHashSet<String>()
        var seq = 0L
        var dirCount = 0
        var cappedFiles = false
        var cappedDirs = false
        var partial = false

        val root = File(Environment.getExternalStorageDirectory(), "Download/大肥鱼")
        if (!root.isDirectory) return ScanResult(emptyList(), emptyList())

        val pending = ArrayDeque<File>()
        pending += root
        loop@ while (pending.isNotEmpty()) {
            if (dirCount >= DownloadCopy.SCAN_DIR_CAP) {
                cappedDirs = true
                break
            }
            val dir = pending.removeFirst()
            dirCount++
            val children = dir.listFiles()
            if (children == null) {
                partial = true
                continue
            }
            for (child in children) {
                if (child.isDirectory) {
                    pending += child
                    continue
                }
                if (!child.isFile) continue
                if (files.size >= DownloadCopy.SCAN_FILE_CAP) {
                    cappedFiles = true
                    break@loop
                }
                val name = child.name
                files += DownloadFileItem(
                    id = seq++,
                    name = name,
                    size = child.length(),
                    lastModified = child.lastModified(),
                    mimeType = URLConnection.guessContentTypeFromName(name),
                    uri = null,
                    path = child.absolutePath,
                    available = child.exists() && child.canRead(),
                    actualLocation = child.absolutePath,
                )
            }
        }

        if (partial) warnings += DownloadCopy.WARN_PARTIAL_DIRS
        if (cappedFiles) warnings += DownloadCopy.WARN_FILE_CAP
        if (cappedDirs) warnings += DownloadCopy.WARN_DIR_CAP
        if (cappedFiles || cappedDirs) warnings += DownloadCopy.WARN_SEARCH_SCOPE
        return ScanResult(files, warnings.toList())
    }

    /** item 的 content/file Uri；不可用时为 null（对应 `owc.Z` 的 available 检查）。 */
    fun itemUri(item: DownloadFileItem): Uri? {
        if (!item.available) return null
        item.uri?.let { return runCatching { Uri.parse(it) }.getOrNull() }
        val path = item.path ?: return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    /** `y6.t`：先 SAF delete，再 resolver.delete，最后绝对路径 File.delete。 */
    fun delete(item: DownloadFileItem): Boolean {
        val uri = item.uri?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (uri != null) {
            val byDocuments = runCatching { DocumentsContract.deleteDocument(resolver, uri) }
                .getOrDefault(false)
            if (byDocuments) return true
            val rows = runCatching { resolver.delete(uri, null, null) }.getOrDefault(0)
            if (rows > 0) return true
        }
        val path = item.path ?: uri?.let { documentUriToPath(it) }
        if (path != null) {
            val file = File(path)
            if (file.exists()) return file.delete()
        }
        return false
    }

    fun documentUriToPath(uri: Uri): String? {
        if (uri.authority != EXTERNAL_STORAGE_AUTHORITY) return null
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
        val path = docId.substringAfter(':', "").trimStart('/')
        if (path.isEmpty()) return null
        return File(Environment.getExternalStorageDirectory(), path).absolutePath
    }

    private companion object {
        const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    }
}
