package com.dafeiyu.toolsapp.feature.recommend.ui

import android.content.Context
import android.content.Intent
import android.util.LruCache
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.news.OfflineContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

private const val THUMB_TARGET_PX = 512

internal fun decodeSampled(bytes: ByteArray, target: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= target || bounds.outHeight / (sample * 2) >= target) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

private val thumbMemory = object : LruCache<String, Bitmap>(96) {
    override fun sizeOf(key: String, value: Bitmap): Int = 1
}

private fun thumbKey(url: String): String {
    val md = MessageDigest.getInstance("MD5")
    return md.digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
}

private fun thumbFile(context: Context, url: String): File =
    File(File(context.cacheDir, "thumbs").apply { if (!exists()) mkdirs() }, thumbKey(url))

/** 网易封面 CDN 有 p1~p4 多台，某一台解析不了时换一台再试。 */
private fun alternateHosts(url: String): List<String> {
    val prefix = Regex("^https://p\\d\\.music\\.126\\.net/").find(url)?.value ?: return emptyList()
    return (1..4).map { url.replace(prefix, "https://p$it.music.126.net/") }
}

/**
 * 取一张图：内存 → 磁盘 → 网络。成功解码后同时写回内存与磁盘，
 * 同一张封面第二次打开就不用再下载（榜单/歌单预加载靠的就是这层）。
 */
internal fun fetchThumb(context: Context, url: String): Bitmap? {
    if (url.isBlank()) return null
    thumbMemory.get(url)?.let { return it }

    // 内置离线图集的原图单张 2~3MB，直接当缩略图会让图标/封面长期转圈；
    // 这些 url 一律改读 assets 里的缩小版，秒开且不依赖网络。
    OfflineContent.thumbAsset(url)?.let { asset ->
        runCatching {
            context.assets.open(asset).use { decodeSampled(it.readBytes(), THUMB_TARGET_PX) }
        }.getOrNull()?.let {
            thumbMemory.put(url, it)
            return it
        }
    }

    val file = thumbFile(context, url)
    if (file.isFile && file.length() > 0) {
        runCatching { decodeSampled(file.readBytes(), THUMB_TARGET_PX) }.getOrNull()?.let {
            thumbMemory.put(url, it)
            return it
        }
    }

    for (candidate in listOf(url) + alternateHosts(url)) {
        val res = MediaNet.getBytes(candidate, readTimeoutMs = 15_000)
        val bytes = res.getOrNull()
        if (bytes == null) {
            android.util.Log.w("RemoteThumb", "download fail: $candidate -> ${res.exceptionOrNull()}")
            continue
        }
        val bmp = decodeSampled(bytes, THUMB_TARGET_PX)
        if (bmp == null) {
            android.util.Log.w("RemoteThumb", "decode fail: $candidate bytes=${bytes.size}")
            continue
        }
        // 只缓存常规尺寸的图，避免把超大原图塞进 cacheDir
        if (bytes.size <= 1_500_000) runCatching { file.writeBytes(bytes) }
        thumbMemory.put(url, bmp)
        return bmp
    }
    return null
}

/** 后台预热一批封面（榜单/歌单首图），不阻塞界面。 */
suspend fun preloadThumbs(context: Context, urls: List<String>) = withContext(Dispatchers.IO) {
    urls.asSequence().filter { it.isNotBlank() }.distinct().forEach { url ->
        runCatching { fetchThumb(context, url) }
    }
}

/**
 * 图片不设超时：拿不到就一直重试，界面保持加载动画。
 * 不展示「正在加载中」文字，避免失效图源让页面长期停留在加载文案状态。
 */
@Composable
fun RemoteThumb(
    url: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    /** 解码完成后回传宽高比（宽/高），瀑布流据此撑出真实高度。 */
    onAspect: ((Float) -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = thumbMemory.get(url), key1 = url) {
        if (url.isBlank()) return@produceState
        if (value != null) return@produceState
        var attempt = 0
        while (true) {
            val bmp = withContext(Dispatchers.IO) { fetchThumb(context, url) }
            if (bmp != null) {
                value = bmp
                break
            }
            attempt++
            delay(if (attempt < 3) 900 else 2_500)
        }
    }
    BoxWithConstraints(
        modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            LaunchedEffect(bmp) {
                if (bmp.height > 0) onAspect?.invoke(bmp.width.toFloat() / bmp.height.toFloat())
            }
            Image(
                bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.5.dp)
        }
    }
}

fun openLink(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
