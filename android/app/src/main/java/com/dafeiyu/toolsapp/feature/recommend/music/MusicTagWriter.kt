package com.dafeiyu.toolsapp.feature.recommend.music

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * 纯 Kotlin 的音频标签写入：
 * - MP3：写入 ID3v2.3（TIT2 歌名 / TPE1 歌手 / TALB 专辑 / APIC 封面 / USLT 歌词），已有 ID3v2 头会被替换；
 * - FLAC：重建 VORBIS_COMMENT（TITLE / ARTIST / ALBUM / LYRICS）与 PICTURE 元数据块。
 * 让下载到本地的歌曲在系统音乐、其他第三方播放器里也能看到封面、歌手与歌词。
 */
internal object MusicTagWriter {

    /** 写入标签到 [dst]；[ext] 为 mp3 / flac。返回 false 表示文件格式无法识别，调用方应回退用原文件。 */
    fun write(
        src: File,
        dst: File,
        ext: String,
        title: String,
        artist: String,
        album: String,
        lyrics: String,
        cover: ByteArray?,
        coverMime: String,
    ): Boolean {
        return try {
            when (ext.lowercase()) {
                "flac" -> writeFlac(src, dst, title, artist, album, lyrics, cover, coverMime)
                else -> writeMp3(src, dst, title, artist, album, lyrics, cover, coverMime)
            }
        } catch (_: Throwable) {
            runCatching { if (dst.exists()) dst.delete() }
            false
        }
    }

    // ------------------------------------------------------------ MP3 / ID3v2.3

    private fun writeMp3(
        src: File,
        dst: File,
        title: String,
        artist: String,
        album: String,
        lyrics: String,
        cover: ByteArray?,
        coverMime: String,
    ): Boolean {
        if (!src.isFile || src.length() < 4) return false
        val skip = existingId3v2Size(src)
        val tag = buildId3v23(title, artist, album, lyrics, cover, coverMime)
        if (tag.isEmpty()) {
            // 没有任何可写字段，直接原样复制
            src.copyTo(dst, overwrite = true)
            return true
        }
        FileInputStream(src).use { input ->
            var remaining = skip
            while (remaining > 0) {
                val skipped = input.skip(remaining)
                if (skipped <= 0) break
                remaining -= skipped
            }
            FileOutputStream(dst).use { out ->
                out.write(tag)
                input.copyTo(out, 64 * 1024)
            }
        }
        return true
    }

    private fun existingId3v2Size(file: File): Long {
        val head = ByteArray(10)
        val n = FileInputStream(file).use { it.read(head) }
        if (n < 10) return 0L
        if (head[0] != 'I'.code.toByte() || head[1] != 'D'.code.toByte() || head[2] != '3'.code.toByte()) return 0L
        if (head[3] !in 2..4) return 0L
        val size = ((head[6].toInt() and 0x7F) shl 21) or
            ((head[7].toInt() and 0x7F) shl 14) or
            ((head[8].toInt() and 0x7F) shl 7) or
            (head[9].toInt() and 0x7F)
        val hasFooter = head[3].toInt() == 4 && (head[5].toInt() and 0x10) != 0
        return 10L + size + if (hasFooter) 10L else 0L
    }

    private fun buildId3v23(
        title: String,
        artist: String,
        album: String,
        lyrics: String,
        cover: ByteArray?,
        coverMime: String,
    ): ByteArray {
        val frames = ByteArrayOutputStream()
        addTextFrame(frames, "TIT2", title)
        addTextFrame(frames, "TPE1", artist)
        addTextFrame(frames, "TALB", album)
        if (lyrics.isNotBlank()) addUsltFrame(frames, lyrics)
        if (cover != null && cover.isNotEmpty()) addApicFrame(frames, cover, mimeOf(cover, coverMime))
        val body = frames.toByteArray()
        if (body.isEmpty()) return ByteArray(0)
        val out = ByteArrayOutputStream(body.size + 10)
        out.write("ID3".toByteArray(Charsets.ISO_8859_1))
        out.write(3) // ID3v2.3
        out.write(0)
        out.write(0) // flags
        val size = body.size
        out.write((size ushr 21) and 0x7F)
        out.write((size ushr 14) and 0x7F)
        out.write((size ushr 7) and 0x7F)
        out.write(size and 0x7F)
        out.write(body)
        return out.toByteArray()
    }

    private fun addFrame(out: ByteArrayOutputStream, id: String, body: ByteArray) {
        out.write(id.toByteArray(Charsets.ISO_8859_1))
        out.write((body.size ushr 24) and 0xFF)
        out.write((body.size ushr 16) and 0xFF)
        out.write((body.size ushr 8) and 0xFF)
        out.write(body.size and 0xFF)
        out.write(0) // flags hi
        out.write(0) // flags lo
        out.write(body)
    }

    private fun addTextFrame(out: ByteArrayOutputStream, id: String, value: String) {
        val text = value.trim()
        if (text.isEmpty()) return
        val body = ByteArrayOutputStream()
        body.write(0x01) // UTF-16 with BOM
        body.write(0xFF)
        body.write(0xFE)
        body.write(text.toByteArray(Charsets.UTF_16LE))
        addFrame(out, id, body.toByteArray())
    }

    private fun addUsltFrame(out: ByteArrayOutputStream, lyrics: String) {
        val body = ByteArrayOutputStream()
        body.write(0x01) // UTF-16 with BOM
        val hasCjk = lyrics.any { it.code > 0x7F }
        body.write(if (hasCjk) "chi".toByteArray(Charsets.ISO_8859_1) else "eng".toByteArray(Charsets.ISO_8859_1))
        // 内容描述：空字符串（BOM + 0x0000 结束符）
        body.write(0xFF)
        body.write(0xFE)
        body.write(0x00)
        body.write(0x00)
        // 歌词正文
        body.write(0xFF)
        body.write(0xFE)
        body.write(lyrics.toByteArray(Charsets.UTF_16LE))
        addFrame(out, "USLT", body.toByteArray())
    }

    private fun addApicFrame(out: ByteArrayOutputStream, cover: ByteArray, mime: String) {
        val body = ByteArrayOutputStream()
        body.write(0x00) // ISO-8859-1
        body.write(mime.toByteArray(Charsets.ISO_8859_1))
        body.write(0x00)
        body.write(0x03) // front cover
        body.write(0x00) // 空描述
        body.write(cover)
        addFrame(out, "APIC", body.toByteArray())
    }

    private fun mimeOf(cover: ByteArray, hint: String): String {
        if (cover.size >= 4) {
            val b0 = cover[0].toInt() and 0xFF
            val b1 = cover[1].toInt() and 0xFF
            val b2 = cover[2].toInt() and 0xFF
            val b3 = cover[3].toInt() and 0xFF
            if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return "image/png"
            if (b0 == 0xFF && b1 == 0xD8) return "image/jpeg"
            if (b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46) return "image/webp"
            if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46) return "image/gif"
        }
        return hint.ifBlank { "image/jpeg" }.substringBefore(';').trim().ifBlank { "image/jpeg" }
    }

    // ------------------------------------------------------------ FLAC

    private fun writeFlac(
        src: File,
        dst: File,
        title: String,
        artist: String,
        album: String,
        lyrics: String,
        cover: ByteArray?,
        coverMime: String,
    ): Boolean {
        val input = FileInputStream(src).buffered()
        try {
            val magic = ByteArray(4)
            if (input.read(magic) != 4) return false
            if (magic[0] != 'f'.code.toByte() || magic[1] != 'L'.code.toByte() ||
                magic[2] != 'a'.code.toByte() || magic[3] != 'C'.code.toByte()
            ) return false
            val blocks = ArrayList<Pair<Int, ByteArray>>()
            var last = false
            var streamInfo: Pair<Int, ByteArray>? = null
            while (!last) {
                val h = input.read()
                if (h < 0) return false
                last = (h and 0x80) != 0
                val type = h and 0x7F
                val lenBytes = ByteArray(3)
                if (readFully(input, lenBytes) != 3) return false
                val len = ((lenBytes[0].toInt() and 0xFF) shl 16) or
                    ((lenBytes[1].toInt() and 0xFF) shl 8) or (lenBytes[2].toInt() and 0xFF)
                val data = ByteArray(len)
                if (len > 0 && readFully(input, data) != len) return false
                when (type) {
                    0 -> streamInfo = type to data
                    1 -> Unit // 丢弃旧的 PADDING
                    4, 6 -> Unit // 旧的 VORBIS_COMMENT / PICTURE 由新标签替换
                    else -> blocks.add(type to data)
                }
            }
            if (streamInfo == null) return false
            val comments = buildVorbisComment(title, artist, album, lyrics)
            val outBlocks = ArrayList<Pair<Int, ByteArray>>()
            outBlocks.add(streamInfo)
            if (comments.isNotEmpty()) outBlocks.add(4 to comments)
            if (cover != null && cover.isNotEmpty()) outBlocks.add(6 to buildFlacPicture(cover, mimeOf(cover, coverMime)))
            outBlocks.addAll(blocks)
            FileOutputStream(dst).use { out ->
                out.write("fLaC".toByteArray(Charsets.ISO_8859_1))
                outBlocks.forEachIndexed { i, (type, data) ->
                    val isLast = i == outBlocks.lastIndex
                    out.write((if (isLast) 0x80 else 0x00) or (type and 0x7F))
                    out.write((data.size ushr 16) and 0xFF)
                    out.write((data.size ushr 8) and 0xFF)
                    out.write(data.size and 0xFF)
                    out.write(data)
                }
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
            }
            return true
        } finally {
            runCatching { input.close() }
        }
    }

    private fun buildVorbisComment(title: String, artist: String, album: String, lyrics: String): ByteArray {
        val entries = ArrayList<String>()
        if (title.isNotBlank()) entries.add("TITLE=$title")
        if (artist.isNotBlank()) entries.add("ARTIST=$artist")
        if (album.isNotBlank()) entries.add("ALBUM=$album")
        if (lyrics.isNotBlank()) entries.add("LYRICS=$lyrics")
        if (entries.isEmpty()) return ByteArray(0)
        val out = ByteArrayOutputStream()
        val vendor = "dafeiyu-toolbox".toByteArray(Charsets.UTF_8)
        writeLe32(out, vendor.size)
        out.write(vendor)
        writeLe32(out, entries.size)
        for (e in entries) {
            val b = e.toByteArray(Charsets.UTF_8)
            writeLe32(out, b.size)
            out.write(b)
        }
        return out.toByteArray()
    }

    private fun buildFlacPicture(cover: ByteArray, mime: String): ByteArray {
        val out = ByteArrayOutputStream()
        writeBe32(out, 3) // front cover
        val mimeBytes = mime.toByteArray(Charsets.ISO_8859_1)
        writeBe32(out, mimeBytes.size)
        out.write(mimeBytes)
        writeBe32(out, 0) // description length
        writeBe32(out, 0) // width
        writeBe32(out, 0) // height
        writeBe32(out, 0) // depth
        writeBe32(out, 0) // colors
        writeBe32(out, cover.size)
        out.write(cover)
        return out.toByteArray()
    }

    private fun writeLe32(out: ByteArrayOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v ushr 8) and 0xFF)
        out.write((v ushr 16) and 0xFF)
        out.write((v ushr 24) and 0xFF)
    }

    private fun writeBe32(out: ByteArrayOutputStream, v: Int) {
        out.write((v ushr 24) and 0xFF)
        out.write((v ushr 16) and 0xFF)
        out.write((v ushr 8) and 0xFF)
        out.write(v and 0xFF)
    }

    private fun readFully(input: InputStream, buf: ByteArray): Int {
        var off = 0
        while (off < buf.size) {
            val n = input.read(buf, off, buf.size - off)
            if (n < 0) break
            off += n
        }
        return off
    }
}
