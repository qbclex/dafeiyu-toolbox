package com.dafeiyu.toolsapp.feature.culture.novel.legado.source

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 书源仓库：整包导入第三方书源，不做人工筛选。
 * 导入地址默认指向用户指定的书源站，用户也可以在书源管理页改成自己的订阅。
 */
object SourceRepository {

    const val DEFAULT_URL = "https://legado.aoaostar.com/sources/b778fe6b.json"
    const val XIU2_URL = "https://legado.aoaostar.com/sources/71e56d4f.json"

    private const val PREFS = "legado_sources_v1"
    private const val KEY_URL = "subscribe_url"
    private const val KEY_DISABLED = "disabled"
    private const val KEY_COUNT = "source_count"
    /** 随 APK 内嵌的全量书源条数，仅用于首页快速显示，不参与解析。 */
    private const val EMBEDDED_COUNT = 3906

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build().apply { dispatcher.maxRequestsPerHost = 16 }

    private var cache: List<BookSource>? = null
    private var disabledCache: Set<String>? = null

    private fun store(context: Context): File =
        File(context.filesDir, "legado_sources").apply { mkdirs() }

    private fun dataFile(context: Context): File = File(store(context), "sources.json")

    fun subscribeUrl(context: Context): String =
        context.getSharedPreferences(PREFS, 0).getString(KEY_URL, null)?.takeIf { it.isNotBlank() } ?: DEFAULT_URL

    fun setSubscribeUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_URL, url.trim()).apply()
    }

    private fun disabled(context: Context): Set<String> {
        disabledCache?.let { return it }
        val raw = context.getSharedPreferences(PREFS, 0).getString(KEY_DISABLED, "").orEmpty()
        return raw.split('|').filter { it.isNotBlank() }.toSet().also { disabledCache = it }
    }

    fun isEnabled(context: Context, source: BookSource): Boolean =
        source.key !in disabled(context)

    fun setEnabled(context: Context, source: BookSource, enabled: Boolean) {
        val next = disabled(context).toMutableSet()
        if (enabled) next.remove(source.key) else next.add(source.key)
        disabledCache = next
        context.getSharedPreferences(PREFS, 0).edit()
            .putString(KEY_DISABLED, next.joinToString("|")).apply()
    }

    /** 读本地缓存；没有任何缓存时回退到随 APK 附带的小样本（不阻塞 UI）。 */
    fun load(context: Context): List<BookSource> {
        cache?.let { return it }
        val cached = runCatching { parse(dataFile(context).readText()) }.getOrDefault(emptyList())
        // 全量书源随包内嵌，离线可用，不再依赖首次联网下载
        val embedded = runCatching {
            context.assets.open("legado_sources_full.json").bufferedReader().use { it.readText() }
        }.getOrNull()?.let(::parse).orEmpty()
        val fallback = if (embedded.isNotEmpty()) embedded else runCatching {
            context.assets.open("legado_sources_fallback.json").bufferedReader().use { it.readText() }
        }.getOrNull()?.let(::parse).orEmpty()
        // 老版本联网导入可能只拿到部分源；内嵌全量更完整时覆盖本地缓存
        val parsed = if (fallback.size > cached.size) {
            runCatching {
                dataFile(context).writeText(context.assets.open("legado_sources_full.json")
                    .bufferedReader().use { it.readText() })
            }
            fallback
        } else if (cached.isNotEmpty()) cached else fallback
        cache = parsed
        context.getSharedPreferences(PREFS, 0).edit().putInt(KEY_COUNT, parsed.size).apply()
        return parsed
    }

    /** 首页显示用的轻量计数，避免在主线程解析 20MB JSON。 */
    fun sourceCount(context: Context): Int =
        if (cache != null) cache!!.size
        else context.getSharedPreferences(PREFS, 0).getInt(KEY_COUNT, EMBEDDED_COUNT)

    /** 从订阅地址整包刷新；失败时保留原缓存。 */
    suspend fun refresh(context: Context, url: String = subscribeUrl(context)): RefreshResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = download(url)
                val list = parse(body)
                if (list.isEmpty()) error("书源列表为空")
                // 先写临时文件再替换，避免中途失败留下半截 JSON
                val tmp = File(store(context), "sources.tmp")
                tmp.writeText(body)
                val final = dataFile(context)
                if (final.exists() && !final.delete()) error("旧书源文件无法覆盖")
                if (!tmp.renameTo(final)) error("书源文件写入失败")
                cache = list
                context.getSharedPreferences(PREFS, 0).edit().putInt(KEY_COUNT, list.size).apply()
                RefreshResult(list.size, null)
            }.getOrElse { RefreshResult(0, it.message ?: "导入失败") }
        }

    /** 书源包约 20MB，单连接很慢；支持 Range 时并行分段拉取，否则退回单连接。 */
    private suspend fun download(url: String): String {
        val length = runCatching {
            client.newCall(Request.Builder().url(url).head().build()).execute().use {
                if (it.isSuccessful) it.body?.contentLength() ?: -1L else -1L
            }
        }.getOrDefault(-1L)
        if (length <= 0 || length > 200L * 1024 * 1024) return downloadOnce(url)
        val parts = 16
        val step = (length + parts - 1) / parts
        var chunks = coroutineScope {
            (0 until parts).map { index ->
                async(Dispatchers.IO) {
                    val from = index * step
                    val to = minOf(from + step - 1, length - 1)
                    var bytes: ByteArray? = null
                    repeat(3) {
                        bytes = fetchRange(url, from, to)
                        if (bytes != null) return@repeat
                        Thread.sleep(400L)
                    }
                    index to bytes
                }
            }.awaitAll()
        }
        // 个别分段失败时串行补抓，避免整包退回单连接
        chunks.filter { it.second == null }.forEach { failed ->
            val index = failed.first
            val from = index * step
            val to = minOf(from + step - 1, length - 1)
            val bytes = fetchRange(url, from, to)
            chunks = chunks.map { if (it.first == index && it.second == null) index to bytes else it }
        }
        if (chunks.any { it.second == null }) return downloadOnce(url)
        val out = ByteArray(length.toInt())
        chunks.sortedBy { it.first }.forEach { (index, bytes) ->
            val from = (index * step).toInt()
            bytes?.let { System.arraycopy(it, 0, out, from, minOf(it.size, out.size - from)) }
        }
        return String(out, Charsets.UTF_8)
    }

    private fun fetchRange(url: String, from: Long, to: Long): ByteArray? = runCatching {
        val request = Request.Builder().url(url)
            .header("Range", "bytes=$from-$to")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code != 206) return null
            response.body?.bytes()
        }
    }.getOrNull()

    private fun downloadOnce(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            .header("Accept", "application/json, text/plain, */*")
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
    }


    fun parse(json: String): List<BookSource> = runCatching {
        val text = json.trim().removePrefix("\uFEFF")
        val array = when {
            text.startsWith("[") -> JSONArray(text)
            text.startsWith("{") -> JSONArray().put(JSONObject(text))
            else -> return emptyList()
        }
        (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.let(BookSource::from)
        }
    }.getOrDefault(emptyList())

    data class RefreshResult(val count: Int, val error: String?)
}
