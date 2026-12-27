package com.dafeiyu.toolsapp.feature.recommend.music

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * 音乐下载：应用内直接流式下载并写入公共音乐目录 Music/大肥鱼工具箱。
 * 不使用系统 DownloadManager —— 系统下载任务要求网络处于 VALIDATED 状态，
 * 国内网络或模拟器下常被判定为 partial connectivity，导致任务一直排队不落盘。
 */
internal object MusicDownloader {
    const val DIR_NAME = "大肥鱼工具箱"
    private const val MAX_REDIRECTS = 6
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    fun sanitizeName(raw: String, fallback: String): String =
        raw.replace(Regex("""[\\/:*?"<>|\r\n]"""), "_").trim().take(80).ifBlank { fallback }

    fun extFor(url: String): String = if (url.contains(".flac", true)) "flac" else "mp3"

    fun mimeFor(ext: String): String = if (ext == "flac") "audio/flac" else "audio/mpeg"

    /**
     * 下载 [url] 到 Music/大肥鱼工具箱/[displayName]，返回相对路径。
     * 失败时抛出异常，由调用方提示用户。
     */
    fun download(
        context: Context,
        url: String,
        displayName: String,
        mime: String,
        title: String,
        artist: String,
        onProgress: (done: Long, total: Long) -> Unit,
    ): String {
        val conn = openFollowing(url)
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            val total = conn.contentLengthLong
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, conn, displayName, mime, title, artist, total, onProgress)
            } else {
                saveToPublicDir(conn, displayName, total, onProgress)
            }
            return "${Environment.DIRECTORY_MUSIC}/$DIR_NAME/$displayName"
        } finally {
            conn.disconnect()
        }
    }

    private fun saveToMediaStore(
        context: Context,
        conn: HttpURLConnection,
        displayName: String,
        mime: String,
        title: String,
        artist: String,
        total: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/" + DIR_NAME)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
            put(MediaStore.Audio.Media.TITLE, title)
            put(MediaStore.Audio.Media.ARTIST, artist)
        }
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("无法创建文件")
        try {
            conn.inputStream.use { input ->
                val out = resolver.openOutputStream(uri) ?: throw IOException("无法写入文件")
                out.use { copyStream(input, it, total, onProgress) }
            }
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(context, uri, displayName, "音乐下载")
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
    }

    @Suppress("DEPRECATION")
    private fun saveToPublicDir(
        conn: HttpURLConnection,
        displayName: String,
        total: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), DIR_NAME)
        if (!dir.exists() && !dir.mkdirs()) throw IOException("无法创建目录")
        val tmp = File(dir, "$displayName.part")
        try {
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { out -> copyStream(input, out, total, onProgress) }
            }
            val target = File(dir, displayName)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) throw IOException("保存失败")
        } catch (t: Throwable) {
            runCatching { tmp.delete() }
            throw t
        }
    }

    private fun copyStream(
        input: InputStream,
        out: OutputStream,
        total: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val buf = ByteArray(64 * 1024)
        var done = 0L
        var lastTick = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            done += n
            val now = System.currentTimeMillis()
            if (now - lastTick >= 200) {
                lastTick = now
                onProgress(done, total)
            }
        }
        out.flush()
        onProgress(done, if (total > 0) total else done)
    }

    private fun openFollowing(raw: String): HttpURLConnection {
        var current = raw
        repeat(MAX_REDIRECTS) {
            val conn = (URL(current).openConnection() as? HttpURLConnection)
                ?: throw IOException("地址无效")
            conn.instanceFollowRedirects = false
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            conn.setRequestProperty("Accept", "*/*")
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IOException("HTTP $code")
                current = URL(URL(current), loc).toString()
                return@repeat
            }
            return conn
        }
        throw IOException("重定向次数过多")
    }
}
