package com.dafeiyu.toolsapp.feature.settings.moviesources

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * TVBox / 影视仓 / FongMi / OK 等多仓接口导入：
 * 拉取接口 JSON，递归展开「多仓 urls → 子仓 sites」，筛出 type=1（MacCMS 资源站接口）
 * 的站点，转成工具箱可聚合搜索的 [MovieSource]。
 *
 * type 约定（TVBox 生态）：1 = MacCMS/JSON 资源站接口（可直接 ac=videolist 搜索），
 * 0/2/3 等多为网页解析或 jar 壳，需要额外执行环境，这里不做导入。
 */
object TvBoxImporter {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    /** 多仓递归上限，避免接口互相引用导致死循环。 */
    private const val MAX_DEPTH = 3

    private fun fetch(
        url: String,
        connectTimeoutMs: Int = 8_000,
        readTimeoutMs: Int = 12_000,
    ): String? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json, text/plain, */*")
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val bytes = connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    // 直播列表/配置最大 4MB，避免异常响应拖垮内存
                    if (total > 4 * 1024 * 1024) break
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            decodeText(bytes)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    /** 不少直播源列表是 GBK/GB2312 编码，按 UTF-8 严格解码失败时回退 GBK。 */
    private fun decodeText(bytes: ByteArray): String {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        val text = try {
            decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            runCatching { String(bytes, java.nio.charset.Charset.forName("GBK")) }
                .getOrDefault(String(bytes, Charsets.UTF_8))
        }
        return text.removePrefix("\uFEFF")
    }

    /** 从可能带 BOM / 前缀的响应里截出 JSON 起点。 */
    private fun jsonStart(body: String): Int {
        val obj = body.indexOf('{')
        val arr = body.indexOf('[')
        return when {
            obj < 0 -> arr
            arr < 0 -> obj
            else -> minOf(obj, arr)
        }
    }

    /** 去掉 JSON 里 TVBox 配置常见的 `//` 与 `/* */` 注释（字符串内部不动）。 */
    private fun stripComments(json: String): String {
        val sb = StringBuilder(json.length)
        var i = 0
        var inString = false
        while (i < json.length) {
            val c = json[i]
            val next = if (i + 1 < json.length) json[i + 1] else '\u0000'
            when {
                inString -> {
                    sb.append(c)
                    when {
                        c == '\\' && i + 1 < json.length -> { sb.append(next); i++ }
                        c == '"' -> inString = false
                    }
                }
                c == '"' -> { inString = true; sb.append(c) }
                c == '/' && next == '/' -> {
                    while (i < json.length && json[i] != '\n') i++
                    if (i < json.length) sb.append('\n')
                }
                c == '/' && next == '*' -> {
                    i += 2
                    while (i + 1 < json.length && !(json[i] == '*' && json[i + 1] == '/')) i++
                    i++
                }
                else -> sb.append(c)
            }
            i++
        }
        return sb.toString()
    }

    /**
     * 解析单个 JSON 文本（可能是多仓 object、子仓 object、或站点数组），
     * 把新发现的 MacCMS(type=1) / JS 蜘蛛(type=3) 站点写入 [out]（按 apiBase 去重），
     * 返回后续要抓取的多仓 URL。
     */
    private fun parseOne(body: String, baseUrl: String, out: LinkedHashMap<String, MovieSource>): List<String> {
        val start = jsonStart(body)
        if (start < 0) return emptyList()
        val text = stripComments(body.substring(start).trim())
        val nextUrls = ArrayList<String>()

        if (text.startsWith("[")) {
            // 顶层数组：影视仓多仓的 url 列表
            val arr = runCatching { JSONArray(text) }.getOrNull() ?: return emptyList()
            for (i in 0 until arr.length()) {
                val item = arr.opt(i)
                when (item) {
                    is JSONObject -> item.optString("url").takeIf { it.startsWith("http") }?.let(nextUrls::add)
                    is String -> item.takeIf { it.startsWith("http") }?.let(nextUrls::add)
                }
            }
            return nextUrls
        }

        val root = runCatching { JSONObject(text) }.getOrNull() ?: return emptyList()

        // 多仓格式：urls 数组
        val urls = root.optJSONArray("urls")
        if (urls != null) {
            for (i in 0 until urls.length()) {
                val item = urls.opt(i)
                when (item) {
                    is JSONObject -> item.optString("url").takeIf { it.startsWith("http") }?.let(nextUrls::add)
                    is String -> item.takeIf { it.startsWith("http") }?.let(nextUrls::add)
                }
            }
        }

        // 子仓格式：sites 数组，取 type=1(MacCMS) 与 type=3(JS 蜘蛛)
        val sites = root.optJSONArray("sites")
        if (sites != null) {
            for (i in 0 until sites.length()) {
                val site = sites.optJSONObject(i) ?: continue
                val type = site.optInt("type", -1)
                if (type != 1 && type != 3) continue
                val rawApi = site.optString("api").trim()
                val name = site.optString("name").trim()
                if (rawApi.isBlank() || name.isBlank()) continue
                val api = resolveUrl(baseUrl, rawApi) ?: rawApi
                if (!api.startsWith("http")) continue
                val key = api.lowercase().trimEnd('/')
                if (out.containsKey(key)) continue
                if (type == 1) {
                    out[key] = MovieSource(
                        id = "user_" + Integer.toHexString((name.hashCode() and 0x7fffffff)) + "_" + out.size,
                        name = name,
                        kind = SourceKind.API,
                        summary = "TVBox 导入 · MacCMS",
                        apiBase = api,
                        searchable = true,
                        defaultEnabled = true,
                    )
                } else {
                    // type=3 仅导入 drpy2 JS 蜘蛛（api 是 .js 文件）；jar 类名 / Python(.py) 蜘蛛跳过
                    if (!api.lowercase().endsWith(".js")) continue
                    out[key] = MovieSource(
                        id = "user_" + Integer.toHexString((name.hashCode() and 0x7fffffff)) + "_" + out.size,
                        name = name,
                        kind = SourceKind.JS,
                        summary = "TVBox 导入 · JS 蜘蛛",
                        apiBase = api,
                        searchable = true,
                        defaultEnabled = true,
                    )
                }
            }
        }

        return nextUrls
    }

    /** 拉取并递归展开一个 TVBox 接口地址，返回去重后的 MacCMS + JS 蜘蛛站点列表。 */
    suspend fun importFromUrl(url: String): List<MovieSource> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, MovieSource>()
        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        queue.addLast(url)

        var depth = 0
        while (queue.isNotEmpty() && depth < MAX_DEPTH) {
            val batch = ArrayList<String>(queue)
            queue.clear()
            depth++
            for (cur in batch) {
                if (!visited.add(cur)) continue
                val body = fetch(cur) ?: continue
                val next = parseOne(body, cur, out)
                for (n in next) if (n !in visited) queue.addLast(n)
            }
        }
        out.values.toList()
    }

    /**
     * 拉取一个 TVBox 接口里的 `lives`（直播源）数组，逐条下载其 m3u / txt 频道列表，
     * 解析出可播放的直播频道（按播放地址去重），返回合并后的频道列表。
     */
    suspend fun importLives(url: String): List<LiveChannel> = withContext(Dispatchers.IO) {
        val body = fetch(url) ?: return@withContext emptyList()
        val start = jsonStart(body)
        if (start < 0) return@withContext emptyList()
        val root = runCatching { JSONObject(stripComments(body.substring(start).trim())) }.getOrNull()
            ?: return@withContext emptyList()
        val lives = root.optJSONArray("lives") ?: return@withContext emptyList()

        val out = LinkedHashMap<String, LiveChannel>()
        for (i in 0 until lives.length()) {
            val live = lives.optJSONObject(i) ?: continue
            val name = live.optString("name").trim()
            val rawUrl = live.optString("url").trim()
            if (name.isBlank() || rawUrl.isBlank()) continue
            val target = resolveUrl(url, rawUrl) ?: rawUrl
            for (ch in fetchChannels(target)) {
                out.putIfAbsent(ch.url, ch)
            }
        }
        out.values.toList()
    }

    /**
     * 直接下载一个 m3u / txt 直播列表 URL，解析成可播放频道（用于内置直播源一键加载）。
     */
    suspend fun importLiveList(url: String): List<LiveChannel> = withContext(Dispatchers.IO) {
        fetchChannels(url)
    }

    /** 下载一个直播列表（m3u / txt），解析成频道。 */
    private fun fetchChannels(url: String): List<LiveChannel> {
        // 直播列表通常几百 KB，超时收紧一点，避免卡住整页加载
        val body = fetch(url, connectTimeoutMs = 5_000, readTimeoutMs = 9_000) ?: return emptyList()
        return parseM3u(body, url)
    }

    /** 解析 m3u（#EXTM3U / #EXTINF）与 txt（`频道名,URL`）两种直播列表格式。 */
    private fun parseM3u(body: String, baseUrl: String): List<LiveChannel> {
        val result = ArrayList<LiveChannel>()
        val logoRe = Regex("tvg-logo=\"([^\"]*)\"")
        var pendingName = ""
        var pendingLogo = ""
        for (rawLine in body.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTINF") -> {
                    pendingName = line.substringAfter(',').trim()
                    pendingLogo = logoRe.find(line)?.groupValues?.get(1).orEmpty()
                }
                line.startsWith("#") -> Unit
                line.startsWith("http") -> {
                    if (pendingName.isNotBlank()) {
                        result.add(LiveChannel(pendingName, pendingLogo, cleanLiveUrl(line)))
                    }
                    pendingName = ""
                    pendingLogo = ""
                }
                line.contains(",") -> {
                    // txt 格式为「频道名,URL」；用第一个逗号切分，避免 URL 自带的逗号被截断
                    val idx = line.indexOf(',')
                    val nm = line.substring(0, idx).trim().trim('"', '\'')
                    val u = cleanLiveUrl(line.substring(idx + 1))
                    val resolved = resolveUrl(baseUrl, u) ?: u
                    if (nm.isNotBlank() && resolved.startsWith("http")) {
                        result.add(LiveChannel(nm, "", resolved))
                    }
                }
            }
        }
        return result
    }

    /** 相对路径（如 `./list.txt`）基于接口地址解析成绝对 URL；已是绝对 URL 则原样返回。 */
    private fun resolveUrl(base: String, rel: String): String? {
        val t = rel.trim()
        if (t.startsWith("http://") || t.startsWith("https://")) return t
        return runCatching { java.net.URI(base).resolve(t).toString() }.getOrNull()
    }
}

/** 直播源常见「http://xxx.m3u8$线路标签」写法：去掉 $ 之后的标签、引号与首尾空白，并还原 XML/HTML 转义。 */
internal fun cleanLiveUrl(raw: String): String {
    var u = raw.trim().trim('"', '\'', ',', '，')
    val dollar = u.indexOf('$')
    if (dollar > 0) u = u.substring(0, dollar)
    // 部分 m3u 里 URL 的 & 被写成 &amp;，直接请求会参数错乱
    if (u.contains("&amp;")) u = u.replace("&amp;", "&")
    if (u.contains("&#38;")) u = u.replace("&#38;", "&")
    if (u.contains("&#x26;")) u = u.replace("&#x26;", "&")
    return u.trim()
}

/** 一个可直接播放的直播频道。 */
data class LiveChannel(
    val name: String,
    val logo: String = "",
    val url: String,
)
