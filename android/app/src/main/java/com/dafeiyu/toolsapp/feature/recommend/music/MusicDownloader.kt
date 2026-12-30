package com.dafeiyu.toolsapp.feature.recommend.music

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileInputStream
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

    /** 写进音频文件的标签信息：歌名、歌手、专辑、LRC 歌词、封面地址（下载后抓取字节）。 */
    data class Tags(
        val title: String,
        val artist: String,
        val album: String = "",
        val lyrics: String = "",
        val coverUrl: String = "",
    )

    /**
     * 下载 [url] 到 Music/大肥鱼工具箱/[displayName]，返回相对路径。
     * 先落到应用缓存，写入封面/歌手/歌词标签后再转存到公共目录；失败时抛出异常，由调用方提示用户。
     */
    fun download(
        context: Context,
        url: String,
        displayName: String,
        mime: String,
        title: String,
        artist: String,
        tags: Tags? = null,
        onProgress: (done: Long, total: Long) -> Unit,
    ): String {
        val stamp = System.currentTimeMillis()
        val cacheDir = context.cacheDir
        val tmp = File(cacheDir, "mus_dl_$stamp.part")
        val tagged = File(cacheDir, "mus_dl_${stamp}_tagged.part")
        try {
            val conn = openFollowing(url)
            var total = 0L
            try {
                val code = conn.responseCode
                if (code !in 200..299) throw IOException("HTTP $code")
                total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { out -> copyStream(input, out, total, onProgress) }
                }
            } finally {
                conn.disconnect()
            }
            val ext = extFor(url)
            val useTags = tags ?: Tags(title, artist)
            // 抓取封面字节并写入标签；标签写入失败不影响下载本身
            val finalFile = if (runCatching { writeTags(tmp, tagged, ext, useTags) }.getOrDefault(false)) tagged else tmp
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // 本地转存很快，不再回调进度，避免百分比回跳
                saveToMediaStore(context, finalFile, displayName, mime, title, artist, useTags.album, total) { _, _ -> }
            } else {
                saveToPublicDir(context, finalFile, displayName, total) { _, _ -> }
            }
            // 同目录写一份同名 .lrc 歌词文件：系统音乐/第三方播放器普遍能识别同名歌词
            runCatching { saveLrcSidecar(context, displayName, useTags.lyrics) }
            return "${Environment.DIRECTORY_MUSIC}/$DIR_NAME/$displayName"
        } finally {
            runCatching { tmp.delete() }
            runCatching { tagged.delete() }
        }
    }

    private fun writeTags(src: File, dst: File, ext: String, tags: Tags): Boolean {
        val cover: ByteArray? = tags.coverUrl.takeIf { it.startsWith("http") }?.let { u ->
            runCatching { fetchBytes(u, 4 * 1024 * 1024) }.getOrNull()
        }
        return MusicTagWriter.write(
            src = src, dst = dst, ext = ext,
            title = tags.title, artist = tags.artist, album = tags.album, lyrics = tags.lyrics,
            cover = cover, coverMime = "",
        )
    }

    private fun fetchBytes(url: String, maxBytes: Int): ByteArray? {
        val conn = openFollowing(url)
        try {
            val code = conn.responseCode
            if (code !in 200..299) return null
            return conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var sum = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    sum += n
                    if (sum > maxBytes) return null
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
    }

    /** 在音频同目录写入同名 .lrc 歌词（UTF-8），覆盖旧文件；部分机型拒绝 Music 目录写非媒体文件时退回直接写盘。 */
    private fun saveLrcSidecar(context: Context, displayName: String, lyrics: String) {
        if (lyrics.isBlank()) return
        val base = displayName.substringBeforeLast('.')
        if (base.isBlank()) return
        val lrcName = "$base.lrc"
        val rel = Environment.DIRECTORY_MUSIC + "/" + DIR_NAME
        val bytes = lyrics.toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val saved = runCatching {
                val resolver = context.contentResolver
                val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
                resolver.delete(
                    collection,
                    "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
                    arrayOf(lrcName, "$rel/"),
                )
                resolver.delete(
                    collection,
                    "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
                    arrayOf(lrcName, rel),
                )
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, lrcName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, rel)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values) ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IOException("无法写入歌词")
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                true
            }.getOrDefault(false)
            if (saved) return
        }
        runCatching {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), DIR_NAME)
            if (!dir.exists() && !dir.mkdirs()) return@runCatching
            File(dir, lrcName).writeBytes(bytes)
        }
    }

    private fun saveToMediaStore(
        context: Context,
        src: File,
        displayName: String,
        mime: String,
        title: String,
        artist: String,
        album: String,
        total: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val resolver = context.contentResolver
        val relPath = Environment.DIRECTORY_MUSIC + "/" + DIR_NAME
        // 重复下载同名歌曲时覆盖旧文件，而不是生成「xxx (1).mp3」
        runCatching {
            resolver.delete(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
                arrayOf(displayName, relPath + "/"),
            )
            resolver.delete(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
                arrayOf(displayName, relPath),
            )
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/" + DIR_NAME)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
            put(MediaStore.Audio.Media.TITLE, title)
            put(MediaStore.Audio.Media.ARTIST, artist)
            if (album.isNotBlank()) put(MediaStore.Audio.Media.ALBUM, album)
        }
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("无法创建文件")
        try {
            FileInputStream(src).use { input ->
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
        context: Context,
        src: File,
        displayName: String,
        total: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), DIR_NAME)
        if (!dir.exists() && !dir.mkdirs()) throw IOException("无法创建目录")
        val target = File(dir, displayName)
        val tmp = File(dir, "$displayName.part")
        try {
            FileInputStream(src).use { input ->
                FileOutputStream(tmp).use { out -> copyStream(input, out, total, onProgress) }
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) throw IOException("保存失败")
            runCatching {
                android.media.MediaScannerConnection.scanFile(
                    context, arrayOf(target.absolutePath), arrayOf(mimeFor(if (displayName.endsWith(".flac", true)) "flac" else "mp3")), null,
                )
            }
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
