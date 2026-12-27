package com.dafeiyu.toolsapp.feature.system.download

import java.util.Locale

/**
 * 下载管理 —— `ae3`(DownloadFileItem) / `w90.m`(文件类型判定) / `we3`(列表状态)
 * / `gf3`(扫描) / `owc`(权限弹窗与打开分享) 的还原。
 *
 * 扫描目录固定为公共 `Download/大肥鱼`；Android 9 及以下走 READ_EXTERNAL_STORAGE +
 * 绝对路径，Android 10 起走 SAF 目录授权。树授权不落 SharedPreferences，
 * 而是从 `ContentResolver.getPersistedUriPermissions()` 中筛选
 * authority=`com.android.externalstorage.documents` 且 documentId=`primary:Download/大肥鱼`。
 */
/** 下载管理收录的目录：各工具把文件分别保存在这几个「大肥鱼」专属文件夹里。 */
enum class DownloadSource(val key: String, val label: String, val location: String) {
    DOWNLOAD("download", "下载", "Download/大肥鱼"),
    MUSIC("music", "音乐", "Music/大肥鱼工具箱"),
    PICTURES("pictures", "图片", "Pictures/大肥鱼"),
    CABIN("cabin", "截图", "Pictures/大肥鱼工具箱"),
    ;

    companion object {
        fun of(key: String?): DownloadSource = entries.firstOrNull { it.key == key } ?: DOWNLOAD
    }
}

data class DownloadFileItem(
    val id: Long,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val mimeType: String?,
    val uri: String?,
    val path: String?,
    val sourceTaskId: String? = null,
    val available: Boolean = true,
    val actualLocation: String? = null,
    val source: DownloadSource = DownloadSource.DOWNLOAD,
    /** 保存该文件的工具名（DownloadCenter 记录），历史旧文件为 null。 */
    val toolLabel: String? = null,
) {
    /** `ae3.a()`：列表选中与删除都以此键识别。 */
    fun key(): String = uri ?: path ?: "id_$id"
}

enum class DownloadType(val label: String) {
    ALL("全部"),
    IMAGE("图片"),
    VIDEO("视频"),
    DOCUMENT("文档"),
    AUDIO("音频"),
    ARCHIVE("压缩包"),
    APK("安装包"),
    OTHER("其他"),
}

/** `w90.m`：先看 MIME 前缀，再看扩展名集合（`ce3`）。 */
object DownloadFileTypes {
    private val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "svg")
    private val videoExt = setOf("mp4", "mkv", "webm", "3gp", "avi", "mov", "flv", "m4v", "ts")
    private val audioExt = setOf("mp3", "wav", "ogg", "flac", "aac", "m4a", "wma", "opus")
    private val archiveExt = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "tgz")
    private val documentExt = setOf(
        "pdf", "txt", "md", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "csv", "json", "xml", "rtf", "epub", "mobi",
    )

    fun classify(mimeType: String?, fileName: String): DownloadType {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = (mimeType ?: "").lowercase(Locale.ROOT)
        return when {
            mime.startsWith("image/") || ext in imageExt -> DownloadType.IMAGE
            mime.startsWith("video/") || ext in videoExt -> DownloadType.VIDEO
            mime.startsWith("audio/") || ext in audioExt -> DownloadType.AUDIO
            ext == "apk" || mime == "application/vnd.android.package-archive" -> DownloadType.APK
            ext in archiveExt || mime.contains("zip") || mime.contains("rar") ||
                mime.contains("7z") || mime.contains("compressed") -> DownloadType.ARCHIVE
            ext in documentExt || mime == "application/pdf" || mime.startsWith("text/") ||
                mime.contains("document") || mime.contains("msword") ||
                mime.contains("sheet") || mime.contains("presentation") -> DownloadType.DOCUMENT
            else -> DownloadType.OTHER
        }
    }
}

object DownloadList {
    /** 搜索匹配文件名（忽略大小写），类型过滤走 `DownloadFileTypes`。 */
    fun visible(
        files: List<DownloadFileItem>,
        query: String,
        type: DownloadType,
    ): List<DownloadFileItem> {
        val q = query.trim()
        return files
            .filter { type == DownloadType.ALL || DownloadFileTypes.classify(it.mimeType, it.name) == type }
            .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
            .sortedWith(compareBy({ it.name.lowercase(Locale.ROOT) }, { it.lastModified }))
    }

    fun selected(files: List<DownloadFileItem>, keys: Set<String>): List<DownloadFileItem> =
        files.filter { it.key() in keys }

    fun toggleSelection(keys: Set<String>, key: String): Set<String> =
        if (key in keys) keys - key else keys + key

    fun humanSize(bytes: Long): String {
        if (bytes < 0) return "0 B"
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble() / 1024
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        val text = if (value >= 100 || value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
        return "$text ${units[unit]}"
    }
}

object DownloadAccess {
    const val LEGACY_MAX_SDK = 28

    fun usesLegacyStorage(sdkInt: Int): Boolean = sdkInt <= LEGACY_MAX_SDK

    fun canRead(sdkInt: Int, legacyRead: Boolean, treeRead: Boolean): Boolean =
        if (usesLegacyStorage(sdkInt)) legacyRead else treeRead

    fun canDelete(sdkInt: Int, legacyWrite: Boolean, treeWrite: Boolean): Boolean =
        if (usesLegacyStorage(sdkInt)) legacyWrite else treeWrite
}

object DownloadCopy {
    const val REQUEST_TITLE_LEGACY = "需要读取存储权限"
    const val REQUEST_TITLE_MODERN = "需要访问下载文件夹"
    const val REQUEST_BODY_LEGACY =
        "下载管理需要读取公共 Download/大肥鱼/ 文件夹内的全部文件，用于展示、搜索和打开下载记录。" +
            "Android 9 及以下由系统提供“读取存储”权限；应用只在您进入下载管理时请求，不会在启动时请求。"
    const val REQUEST_BODY_MODERN_PREFIX =
        "下载管理需要访问公共 Download/大肥鱼/ 文件夹，用于展示、搜索、打开、重命名和删除下载文件。Android "
    const val REQUEST_BODY_MODERN_SUFFIX =
        " 使用系统文件夹授权，请在下一步选择 Download/大肥鱼 文件夹；应用只保存该文件夹的读写授权，" +
            "不申请无关的照片、视频或“所有文件”权限。"
    const val REQUEST_CONFIRM = "继续授权"
    const val REQUEST_LATER = "暂不处理"

    const val DENIED_TITLE = "无法读取下载文件"
    const val DENIED_BODY_LEGACY =
        "未授予读取存储权限，无法读取 Download/大肥鱼/ 文件夹内的下载记录。您可以前往系统设置开启“读取存储”。"
    const val DENIED_BODY_MODERN =
        "未选择 Download/大肥鱼/ 文件夹，或缺少该文件夹的删除权限。请重新选择该文件夹；不会要求访问其他目录。"
    const val DENIED_ACTION_LEGACY = "前往设置"
    const val DENIED_ACTION_MODERN = "重新选择"

    const val EMPTY_TITLE = "暂无下载文件"
    const val EMPTY_FILTERED_TITLE = "未找到匹配的文件"
    const val EMPTY_SUBTITLE = "文件保存在 Download/大肥鱼/"
    const val EMPTY_FILTERED_SUBTITLE = "试试其它筛选或搜索词"

    const val SEARCH_PLACEHOLDER = "搜索文件名"
    const val SELECT_ALL = "全选"
    const val CLEAR_SELECTION = "取消多选"
    const val BATCH_SHARE = "批量分享"
    const val BATCH_DELETE = "批量删除"
    const val SHARE = "分享"
    const val DELETE = "删除"
    const val CANCEL = "取消"
    const val SINGLE_DELETE_TITLE = "删除文件"
    const val BATCH_DELETE_TITLE = "批量删除"

    const val OPEN_MISSING = "文件已删除或暂不可访问，请检查实际保存位置"
    const val NO_APP = "未找到可打开此文件的应用"
    const val SHARE_FAILED = "分享失败"
    const val LOAD_FAILED = "无法读取下载文件"

    const val SINGLE_DELETED = "已删除"
    const val SINGLE_DELETE_FAILED = "删除失败"
    const val NO_DELETE_PERMISSION = "没有删除权限，请重新授权 Download/大肥鱼"
    const val PARTIAL_DELETE_FAILED = "部分删除失败"

    const val WARN_PARTIAL_DIRS = "部分目录暂不可读取，请检查目录访问权限。"
    const val WARN_FILE_CAP = "目录文件较多，仅列出扫描到的前 2000 个额外文件。"
    const val WARN_DIR_CAP = "子目录较多，本次仅扫描前 4096 个目录。"
    const val WARN_SEARCH_SCOPE = "搜索和排序仅作用于已列出的文件；其余文件可在系统文件管理器中查看。"
    const val TREE_QUERY_UNAVAILABLE = "目录查询不可用"

    const val SCAN_FILE_CAP = 2000
    const val SCAN_DIR_CAP = 4096
    const val TREE_ROOT_DOC_ID = "primary:Download/大肥鱼"

    fun requestBody(sdkInt: Int, release: String): String =
        if (DownloadAccess.usesLegacyStorage(sdkInt)) REQUEST_BODY_LEGACY
        else REQUEST_BODY_MODERN_PREFIX + release + REQUEST_BODY_MODERN_SUFFIX

    fun deniedBody(sdkInt: Int): String =
        if (DownloadAccess.usesLegacyStorage(sdkInt)) DENIED_BODY_LEGACY else DENIED_BODY_MODERN

    fun deniedAction(sdkInt: Int): String =
        if (DownloadAccess.usesLegacyStorage(sdkInt)) DENIED_ACTION_LEGACY else DENIED_ACTION_MODERN

    fun emptyTitle(hasAnyFile: Boolean): String =
        if (hasAnyFile) EMPTY_FILTERED_TITLE else EMPTY_TITLE

    fun emptySubtitle(hasAnyFile: Boolean): String =
        if (hasAnyFile) EMPTY_FILTERED_SUBTITLE else EMPTY_SUBTITLE

    fun singleDeleteBody(name: String) = "确定删除「$name」？此操作不可恢复。"

    fun batchDeleteBody(count: Int) = "确定删除已选的 $count 个文件？"

    fun openChooserTitle(name: String) = "打开: $name"

    fun shareChooserTitle(count: Int) = if (count <= 1) SHARE else "分享 $count 个文件"

    fun batchDeleted(count: Int) = "已删除 $count 项"

    fun batchShareLabel(count: Int) = if (count == 1) BATCH_SHARE else "$BATCH_SHARE ($count)"

    fun selectionTitle(count: Int) = "已选择 $count 项"
}

data class DeleteOutcome(val message: String, val needsReauth: Boolean)

object DownloadDeleteRules {
    fun single(success: Boolean, sdkInt: Int, hasWrite: Boolean): DeleteOutcome = when {
        success -> DeleteOutcome(DownloadCopy.SINGLE_DELETED, false)
        sdkInt > DownloadAccess.LEGACY_MAX_SDK && !hasWrite ->
            DeleteOutcome(DownloadCopy.NO_DELETE_PERMISSION, true)
        else -> DeleteOutcome(DownloadCopy.SINGLE_DELETE_FAILED, false)
    }

    fun batch(success: Boolean, count: Int, sdkInt: Int, hasWrite: Boolean): DeleteOutcome = when {
        success -> DeleteOutcome(DownloadCopy.batchDeleted(count), false)
        sdkInt > DownloadAccess.LEGACY_MAX_SDK && !hasWrite ->
            DeleteOutcome(DownloadCopy.NO_DELETE_PERMISSION, true)
        else -> DeleteOutcome(DownloadCopy.PARTIAL_DELETE_FAILED, false)
    }
}

class DeleteOutcomeTracker {
    var last: DeleteOutcome? = null
        private set

    fun onSingle(success: Boolean, sdkInt: Int, hasWrite: Boolean) {
        last = DownloadDeleteRules.single(success, sdkInt, hasWrite)
    }

    fun onBatch(success: Boolean, count: Int, sdkInt: Int, hasWrite: Boolean) {
        last = DownloadDeleteRules.batch(success, count, sdkInt, hasWrite)
    }
}
