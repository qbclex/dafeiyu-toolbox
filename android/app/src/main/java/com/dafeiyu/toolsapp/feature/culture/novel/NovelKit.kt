package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Context
import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSourceEngine
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.SourceRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

/**
 * 小说引擎 —— 对齐鱼儿工具箱 v101 的 Novel.java：
 * 多源搜索（独步 / 得奇，v101 里的笔趣阁与搬山人已停站）、去重排序、
 * 章节表、正文抓取与广告清洗，外加搜索缓存。
 *
 * 每家的页面结构不同，所以按书源各写一份解析：
 *   独步  dbxsd.com        搜索 /plus/search.php?q=  目录 /book/<slug>/  正文 #cont-body（_N 分页）
 *   得奇  deqixiaoshuo.com 搜索 /search/?searchkey= 目录 /novel/<id>.html 正文 #content 里的 <p>
 */
object NovelKit {

    const val TITLE = "小说"
    const val SUBTITLE = "多源搜索 · 热门推荐 · 在线阅读"
    const val SEARCH_HINT = "搜索书名 / 作者"
    const val EMPTY = "没有找到这本书，换个关键词试试"
    const val CONNECT_FAIL = "书源连接失败，稍后重试"
    const val LOAD_FAIL = "本章加载失败，试试下一章"

    private const val UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/120.0.0.0 Mobile Safari/537.36"

    /** v101 首页「热门推荐」的 20 本，点书名直接按书名搜。 */
    data class HotBook(val title: String, val author: String, val genre: String)

    val HOT: List<HotBook> = listOf(
        HotBook("斗罗大陆", "唐家三少", "玄幻"),
        HotBook("斗破苍穹", "天蚕土豆", "玄幻"),
        HotBook("诡秘之主", "爱潜水的乌贼", "奇幻"),
        HotBook("遮天", "辰东", "仙侠"),
        HotBook("凡人修仙传", "忘语", "仙侠"),
        HotBook("雪中悍刀行", "烽火戏诸侯", "武侠"),
        HotBook("剑来", "烽火戏诸侯", "仙侠"),
        HotBook("庆余年", "猫腻", "架空"),
        HotBook("间客", "猫腻", "科幻"),
        HotBook("将夜", "猫腻", "玄幻"),
        HotBook("全职高手", "蝴蝶蓝", "电竞"),
        HotBook("盗墓笔记", "南派三叔", "悬疑"),
        HotBook("鬼吹灯", "天下霸唱", "悬疑"),
        HotBook("三体", "刘慈欣", "科幻"),
        HotBook("悟空传", "今何在", "仙侠"),
        HotBook("宠魅", "风凌天下", "玄幻"),
        HotBook("大主宰", "天蚕土豆", "玄幻"),
        HotBook("完美世界", "辰东", "玄幻"),
        HotBook("神墓", "辰东", "玄幻"),
        HotBook("梦里花落知多少", "郭敬明", "青春"),
    )

    const val SOURCE_DEQI = "得奇小说"
    const val SOURCE_DBXSD = "独步小说"
    val ALL_SOURCES = listOf(SOURCE_DEQI, SOURCE_DBXSD)

    data class Hit(
        val title: String,
        val author: String,
        val cover: String,
        val desc: String,
        val source: String,
        val url: String,
        /** 同书在多个书源命中时用「 / 」拼接，便于 UI 标注「多源」。 */
        val sources: String = "",
        /** Legado 书源标识；空值表示内置源。 */
        val sourceKey: String = "",
    )

    data class Chapter(val title: String, val url: String)

    data class BookDetail(val hit: Hit, val intro: String, val chapters: List<Chapter>)

    /** 每个书源的搜索结果单独保留，UI 可以显示哪个源成功、哪个源失败。 */
    data class SearchOutcome(
        val source: String,
        val hits: List<Hit>,
        val error: String? = null,
    )

    data class SearchResult(
        val hits: List<Hit>,
        val outcomes: List<SearchOutcome>,
    )

    // ------------------------------------------------------------------ 书源

    private interface Source {
        val label: String
        fun search(keyword: String): List<Hit>
        fun chapters(bookUrl: String): List<Chapter>
        fun content(chapterUrl: String): String
    }

    private fun fetch(url: String, timeoutMs: Int = 20_000): String? =
        NewsNet.get(url, userAgent = UA, readTimeoutMs = timeoutMs).getOrNull()

    private fun q(text: String): String = URLEncoder.encode(text, "UTF-8")

    /** 独步小说网：章节 id 递增，正文按 <p> 拼段落，分页一直跟到底。 */
    private object Dbxsd : Source {
        override val label = SOURCE_DBXSD
        private const val BASE = "https://www.dbxsd.com"

        override fun search(keyword: String): List<Hit> {
            val html = fetch("$BASE/plus/search.php?q=${q(keyword)}") ?: return emptyList()
            val out = LinkedHashMap<String, Hit>()
            Regex("""<a href="/book/([A-Za-z0-9_\-]+)/"[^>]*>《([^<]+)》</a>""").findAll(html).forEach { m ->
                val slug = m.groupValues[1]
                val title = cleanInline(m.groupValues[2])
                if (title.isNotBlank()) {
                    out.getOrPut(slug) {
                        Hit(title, "", "", "", label, "$BASE/book/$slug/")
                    }
                }
            }
            if (out.isEmpty()) {
                // 部分镜像把结果放在 /search.php，链接是相对路径
                Regex("""href="(/book/[A-Za-z0-9_\-]+/)"[^>]*>([^<]{2,40})<""").findAll(html).forEach { m ->
                    val path = m.groupValues[1]
                    val title = cleanInline(m.groupValues[2]).trim('《', '》')
                    if (title.isNotBlank()) {
                        out.getOrPut(path) { Hit(title, "", "", "", label, BASE + path) }
                    }
                }
            }
            return out.values.toList()
        }

        override fun chapters(bookUrl: String): List<Chapter> {
            val html = fetch(bookUrl) ?: return emptyList()
            val slug = bookUrl.trimEnd('/').substringAfterLast('/')
            val re = Regex("""<a href="/book/$slug/(\d+)\.html"[^>]*>([^<]{1,60})</a>""")
            val map = LinkedHashMap<String, Chapter>()
            re.findAll(html).forEach { m ->
                val title = cleanInline(m.groupValues[2])
                if (title.isNotBlank()) map[m.groupValues[1]] = Chapter(title, "$BASE/book/$slug/${m.groupValues[1]}.html")
            }
            return map.entries.sortedBy { it.key.toLongOrNull() ?: Long.MAX_VALUE }.map { it.value }
        }

        override fun content(chapterUrl: String): String {
            val base = chapterUrl.substringBeforeLast(".html")
            val sb = StringBuilder()
            for (page in 1..40) {
                val url = if (page == 1) "$base.html" else "${base}_$page.html"
                val html = fetch(url) ?: break
                val seg = html.substringAfter("id=\"cont-body\"", "")
                if (seg.isBlank()) break
                val text = Regex("<p[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
                    .findAll(seg.take(300_000))
                    .map { cleanInline(it.groupValues[1]) }
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
                if (text.isBlank()) break
                if (sb.isNotEmpty()) sb.append("\n")
                sb.append(text)
                if (!html.contains("\"${base.substringAfterLast('/')}_${page + 1}.html\"")) break
            }
            return cleanBody(sb.toString())
        }
    }

    /** 得奇小说：搜索结果自带封面/作者/简介；章节按 id 升序；正文在 #content 的 <p> 里。 */
    private object Deqi : Source {
        override val label = SOURCE_DEQI
        private const val BASE = "https://www.deqixiaoshuo.com"

        override fun search(keyword: String): List<Hit> {
            val html = fetch("$BASE/search/?searchkey=${q(keyword)}") ?: return emptyList()
            val out = LinkedHashMap<String, Hit>()
            val block = Regex("<dl>(.*?)</dl>", RegexOption.DOT_MATCHES_ALL)
            block.findAll(html).forEach { b ->
                val seg = b.groupValues[1]
                val link = Regex("""<h3><a[^>]+href="(/novel/\d+\.html)"[^>]*>([^<]+)</a>""").find(seg) ?: return@forEach
                val url = BASE + link.groupValues[1]
                val title = cleanInline(link.groupValues[2])
                val author = Regex("<span>([^<]{1,24})</span>").find(seg)?.groupValues?.get(1)?.let(::cleanInline).orEmpty()
                val cover = Regex("""data-original="([^"]+)"""").find(seg)?.groupValues?.get(1).orEmpty()
                val desc = Regex("<p>(.*?)</p>", RegexOption.DOT_MATCHES_ALL).find(seg)
                    ?.groupValues?.get(1)?.let(::cleanInline).orEmpty()
                if (title.isNotBlank()) {
                    out.getOrPut(url) { Hit(title, author, cover, desc, label, url) }
                }
            }
            if (out.isEmpty()) {
                Regex("""<a href="(/novel/\d+\.html)"[^>]*>([^<]{2,40})</a>""").findAll(html).forEach { m ->
                    val title = cleanInline(m.groupValues[2])
                    val url = BASE + m.groupValues[1]
                    if (title.isNotBlank()) out.getOrPut(url) { Hit(title, "", "", "", label, url) }
                }
            }
            return out.values.toList()
        }

        override fun chapters(bookUrl: String): List<Chapter> {
            val html = fetch(bookUrl) ?: return emptyList()
            val bookId = Regex("""/novel/(\d+)\.html""").find(bookUrl)?.groupValues?.get(1) ?: return emptyList()
            val re = Regex("""<a[^>]+href="(/novel/$bookId/(\d+)\.html)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
            val map = LinkedHashMap<String, Chapter>()
            re.findAll(html).forEach { m ->
                val title = cleanInline(m.groupValues[3])
                val id = m.groupValues[2]
                if (title.isNotBlank() && title != "开始阅读" && !title.startsWith("《")) {
                    map.getOrPut(id) { Chapter(title, BASE + m.groupValues[1]) }
                }
            }
            return map.entries.sortedBy { it.key.toLongOrNull() ?: Long.MAX_VALUE }.map { it.value }
        }

        override fun content(chapterUrl: String): String {
            val html = fetch(chapterUrl) ?: return ""
            val seg = html.substringAfter("id=\"content\"", "")
            if (seg.isBlank()) return ""
            // 从 #content 往后取，遇到页脚（版权/返回顶部）就截断，避免把导航混进正文
            val cut = listOf("Copyright", "返回顶部", "友情链接", "网站地图")
                .map { seg.indexOf(it) }
                .filter { it > 0 }
                .minOrNull() ?: seg.length
            val text = Regex("<p[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL)
                .findAll(seg.substring(0, cut).take(220_000))
                .map { cleanInline(it.groupValues[1]) }
                .filter { it.isNotBlank() }
                .joinToString("\n")
            return cleanBody(text)
        }
    }

    private val sources: List<Source> = listOf(Deqi, Dbxsd)

    // ------------------------------------------------------------------ 搜索

    private val ADS = Regex(
        "防.?采.?集|请记住本书|首发域名|最新网址|一秒记住|免费阅读|最新章节|本站网址|手机版阅读网址|" +
            "来读读小说|请收藏本站|支持作者|本书由|整理制作|如有侵权|请告知|QQ群|微信群|微信公众号|" +
            "扫码|小说网|文学网|章节错误|举报|返回目录|txt下载|手机用户请访问|百度搜索|" +
            "本章未完|点击下一页|请记住|收藏本站|掌阅|手机阅读|得奇网|温馨提示|首发|域名|" +
            "内容来源|广告|下载APP|关注公众号|【.*?】|\\[.*?\\]|（.*?未完.*?）",
    )

    /**
     * 多源并发搜索（借鉴 Legado：各书源独立成功/失败，互不影响）。
     * 同名书合并为一条并标注多源；书名完全命中的排前面，其次作者命中。
     */
    suspend fun search(
        keyword: String,
        enabledSources: Collection<String> = ALL_SOURCES,
        context: android.content.Context? = null,
    ): SearchResult = withContext(Dispatchers.IO) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return@withContext SearchResult(emptyList(), emptyList())

        // 内置源 + 全量 Legado 源（不做人工筛选，是否启用由用户在书源管理里决定）
        val builtIn = sources.filter { it.label in enabledSources }
        val legado = if (context != null) {
            SourceRepository.load(context)
                .filter { SourceRepository.isEnabled(context, it) && it.searchUrl.isNotBlank() }
                .sortedWith(compareBy<com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSource> { -it.weight }
                    .thenBy { it.order })
        } else emptyList()
        if (builtIn.isEmpty() && legado.isEmpty()) return@withContext SearchResult(emptyList(), emptyList())

        val gate = Semaphore(48)
        val deadline = System.currentTimeMillis() + 75_000L
        val jobs = builtIn.map { src ->
            async {
                gate.acquire()
                try {
                    val r = withTimeoutOrNull(20_000L) { runCatching { src.search(kw) } }
                    SearchOutcome(src.label, r?.getOrDefault(emptyList()).orEmpty(), r?.exceptionOrNull()?.message)
                } finally {
                    gate.release()
                }
            }
        } + legado.map { src ->
            async {
                gate.acquire()
                try {
                    val books = withTimeoutOrNull(20_000L) { BookSourceEngine.search(src, kw) }
                    val hits = books.orEmpty().map { b ->
                        Hit(b.name, b.author, b.cover, b.intro, src.name, b.url, sourceKey = src.key)
                    }
                    val error = if (books == null) "超时" else null
                    SearchOutcome(src.name, hits, error)
                } catch (t: Throwable) {
                    SearchOutcome(src.name, emptyList(), t.message)
                } finally {
                    gate.release()
                }
            }
        }

        val outcomes = ArrayList<SearchOutcome>()
        val pending = jobs.toMutableList()
        while (pending.isNotEmpty() && System.currentTimeMillis() < deadline) {
            val done = pending.filter { it.isCompleted }
            if (done.isEmpty()) {
                delay(60)
                continue
            }
            done.forEach { job ->
                runCatching { outcomes.add(job.getCompleted()) }
                pending.remove(job)
            }
        }
        pending.forEach { it.cancel() }

        // 同书名+作者合并：保留信息最全的一条，并记录命中的书源
        val best = LinkedHashMap<String, Hit>()
        outcomes.flatMap { it.hits }.forEach { hit ->
            val id = normalize(hit.title) + "|" + normalize(hit.author)
            val old = best[id]
            if (old == null) {
                best[id] = hit.copy(sources = hit.source)
            } else {
                best[id] = old.copy(
                    author = old.author.ifBlank { hit.author },
                    cover = old.cover.ifBlank { hit.cover },
                    desc = if (hit.desc.length > old.desc.length) hit.desc else old.desc,
                    sources = (old.sources + " / " + hit.source)
                        .split(" / ").filter { it.isNotBlank() }.distinct().joinToString(" / "),
                    sourceKey = old.sourceKey.ifBlank { hit.sourceKey },
                )
            }
        }

        val key = normalize(kw)
        val scored = best.values.map { hit ->
            val t = normalize(hit.title)
            val exact = if (t == key) 40 else if (t.contains(key)) 24 else 0
            val authorHit = if (normalize(hit.author).contains(key)) 12 else 0
            val prefix = if (t.startsWith(key)) 8 else 0
            val multi = if (hit.sources.contains(" / ")) 6 else 0
            hit to (exact + authorHit + prefix + multi + if (hit.desc.isNotBlank()) 2 else 0)
        }.sortedByDescending { it.second }
        SearchResult(scored.map { it.first }, outcomes)
    }

    private fun legadoSource(context: Context?, hit: Hit) =
        if (context != null && hit.sourceKey.isNotBlank()) {
            SourceRepository.load(context).firstOrNull { it.key == hit.sourceKey }
        } else null

    fun chapters(hit: Hit, context: Context? = null): List<Chapter> {
        legadoSource(context, hit)?.let { src ->
            return runCatching {
                BookSourceEngine.bookInfo(src, hit.url, hit.title).chapters
                    .map { Chapter(it.name, it.url) }
            }.getOrDefault(emptyList())
        }
        return runCatching {
            when (hit.source) {
                Deqi.label -> Deqi.chapters(hit.url)
                else -> Dbxsd.chapters(hit.url)
            }
        }.getOrDefault(emptyList())
    }

    // ------------------------------------------------------------------ 正文缓存 / 预取

    /** 最近章节的 LRU 内存缓存；磁盘缓存用于断网续读，上限 300 章。 */
    private val memory = object : LinkedHashMap<String, String>(160, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 120
    }

    private fun diskFile(context: Context, chapter: Chapter): File =
        File(File(context.filesDir, "novel_cache").apply { mkdirs() }, "${chapter.url.hashCode()}.txt")

    private fun trimDisk(context: Context) {
        runCatching {
            val dir = File(context.filesDir, "novel_cache")
            val files = dir.listFiles()?.sortedBy { it.lastModified() }.orEmpty()
            if (files.size > 300) files.take(files.size - 300).forEach { it.delete() }
        }
    }

    /** 取正文：内存 → 磁盘 → 书源；成功后同时写入两级缓存。 */
    fun content(context: Context, hit: Hit, chapter: Chapter): String {
        memory[chapter.url]?.let { return it }
        val file = diskFile(context, chapter)
        if (file.exists()) {
            val cached = runCatching { file.readText() }.getOrNull()
            if (!cached.isNullOrBlank()) {
                memory[chapter.url] = cached
                return cached
            }
        }
        val loaded = runCatching {
            val src = legadoSource(context, hit)
            if (src != null) BookSourceEngine.content(src, chapter.url, chapter.title)
            else when (hit.source) {
                Deqi.label -> Deqi.content(chapter.url)
                else -> Dbxsd.content(chapter.url)
            }
        }.getOrDefault("")
        if (loaded.isNotBlank()) {
            memory[chapter.url] = loaded
            runCatching { file.writeText(loaded) }
            trimDisk(context)
        }
        return loaded
    }

    /** Legado 风格的相邻章节预取：翻章前正文已在缓存里，不必等待网络。 */
    fun prefetch(context: Context, hit: Hit, chapters: List<Chapter>, index: Int) {
        listOf(index + 1, index - 1).forEach { i ->
            if (i in chapters.indices && !memory.containsKey(chapters[i].url)) {
                runCatching { content(context, hit, chapters[i]) }
            }
        }
    }

    // ------------------------------------------------------------------ 缓存

    private const val PREFS = "novel_v2"
    private const val KEY_CACHE = "search_cache"

    /** 空结果只缓存 10 分钟，避免书源临时故障让用户一直看到旧结果。 */
    fun cachedSearch(context: Context, keyword: String): List<Hit>? {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val raw = prefs.getString(KEY_CACHE, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val obj = root.optJSONObject(normalize(keyword)) ?: return null
            val age = System.currentTimeMillis() - obj.optLong("at")
            val ttl = if (obj.optBoolean("empty")) 10 * 60_000L else 24 * 3600_000L
            if (age > ttl) return null
            val arr = obj.optJSONArray("items") ?: return null
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::hitFrom) }
        }.getOrNull()
    }

    fun saveSearch(context: Context, keyword: String, hits: List<Hit>) {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val root = runCatching { JSONObject(prefs.getString(KEY_CACHE, null) ?: "{}") }.getOrDefault(JSONObject())
        val obj = JSONObject().put("at", System.currentTimeMillis()).put("empty", hits.isEmpty())
        val arr = JSONArray()
        hits.take(40).forEach { arr.put(hitJson(it)) }
        obj.put("items", arr)
        root.put(normalize(keyword), obj)
        prefs.edit().putString(KEY_CACHE, root.toString()).apply()
    }

    private fun hitJson(h: Hit) = JSONObject()
        .put("t", h.title).put("a", h.author).put("c", h.cover)
        .put("d", h.desc).put("s", h.source).put("u", h.url).put("x", h.sources)
        .put("k", h.sourceKey)

    private fun hitFrom(o: JSONObject) = Hit(
        o.optString("t"), o.optString("a"), o.optString("c"),
        o.optString("d"), o.optString("s"), o.optString("u"), o.optString("x"),
        o.optString("k"),
    )

    // ------------------------------------------------------------------ 文本处理

    private fun normalize(s: String): String =
        s.lowercase()
            .replace(Regex("[\\s\\p{Punct}《》“”‘’·、，。：；！？（）【】]"), "")

    fun cleanInline(raw: String): String =
        raw.replace(Regex("(?is)<script.*?</script>"), "")
            .replace(Regex("(?is)<style.*?</style>"), "")
            .replace(Regex("(?s)<!--.*?-->"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</p\\s*>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("﻿", "")
            .replace("&ldquo;", "“").replace("&rdquo;", "”")
            .replace("&lsquo;", "‘").replace("&rsquo;", "’")
            .replace("&hellip;", "…").replace("&mdash;", "—").replace("&ndash;", "–")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
            .replace(Regex("&#(\\d{2,6});")) { m ->
                runCatching { String(Character.toChars(m.groupValues[1].toInt())) }.getOrDefault("")
            }
            .replace('\u00a0', ' ')
            .trim()

    /** 行级清洗：去掉广告行、导航行、超短噪声，段落之间留一个空行。 */
    fun cleanBody(raw: String): String {
        if (raw.isBlank()) return ""
        val lines = raw.replace("\r", "")
            .split("\n")
            .map { it.replace(Regex("[ \\t\\u3000]+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .filterNot { it.length <= 2 }
            .filterNot { ADS.containsMatchIn(it) && it.length < 90 }
            .filterNot { it.startsWith("http") || it.matches(Regex("[0-9\\s\\-—=*·.。]{1,12}")) }
        val sb = StringBuilder()
        lines.forEach { line ->
            if (sb.isNotEmpty()) sb.append("\n\n")
            sb.append(line)
        }
        return sb.toString().trim()
    }
}
