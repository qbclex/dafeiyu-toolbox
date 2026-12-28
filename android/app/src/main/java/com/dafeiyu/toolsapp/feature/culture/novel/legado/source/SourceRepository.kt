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

    /** 来自 VLink「华缘社-小说聚合」页（pub.vlinkx.cn/hysxs）的在线阅读/书源分享。 */
    data class Preset(val name: String, val url: String, val note: String)

    val PRESETS = listOf(
        Preset("全量综合", DEFAULT_URL, "乐读全量合集，持续更新"),
        Preset("XIU2 精品", XIU2_URL, "XIU2 精选书源，含起点/笔趣阁等"),
    )

    private const val PREFS = "legado_sources_v1"
    private const val KEY_URL = "subscribe_url"
    private const val KEY_DISABLED = "disabled"
    private const val KEY_COUNT = "source_count"
    /** 随 APK 内嵌的全量书源条数，仅用于首页快速显示，不参与解析。 */
    private const val EMBEDDED_COUNT = 3893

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
        // 有本地缓存（包括联网合并后的书源）就优先用；只有从未落盘时才把内嵌全量写入缓存
        val parsed = if (cached.isNotEmpty()) {
            cached
        } else if (fallback.isNotEmpty()) {
            runCatching {
                dataFile(context).writeText(context.assets.open("legado_sources_full.json")
                    .bufferedReader().use { it.readText() })
            }
            fallback
        } else {
            emptyList()
        }
        cache = parsed
        context.getSharedPreferences(PREFS, 0).edit().putInt(KEY_COUNT, parsed.size).apply()
        return parsed
    }

    /** 首页显示用的轻量计数，避免在主线程解析 20MB JSON。 */
    fun sourceCount(context: Context): Int =
        if (cache != null) cache!!.size
        else context.getSharedPreferences(PREFS, 0).getInt(KEY_COUNT, EMBEDDED_COUNT)

    /**
     * 从订阅地址导入书源，并与现有书源合并（按 bookSourceUrl 去重，新数据覆盖同源旧数据）。
     * 不再整包替换，这样导入单一书源或精品订阅时不会弄丢内嵌的全量书源。
     */
    suspend fun refresh(context: Context, url: String = subscribeUrl(context)): RefreshResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = download(url)
                val incoming = parse(body)
                if (incoming.isEmpty()) error("书源列表为空")
                val existing = load(context)
                val oldKeys = existing.mapTo(HashSet()) { it.key }
                val newKeys = incoming.mapTo(HashSet()) { it.key }
                val added = newKeys.count { it !in oldKeys }
                val updated = newKeys.count { it in oldKeys }
                val merged = LinkedHashMap<String, BookSource>(existing.size + incoming.size)
                existing.forEach { merged[it.key] = it }
                incoming.forEach { merged[it.key] = it }
                val array = JSONArray()
                merged.values.forEach { array.put(it.raw) }
                val tmp = File(store(context), "sources.tmp")
                tmp.writeText(array.toString())
                val final = dataFile(context)
                if (final.exists() && !final.delete()) error("旧书源文件无法覆盖")
                if (!tmp.renameTo(final)) error("书源文件写入失败")
                val list = merged.values.toList()
                cache = list
                context.getSharedPreferences(PREFS, 0).edit().putInt(KEY_COUNT, list.size).apply()
                RefreshResult(list.size, added, updated, null)
            }.getOrElse { RefreshResult(0, 0, 0, it.message ?: "导入失败") }
        }

    /** 清空联网追加的书源，恢复为随包内嵌的全量书源。 */
    fun resetToEmbedded(context: Context): Int = runCatching {
        val body = context.assets.open("legado_sources_full.json")
            .bufferedReader().use { it.readText() }
        val list = parse(body)
        if (list.isEmpty()) return@runCatching load(context).size
        dataFile(context).writeText(body)
        cache = list
        context.getSharedPreferences(PREFS, 0).edit().putInt(KEY_COUNT, list.size).apply()
        list.size
    }.getOrElse { load(context).size }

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

    data class RefreshResult(val count: Int, val added: Int, val updated: Int, val error: String?)
}
