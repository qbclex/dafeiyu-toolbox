package com.dafeiyu.toolsapp.feature.system.download

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import java.io.File
import java.net.URLConnection

/**
 * 下载管理（方案 B）的媒体库扫描：
 *  - Music/大肥鱼工具箱（音乐下载，MusicDownloader 写入）
 *  - Pictures/大肥鱼（拼图 / 画板等导出的图片）
 *  - Pictures/大肥鱼工具箱（鲸鱼小屋截图）
 * Android 10+ 通过 MediaStore + 媒体读取权限扫描；Android 9 及以下直接扫描公共目录文件。
 * Download/大肥鱼 仍由 [DownloadRepository] 通过 SAF 树授权扫描。
 */
class DownloadMediaRepository(private val context: Context) {

    private val resolver get() = context.contentResolver

    /** Android 13+ 细分媒体权限；10~12 用 READ_EXTERNAL_STORAGE；9 及以下扫描文件无需权限。 */
    fun permissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= 33 -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_AUDIO,
        )
        Build.VERSION.SDK_INT >= 23 -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        else -> emptyArray()
    }

    fun hasAccess(): Boolean {
        if (Build.VERSION.SDK_INT <= 28) return true
        return permissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun scan(): List<DownloadFileItem> {
        val out = ArrayList<DownloadFileItem>()
        if (Build.VERSION.SDK_INT <= 28) {
            out += scanLegacy("Music/大肥鱼工具箱", DownloadSource.MUSIC, 20_000L)
            out += scanLegacy("Pictures/大肥鱼", DownloadSource.PICTURES, 30_000L)
            out += scanLegacy("Pictures/大肥鱼工具箱", DownloadSource.CABIN, 40_000L)
            return out
        }
        if (!hasAccess()) return out
        out += scanMedia(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "Music/大肥鱼工具箱/", DownloadSource.MUSIC, 20_000L)
        out += scanMedia(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "Pictures/大肥鱼/", DownloadSource.PICTURES, 30_000L)
        out += scanMedia(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "Pictures/大肥鱼工具箱/", DownloadSource.CABIN, 40_000L)
        return out
    }

    private fun scanMedia(collection: Uri, relativePath: String, source: DownloadSource, seqBase: Long): List<DownloadFileItem> {
        val out = ArrayList<DownloadFileItem>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE,
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("$relativePath%")
        val cursor = runCatching {
            resolver.query(collection, projection, selection, args, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")
        }.getOrNull() ?: return out
        cursor.use { c ->
            var seq = 0L
            while (c.moveToNext() && seq < SCAN_CAP) {
                val id = c.getLong(0)
                val name = c.getString(1) ?: continue
                val size = if (c.isNull(2)) 0L else c.getLong(2)
                val modified = (if (c.isNull(3)) 0L else c.getLong(3)) * 1000L
                val mime = c.getString(4)
                val uri = ContentUris.withAppendedId(collection, id).toString()
                out += DownloadFileItem(
                    id = seqBase + seq,
                    name = name,
                    size = size,
                    lastModified = modified,
                    mimeType = mime,
                    uri = uri,
                    path = null,
                    available = true,
                    source = source,
                )
                seq++
            }
        }
        return out
    }

    private fun scanLegacy(relativePath: String, source: DownloadSource, seqBase: Long): List<DownloadFileItem> {
        val out = ArrayList<DownloadFileItem>()
        val root = File(Environment.getExternalStorageDirectory(), relativePath)
        if (!root.isDirectory) return out
        val files = root.listFiles() ?: return out
        var seq = 0L
        for (child in files) {
            if (!child.isFile) continue
            if (seq >= SCAN_CAP) break
            val name = child.name
            out += DownloadFileItem(
                id = seqBase + seq,
                name = name,
                size = child.length(),
                lastModified = child.lastModified(),
                mimeType = URLConnection.guessContentTypeFromName(name),
                uri = null,
                path = child.absolutePath,
                available = child.exists() && child.canRead(),
                actualLocation = child.absolutePath,
                source = source,
            )
            seq++
        }
        return out
    }

    private companion object {
        const val SCAN_CAP = 1000L
    }
}