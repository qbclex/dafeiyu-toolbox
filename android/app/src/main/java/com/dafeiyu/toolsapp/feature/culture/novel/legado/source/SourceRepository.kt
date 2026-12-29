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

    /** 来自 pub.vlinkx.cn/hysxs 导航页里各具体站点的书源（aoaostar / Yiove / 适配源）。 */
    data class Preset(
        val name: String,
        val url: String,
        val note: String,
        val kind: String = "小说",
        /** 非空时从内置 vlink_curated_sources.json 按 bookSourceGroup 过滤导入。 */
        val assetFilter: String = "",
    )

    val PRESETS = listOf(
        Preset("全量综合", DEFAULT_URL, "乐读全量合集，持续更新", "小说"),
        Preset("XIU2 精品", XIU2_URL, "XIU2 精选书源，含起点/笔趣阁等", "小说"),
        Preset("破冰书源", "https://legado.aoaostar.com/sources/4dc410d1.json", "aoaostar 破冰合集（128 条）", "小说"),
        Preset("关耳女频", "https://legado.aoaostar.com/sources/e3e5d620.json", "aoaostar 关耳女频（86 条）", "小说"),
        Preset("三舞书源", "https://legado.aoaostar.com/sources/2a1f129b.json", "酷安@三舞313 分享（1554 条）", "小说"),
        Preset("开源阅读软件", "https://legado.aoaostar.com/sources/3bb7b751.json", "酷安@开源阅读软件分享（2117 条）", "小说"),
        Preset("shidahuilang", "https://legado.aoaostar.com/sources/e29e19ee.json", "shidahuilang 书源（939 条）", "小说"),
        Preset("墨阁三源", "https://shuyuan-api.yiove.com/import/book-source-collection/46b8b78b-44bd-4e38-a6aa-94bda69e4f55", "Yiove：墨阁小说/听书/漫画三源合集", "综合"),
        Preset("墨阁听书", "https://shuyuan-api.yiove.com/import/book-source/c9343a31-a3c0-476d-b0c5-0bbce3cf60e1", "Yiove：墨阁听书（JSON API）", "听书"),
        Preset("99听书", "https://shuyuan-api.yiove.com/import/book-source/79927ab7-ffc3-4574-b184-cb3eb3be5893", "Yiove：99听书网", "听书"),
        Preset("懒人听书", "https://shuyuan-api.yiove.com/import/book-source/68568cdc-130b-432b-9065-29be8e263d38", "Yiove：懒人听书", "听书"),
        Preset("听友FM", "https://shuyuan-api.yiove.com/import/book-source/3f386a91-b69e-4291-8d48-da8bfb79691d", "Yiove：听友FM 听书", "听书"),
        Preset("喜马拉雅", "https://shuyuan-api.yiove.com/import/book-source/efcab667-ad8c-4a40-a401-9d607685f7c7", "Yiove：喜马拉雅", "听书"),
        Preset("短剧适配", "", "80s手机电影 + 番茄短剧（按当前站点页面适配，已内置）", "短剧", "VLink短剧"),
        Preset("听书适配", "", "听友FM（已验证可播）/懒人听书/墨阁/99/喜马拉雅（已内置）", "听书", "VLink听书"),
    )

    private const val PREFS = "legado_sources_v1"
    private const val KEY_URL = "subscribe_url"
    private const val KEY_DISABLED = "disabled"
    private const val KEY_COUNT = "source_count"
    private const val KEY_CURATED = "curated_v6"
    private const val CURATED_ASSET = "vlink_curated_sources.json"
    /** 随 APK 内嵌的全量书源条数，仅用于首页快速显示，不参与解析。 */
    private const val EMBEDDED_COUNT = 2583

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build().apply { dispatcher.maxRequestsPerHost = 16 }

    private var cache: List<BookSource>? = null
    private var disabledCache: Set<String>? = null
    private var rssCache: List<RssSource>? = null

    private fun store(context: Context): File =
        File(context.filesDir, "legado_sources").apply { mkdirs() }

    private fun dataFile(context: Context): File = File(store(context), "sources.json")

    private fun rssDataFile(context: Context): File = File(store(context), "rss_sources.json")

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
        val curated = loadCuratedAsset(context)
        // 全量 + 适配源随包内嵌，离线可用，不再依赖首次联网下载
        val embedded = mergeList(loadAsset(context, "legado_sources_full.json"), curated)
        val fallback = if (embedded.isNotEmpty()) embedded else runCatching {
            context.assets.open("legado_sources_fallback.json").bufferedReader().use { it.readText() }
        }.getOrNull()?.let(::parse).orEmpty()
        val prefs = context.getSharedPreferences(PREFS, 0)
        // 有本地缓存（包括联网合并后的书源）就优先用；老版本缓存补合一次新增的适配源
        val parsed = if (cached.isNotEmpty()) {
            val migrated = prefs.getBoolean(KEY_CURATED, false)
            if (migrated || curated.isEmpty()) cached else {
                val merged = mergeList(cached, curated)
                runCatching { dataFile(context).writeText(toJson(merged)) }
                prefs.edit().putBoolean(KEY_CURATED, true).apply()
                merged
            }
        } else if (fallback.isNotEmpty()) {
            runCatching { dataFile(context).writeText(toJson(fallback)) }
            prefs.edit().putBoolean(KEY_CURATED, true).apply()
            fallback
        } else {
            emptyList()
        }
        cache = parsed
        prefs.edit().putInt(KEY_COUNT, parsed.size).apply()
        return parsed
    }

    private fun loadAsset(context: Context, name: String): List<BookSource> = runCatching {
        context.assets.open(name).bufferedReader().use { it.readText() }
    }.getOrNull()?.let(::parse).orEmpty()

    private fun loadCuratedAsset(context: Context): List<BookSource> = loadAsset(context, CURATED_ASSET)

    private fun mergeList(base: List<BookSource>, incoming: List<BookSource>): List<BookSource> {
        val merged = LinkedHashMap<String, BookSource>(base.size + incoming.size)
        base.forEach { merged[it.key] = it }
        incoming.forEach { merged[it.key] = it }
        return merged.values.toList()
    }

    private fun toJson(list: List<BookSource>): String {
        val array = JSONArray()
        list.forEach { array.put(it.raw) }
        return array.toString()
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
                val body = download(url.trim())
                val incoming = if (body.trim().startsWith("[") || body.trim().startsWith("{")) parse(body) else emptyList()
                if (incoming.isEmpty()) error("书源列表为空")
                mergeIncoming(context, incoming)
            }.getOrElse { RefreshResult(0, 0, 0, it.errorMessage()) }
        }

    /** 一键导入/剪贴板中的原始 JSON 或 URL：内容直接解析，否则按订阅地址下载。 */
    suspend fun importFromText(context: Context, text: String): RefreshResult =
        withContext(Dispatchers.IO) {
            val raw = text.trim()
            if (raw.isEmpty()) return@withContext RefreshResult(0, 0, 0, "导入内容为空")
            val direct = if (raw.startsWith("[") || raw.startsWith("{")) parse(raw) else emptyList()
            if (direct.isNotEmpty()) {
                return@withContext runCatching { mergeIncoming(context, direct) }
                    .getOrElse { RefreshResult(0, 0, 0, it.errorMessage()) }
            }
            val url = Regex("https?://[^\\s\"'<>]+").find(raw)?.value ?: raw
            refresh(context, url)
        }

    // ------------------------------------------------------------------ 订阅源（RSS）

    /** 读本地订阅源缓存。 */
    fun loadRss(context: Context): List<RssSource> {
        rssCache?.let { return it }
        val cached = runCatching { parseRss(rssDataFile(context).readText()) }.getOrDefault(emptyList())
        rssCache = cached
        return cached
    }

    /** 一键导入/剪贴板中的订阅源 JSON 或 URL。 */
    suspend fun importRssFromText(context: Context, text: String): RefreshResult =
        withContext(Dispatchers.IO) {
            val raw = text.trim()
            if (raw.isEmpty()) return@withContext RefreshResult(0, 0, 0, "导入内容为空")
            val direct = if (raw.startsWith("[") || raw.startsWith("{")) parseRss(raw) else emptyList()
            if (direct.isNotEmpty()) {
                return@withContext runCatching { mergeRss(context, direct) }
                    .getOrElse { RefreshResult(0, 0, 0, it.errorMessage()) }
            }
            val url = Regex("https?://[^\\s\"'<>]+").find(raw)?.value ?: raw
            runCatching {
                val body = download(url.trim())
                val incoming = if (body.trim().startsWith("[") || body.trim().startsWith("{")) parseRss(body) else emptyList()
                if (incoming.isEmpty()) error("订阅源列表为空")
                mergeRss(context, incoming)
            }.getOrElse { RefreshResult(0, 0, 0, it.errorMessage()) }
        }

    /** 合并订阅源（按 sourceUrl 去重，新数据覆盖同源旧数据）。 */
    fun mergeRss(context: Context, incoming: List<RssSource>): RefreshResult = runCatching {
        val existing = loadRss(context)
        val oldKeys = existing.mapTo(HashSet()) { it.key }
        val newKeys = incoming.mapTo(HashSet()) { it.key }
        val added = newKeys.count { it !in oldKeys }
        val updated = newKeys.count { it in oldKeys }
        val merged = LinkedHashMap<String, RssSource>(existing.size + incoming.size)
        existing.forEach { merged[it.key] = it }
        incoming.forEach { merged[it.key] = it }
        val list = merged.values.toList()
        val array = JSONArray()
        list.forEach { array.put(it.raw) }
        rssDataFile(context).writeText(array.toString())
        rssCache = list
        RefreshResult(list.size, added, updated, null)
    }.getOrElse { RefreshResult(0, 0, 0, it.errorMessage()) }

    /** 清空订阅源。 */
    fun resetRss(context: Context): Int = runCatching {
        val f = rssDataFile(context)
        if (f.exists()) f.delete()
        rssCache = emptyList()
        0
    }.getOrDefault(0)

    /** 导入内置的 VLink 适配源（按 bookSourceGroup 过滤，空则全部）。 */
    fun importCurated(context: Context, groupFilter: String = ""): RefreshResult = runCatching {
        val all = loadCuratedAsset(context)
        val incoming = if (groupFilter.isBlank()) all else all.filter { it.group.contains(groupFilter) }
        if (incoming.isEmpty()) error("没有可导入的适配源")
        mergeIncomingSync(context, incoming)
    }.getOrElse { RefreshResult(0, 0, 0, it.errorMessage()) }

    private fun mergeIncoming(context: Context, incoming: List<BookSource>): RefreshResult =
        mergeIncomingSync(context, incoming)

    private fun mergeIncomingSync(context: Context, incoming: List<BookSource>): RefreshResult {
        val existing = load(context)
        val oldKeys = existing.mapTo(HashSet()) { it.key }
        val newKeys = incoming.mapTo(HashSet()) { it.key }
        val added = newKeys.count { it !in oldKeys }
        val updated = newKeys.count { it in oldKeys }
        val merged = mergeList(existing, incoming)
        val tmp = File(store(context), "sources.tmp")
        tmp.writeText(toJson(merged))
        val final = dataFile(context)
        if (final.exists() && !final.delete()) error("旧书源文件无法覆盖")
        if (!tmp.renameTo(final)) error("书源文件写入失败")
        cache = merged
        context.getSharedPreferences(PREFS, 0).edit().putInt(KEY_COUNT, merged.size).apply()
        return RefreshResult(merged.size, added, updated, null)
    }

    private fun Throwable.errorMessage(): String =
        message?.takeIf { it.isNotBlank() } ?: "导入失败"

    /** 清空联网追加的书源，恢复为随包内嵌的全量 + 适配源。 */
    fun resetToEmbedded(context: Context): Int = runCatching {
        val list = mergeList(loadAsset(context, "legado_sources_full.json"), loadCuratedAsset(context))
        if (list.isEmpty()) return@runCatching load(context).size
        dataFile(context).writeText(toJson(list))
        cache = list
        context.getSharedPreferences(PREFS, 0).edit()
            .putInt(KEY_COUNT, list.size)
            .putBoolean(KEY_CURATED, true).apply()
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
        if (text.isEmpty()) return emptyList()
        // 兼容三种返回形态：直接数组 / 单个书源对象 / {code,data:[…]} 或 {data:[…]} 之类的包装对象
        val array = when {
            text.startsWith("[") -> JSONArray(text)
            text.startsWith("{") -> {
                val obj = JSONObject(text)
                findSourceArray(obj) ?: JSONArray().put(obj)
            }
            else -> return emptyList()
        }
        (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.let { o ->
                if (RssSource.isRss(o)) null else BookSource.from(o)
            }
        }
    }.getOrDefault(emptyList())

    /** 从 JSON 里解析订阅源（RSS）。与 parse 互补，只保留订阅源、丢弃书源。 */
    fun parseRss(json: String): List<RssSource> = runCatching {
        val text = json.trim().removePrefix("\uFEFF")
        if (text.isEmpty()) return emptyList()
        val array = when {
            text.startsWith("[") -> JSONArray(text)
            text.startsWith("{") -> {
                val obj = JSONObject(text)
                findSourceArray(obj) ?: JSONArray().put(obj)
            }
            else -> return emptyList()
        }
        (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.let { o ->
                if (RssSource.isRss(o)) RssSource.from(o) else null
            }
        }
    }.getOrDefault(emptyList())

    /**
     * 从包装对象里递归找书源数组。Yiove 的 shuyuan-api 返回
     * `{"code":200,"data":[{书源}…]}`，旧实现把它当单个对象解析导致「书源列表为空」。
     */
    private fun findSourceArray(obj: JSONObject): JSONArray? {
        val knownKeys = listOf(
            "data", "sources", "source", "list", "items", "result", "records",
            "booksource", "bookSource", "book_sources", "bookSources", "books",
        )
        for (key in knownKeys) {
            val v = obj.opt(key) ?: continue
            when (v) {
                is JSONArray -> if (v.length() > 0) return v
                is String -> runCatching { JSONArray(v) }.getOrNull()?.takeIf { it.length() > 0 }?.let { return it }
                is JSONObject -> findSourceArray(v)?.let { return it }
            }
        }
        // 兜底：任意字段里第一个非空 JSONArray（排除规则对象，规则一般是 JSONObject）
        val it = obj.keys()
        while (it.hasNext()) {
            val v = obj.opt(it.next())
            if (v is JSONArray && v.length() > 0) return v
        }
        return null
    }

    data class RefreshResult(val count: Int, val added: Int, val updated: Int, val error: String?)
}
