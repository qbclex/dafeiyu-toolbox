package com.dafeiyu.toolsapp.feature.system.cache

import java.io.File

/**
 * 缓存目录集合。平台侧把 Context 的目录映射进来，逻辑层不依赖 Android。
 * webview 指向 dataDir/app_webview，coilDisk 指向 cacheDir/image_cache（Coil 默认磁盘缓存）。
 */
data class CacheDirs(
    val appCache: File?,
    val externalCache: File?,
    val codeCache: File?,
    val noBackup: File?,
    val webview: File?,
    val coilDisk: File?,
)

/**
 * 缓存统计与清理 —— 对应 `m5d.b` 的七类缓存。
 * 文件级语义可测；WebView/Coil/广播目录的平台副作用通过 clearHook 注入
 * （WebView.clearCache + WebStorage、Coil 内存缓存、prefs 电台列表）。
 */
class CacheController(
    private val dirs: CacheDirs,
    private val clearHook: (CacheKind) -> Unit = {},
) {

    fun size(kind: CacheKind): Long = when (kind) {
        CacheKind.APP -> sizeOf(dirs.appCache)
        CacheKind.EXTERNAL -> sizeOf(dirs.externalCache)
        CacheKind.CODE -> sizeOf(dirs.codeCache)
        CacheKind.NO_BACKUP_TEMP -> tempDirs().sumOf { sizeOf(it) }
        CacheKind.WEBVIEW -> sizeOf(dirs.webview)
        CacheKind.COIL -> sizeOf(dirs.coilDisk)
        CacheKind.RADIO -> 0L
    }

    fun sizes(): Map<CacheKind, Long> = CacheKind.entries.associateWith { size(it) }

    fun clear(kind: CacheKind) {
        when (kind) {
            CacheKind.APP -> clearContents(dirs.appCache)
            CacheKind.EXTERNAL -> clearContents(dirs.externalCache)
            CacheKind.CODE -> clearContents(dirs.codeCache)
            CacheKind.NO_BACKUP_TEMP -> tempDirs().forEach { clearContents(it) }
            CacheKind.WEBVIEW -> {
                clearContents(dirs.webview)
                clearHook(kind)
            }
            CacheKind.COIL -> {
                clearContents(dirs.coilDisk)
                clearHook(kind)
            }
            CacheKind.RADIO -> clearHook(kind)
        }
    }

    fun clearAll() {
        CacheKind.entries.forEach { clear(it) }
    }

    fun tempDirs(): List<File> {
        val root = dirs.noBackup ?: return emptyList()
        return root.listFiles()
            ?.filter { it.isDirectory }
            ?.filter {
                val n = it.name.lowercase()
                "cache" in n || "tmp" in n
            }
            ?: emptyList()
    }

    companion object {
        fun sizeOf(file: File?): Long {
            if (file == null || !file.exists()) return 0L
            if (file.isFile) return file.length()
            var total = 0L
            file.listFiles()?.forEach { total += sizeOf(it) }
            return total
        }

        fun clearContents(dir: File?) {
            if (dir == null || !dir.isDirectory) return
            dir.listFiles()?.forEach { deleteTree(it) }
        }

        private fun deleteTree(f: File) {
            if (f.isDirectory) {
                f.listFiles()?.forEach { deleteTree(it) }
            }
            f.delete()
        }

        fun formatSize(bytes: Long): String = when {
            bytes <= 0L -> "0 B"
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
            bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
            else -> "%.2f GB".format(bytes / 1024.0 / 1024.0 / 1024.0)
        }
    }
}
