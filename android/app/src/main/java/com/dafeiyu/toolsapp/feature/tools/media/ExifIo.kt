package com.dafeiyu.toolsapp.feature.tools.media

import android.content.Context
import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import java.io.File

/** 组 G：EXIF 平台读写。 */
object ExifIo {
    fun read(context: Context, uri: Uri): Map<String, String> = runCatching {
        val tags = LinkedHashMap<String, String>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            val exif = ExifInterface(input)
            for ((tag, _) in ExifKit.displayTags) {
                val value = exif.getAttribute(tag)
                if (!value.isNullOrBlank()) tags[tag] = value
            }
        }
        tags
    }.getOrDefault(emptyMap())

    fun write(context: Context, uri: Uri, updates: Map<String, String>): Boolean = runCatching {
        val cache = File(context.cacheDir, "exif_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            cache.outputStream().use { output -> input.copyTo(output) }
        }
        val exif = ExifInterface(cache.absolutePath)
        for ((tag, value) in updates) exif.setAttribute(tag, value)
        exif.saveAttributes()
        cache.delete()
        true
    }.getOrDefault(false)

    fun stripCopy(context: Context, uri: Uri): Bitmap? =
        ImageIo.loadBitmap(context, uri)
}
