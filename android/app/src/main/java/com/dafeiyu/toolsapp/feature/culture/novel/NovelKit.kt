package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSourceEngine
import com.dafeiyu.toolsapp.feature.culture.novel.legado.source.SourceRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 小说引擎 —— 统一走内嵌的 Legado 书源（全量 3895 个）与规则引擎：
 * 多源并发搜索、5 级相关性排序、同名合并、章节表、正文抓取与广告清洗，外加搜索缓存。
 * 书源的启用/禁用由「书源管理」页控制，不再为个别站点写死解析代码。
 */
object NovelKit {

    const val TITLE = "小说"
    const val SUBTITLE = "多源搜索 · 热门推荐 · 在线阅读"
    const val SEARCH_HINT = "搜索书名 / 作者"
    const val EMPTY = "没有找到这本书，换个关键词试试"
    const val CONNECT_FAIL = "书源连接失败，稍后重试"
    const val LOAD_FAIL = "本章加载失败，试试下一章"

    /** 首页「热门推荐」的书，点书名直接按书名搜。coverAsset 为随包内置的封面文件名。 */
    data class HotBook(
        val title: String,
        val author: String,
        val genre: String,
        val coverAsset: String = "",
    )

    val HOT: List<HotBook> = listOf(
        HotBook("斗罗大陆", "唐家三少", "玄幻", "douluodalu.webp"),
        HotBook("斗破苍穹", "天蚕土豆", "玄幻", "doupoqiongcang.webp"),
        HotBook("诡秘之主", "爱潜水的乌贼", "奇幻", "guimizhizhu.webp"),
        HotBook("遮天", "辰东", "仙侠", "zhetian.webp"),
        HotBook("凡人修仙传", "忘语", "仙侠", "fanrenxiuxianzhuan.webp"),
        HotBook("雪中悍刀行", "烽火戏诸侯", "武侠", "xuezhonghandaoxing.webp"),
        HotBook("剑来", "烽火戏诸侯", "仙侠", "jianlai.webp"),
        HotBook("庆余年", "猫腻", "架空", "qingyunian.webp"),
        HotBook("间客", "猫腻", "科幻", "jianke.webp"),
        HotBook("将夜", "猫腻", "玄幻", "jiangye.webp"),
        HotBook("全职高手", "蝴蝶蓝", "电竞", "quanzhigaoShou.webp"),
        HotBook("盗墓笔记", "南派三叔", "悬疑", "daomubiji.webp"),
        HotBook("鬼吹灯", "天下霸唱", "悬疑", "guichuideng.webp"),
        HotBook("三体", "刘慈欣", "科幻", "santi.webp"),
        HotBook("悟空传", "今何在", "仙侠", "wukongzhuan.webp"),
        HotBook("宠魅", "风凌天下", "玄幻", "chongmei.webp"),
        HotBook("大主宰", "天蚕土豆", "玄幻", "dazhuzai.webp"),
        HotBook("完美世界", "辰东", "玄幻", "wanmeishijie.webp"),
        HotBook("神墓", "辰东", "玄幻", "shenmu.webp"),
        HotBook("梦里花落知多少", "郭敬明", "青春", "menghualuozhiduoshao.jpg"),
    )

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
        /** 搜索结果携带的书源扩展字段（如 kind/resourceID）。
         *  Legado 的详情/目录规则常用 {{book.kind}} 拼 URL，必须透传，否则目录为空。 */
        val extra: Map<String, String> = emptyMap(),
        /** 分类标签，对应 legado SearchBook.kind，用于结果卡片标签与相关性排序。 */
        val kind: String = "",
        /** 最新章节，对应 legado SearchBook.latestChapterTitle。 */
        val lastChapter: String = "",
        /** 书源媒体类型：0=文本小说，1=有声书，4=短剧/视频。 */
        val mediaType: Int = 0,
    )

    /** 搜索页的类型切换：小说 / 听书 / 短剧。 */
    enum class MediaTab(val type: Int, val label: String, val hint: String) {
        NOVEL(0, "小说", "搜索书名 / 作者"),
        AUDIO(1, "听书", "搜索有声书 / 播音"),
        VIDEO(4, "短剧", "搜索短剧 / 影视"),
    }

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

    // ------------------------------------------------------------------ 搜索

    /** 混进书源列表的非小说类来源（图片/视频/漫画/听书等），搜索结果不作为小说展示。 */
    private val JUNK_SOURCE = Regex("百度图片|百度视频|百度百科|百度知道|百度贴吧|豆瓣|知乎|微博|漫画|听书|壁纸|图片|视频|音乐|游戏")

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
        context: android.content.Context? = null,
        mediaType: Int = 0,
    ): SearchResult = withContext(Dispatchers.IO) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return@withContext SearchResult(emptyList(), emptyList())

        // 全部走内嵌 Legado 书源（不做人工筛选，是否启用由用户在书源管理里决定）
        val legado = if (context != null) {
            SourceRepository.load(context)
                .filter {
                    it.mediaKind == mediaType && SourceRepository.isEnabled(context, it) &&
                        it.searchUrl.isNotBlank() &&
                        (mediaType != 0 || !JUNK_SOURCE.containsMatchIn(it.name))
                }
                .sortedWith(compareBy<com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSource> { -it.weight }
                    .thenBy { it.order })
        } else emptyList()
        if (legado.isEmpty()) return@withContext SearchResult(emptyList(), emptyList())

        val gate = Semaphore(48)
        val deadline = System.currentTimeMillis() + 75_000L
        val jobs = legado.map { src ->
            async {
                gate.acquire()
                try {
                    val books = withTimeoutOrNull(20_000L) { BookSourceEngine.search(src, kw) }
                    val hits = books.orEmpty().map { b ->
                        Hit(b.name, cleanAuthor(b.author), b.cover, b.intro, src.name, b.url, sourceKey = src.key, extra = b.extra, kind = b.kind, lastChapter = b.lastChapter, mediaType = src.mediaKind)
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

        SearchResult(rankResults(outcomes, kw), outcomes)
    }

    /**
     * 流式搜索：移植 legado SearchModel 的机制——每个书源独立超时（30 秒），
     * 谁先返回就先把结果回调给 UI（onBatch），不必等全部书源完成。
     * 排序采用 legado 的 5 级相关性分组，每次回调都给出当前最优顺序。
     *
     * @param onBatch 每批结果到达时回调，参数是当前完整有序列表与当时的来源状态
     * @param onDone 全部完成/超时后回调（hits, outcomes）
     */
    suspend fun searchStreaming(
        keyword: String,
        context: android.content.Context? = null,
        mediaType: Int = 0,
        onBatch: (List<Hit>, List<SearchOutcome>) -> Unit,
        onDone: (List<Hit>, List<SearchOutcome>) -> Unit,
    ): Unit = withContext(Dispatchers.IO) {
        val kw = keyword.trim()
        if (kw.isEmpty()) { onDone(emptyList(), emptyList()); return@withContext }

        val legado = if (context != null) {
            SourceRepository.load(context)
                .filter {
                    it.mediaKind == mediaType && SourceRepository.isEnabled(context, it) &&
                        it.searchUrl.isNotBlank() &&
                        (mediaType != 0 || !JUNK_SOURCE.containsMatchIn(it.name))
                }
                .sortedWith(compareBy<com.dafeiyu.toolsapp.feature.culture.novel.legado.source.BookSource> { -it.weight }
                    .thenBy { it.order })
        } else emptyList()
        if (legado.isEmpty()) { onDone(emptyList(), emptyList()); return@withContext }

        val gate = Semaphore(48)
        val jobs = legado.map { src ->
            async {
                gate.acquire()
                try {
                    val books = withTimeoutOrNull(30_000L) { BookSourceEngine.search(src, kw) }
                    val hits = books.orEmpty().map { b ->
                        Hit(b.name, cleanAuthor(b.author), b.cover, b.intro, src.name, b.url, sourceKey = src.key, extra = b.extra, kind = b.kind, lastChapter = b.lastChapter, mediaType = src.mediaKind)
                    }
                    SearchOutcome(src.name, hits, if (books == null) "超时" else null)
                } catch (t: Throwable) {
                    SearchOutcome(src.name, emptyList(), t.message)
                } finally { gate.release() }
            }
        }

        // 流式收集：每完成一个书源就合并、5 级排序并回调，结果"来一个显示一个"
        val outcomes = ArrayList<SearchOutcome>()
        val pending = jobs.toMutableList()
        val deadline = System.currentTimeMillis() + 90_000L
        while (pending.isNotEmpty() && System.currentTimeMillis() < deadline) {
            val done = pending.filter { it.isCompleted }
            if (done.isEmpty()) { delay(60); continue }
            done.forEach { job ->
                runCatching {
                    val o = job.getCompleted()
                    outcomes.add(o)
                    if (o.hits.isNotEmpty()) {
                        val merged = rankResults(outcomes, kw)
                        onBatch(merged, outcomes.toList())
                    }
                }
                pending.remove(job)
            }
        }
        pending.forEach { it.cancel() }
        val finalHits = rankResults(outcomes, kw)
        onBatch(finalHits, outcomes.toList())
        onDone(finalHits, outcomes)
    }

    // 书源常把「(完本)」「精校版」塞进书名，合并时先剥掉，避免同一本书被拆成多行。
    private val TITLE_SUFFIX = Regex("(完本|完结|全集|全本|精校版|精校|txt|全文|已完结|最新章节)$")
    private val UNKNOWN_AUTHORS = setOf("佚名", "未知", "不详", "暂无", "unknown", "admin")

    private fun titleKey(title: String): String = normalize(title).replace(TITLE_SUFFIX, "")

    /** 书源常把「作者：忘语」甚至「作者：作者：忘语」塞进 author，先剥掉这些前缀。 */
    fun cleanAuthor(raw: String): String {
        var a = raw.trim()
        repeat(3) {
            a = a.replace(Regex("^(作者|author|by)\\s*[:：]?\\s*", RegexOption.IGNORE_CASE), "")
        }
        return a.trim()
    }

    private fun authorKey(author: String): String {
        val a = normalize(cleanAuthor(author))
        return if (a.isEmpty() || a in UNKNOWN_AUTHORS) "" else a
    }

    /** 同一本书：书名归一后相同，且作者相同（或任一侧是「佚名」等未知作者）。 */
    fun sameBook(a: Hit, b: Hit): Boolean {
        if (titleKey(a.title) != titleKey(b.title)) return false
        val a1 = authorKey(a.author)
        val a2 = authorKey(b.author)
        return a1.isEmpty() || a2.isEmpty() || a1 == a2
    }

    /** 列表稳定 key：合并书源时不会因信息补全而重建行、导致滚动位置跳动。 */
    fun hitKey(hit: Hit): String = titleKey(hit.title) + "|" + authorKey(hit.author)

    /**
     * legado SearchModel.mergeItems 的核心：同名同作者只保留一条，后续书源命中只往
     * origins 里追加来源，UI 右侧的来源数随之增加，列表行数不变。
     */
    private fun mediaSourcePriority(source: String): Int = when {
        source.contains("听友FM", true) -> 0
        source.contains("番茄短剧", true) -> 0
        source.contains("80s", true) -> 1
        source.contains("懒人听书", true) -> 2
        source.contains("喜马拉雅", true) -> 3
        source.contains("墨阁", true) -> 5
        else -> 4
    }

    private fun mergeSameBooks(hits: List<Hit>): List<Hit> {
        val byTitle = LinkedHashMap<String, MutableList<Hit>>()
        val hasMedia = hits.any { it.mediaType != 0 }
        hitList@ for (h in hits) {
            byTitle.getOrPut(titleKey(h.title)) { ArrayList() }.add(h)
        }
        val merged = ArrayList<Hit>()
        byTitle.values.forEach { group0 ->
            // 听书/短剧同名结果优先保留真正可播放的适配源，避免合并后落到需要登录的源
            val group = if (hasMedia) group0.sortedBy { mediaSourcePriority(it.source) } else group0
            // 同一书名下，「佚名」与真实作者视为同一本；两个不同真实作者则分成两本。
            val buckets = LinkedHashMap<String, MutableList<Hit>>()
            group.forEach { h ->
                val a = authorKey(h.author)
                val existing = buckets.keys.firstOrNull { it == a }
                    ?: if (a.isEmpty()) null else buckets.keys.firstOrNull { it.isEmpty() }
                buckets.getOrPut(existing ?: a) { ArrayList() }.add(h)
            }
            buckets.values.forEach { bucket ->
                val first = bucket.first()
                var best = first.copy(sources = first.source)
                bucket.drop(1).forEach { h ->
                    best = best.copy(
                        author = best.author.takeIf { authorKey(it).isNotEmpty() } ?: h.author,
                        cover = best.cover.ifBlank { h.cover },
                        desc = if (h.desc.length > best.desc.length) h.desc else best.desc,
                        sources = (best.sources + " / " + h.source)
                            .split(" / ").filter { it.isNotBlank() }.distinct().joinToString(" / "),
                        sourceKey = best.sourceKey.ifBlank { h.sourceKey },
                        kind = best.kind.ifBlank { h.kind },
                        lastChapter = best.lastChapter.ifBlank { h.lastChapter },
                        extra = if (best.extra.isEmpty()) h.extra else best.extra,
                        mediaType = if (best.mediaType != 0) best.mediaType else h.mediaType,
                    )
                }
                merged.add(best)
            }
        }
        return merged
    }

    /**
     * legado 式 4 级相关性分组（与 SearchModel.mergeItems 一致）：
     * 1. 书名 == 关键词 或 作者 == 关键词
     * 2. 分类含关键词
     * 3. 书名/作者含关键词
     * 4. 其他（非精确模式才保留）
     * 组内按命中书源数降序（多源优先）。
     */
    private fun rankResults(outcomes: List<SearchOutcome>, keyword: String): List<Hit> {
        val key = normalize(keyword)
        val ranked = mergeSameBooks(outcomes.flatMap { it.hits })
        fun tier(h: Hit): Int {
            val t = normalize(h.title)
            val a = normalize(h.author)
            val k = normalize(h.kind)
            return when {
                t == key || a == key -> 0
                k.isNotBlank() && k.contains(key) -> 1
                t.contains(key) || a.contains(key) -> 2
                else -> 3
            }
        }
        val isMedia = ranked.any { it.mediaType != 0 }
        return ranked.sortedWith(
            compareBy<Hit> { if (isMedia) mediaSourcePriority(it.source) else 0 }
                .thenBy { tier(it) }
                .thenByDescending { it.sources.count { c -> c == '/' } + 1 }
                .thenByDescending { it.desc.length }
        )
    }

    private fun legadoSource(context: Context?, hit: Hit) =
        if (context != null && hit.sourceKey.isNotBlank()) {
            SourceRepository.load(context).firstOrNull { it.key == hit.sourceKey }
        } else null

    fun chapters(hit: Hit, context: Context? = null): List<Chapter> {
        val src = legadoSource(context, hit) ?: run {
            return emptyList()
        }
        return runCatching {
            BookSourceEngine.bookInfo(src, hit.url, hit.title, hit.extra).chapters
                .map { Chapter(it.name, it.url) }
        }.getOrElse {
            emptyList()
        }
    }

    /**
     * 在命中书所属的单个书源里重新搜一次书名，取回同一本书的完整 Hit（含 extra/kind）。
     * 历史/书架里保存的条目缺少这些扩展字段时，部分书源的目录规则会拼不出 URL，用它可以补齐。
     */
    suspend fun refineHit(hit: Hit, context: Context): Hit? = withContext(Dispatchers.IO) {
        val src = legadoSource(context, hit) ?: return@withContext null
        val books = withTimeoutOrNull(15_000L) {
            runCatching { BookSourceEngine.search(src, hit.title) }.getOrNull()
        } ?: return@withContext null
        val key = normalize(hit.title)
        val b = books.firstOrNull { it.url == hit.url }
            ?: books.firstOrNull { normalize(it.name) == key }
            ?: return@withContext null
        Hit(
            b.name, cleanAuthor(b.author), b.cover, b.intro, src.name, b.url,
            sourceKey = src.key, extra = b.extra, kind = b.kind, lastChapter = b.lastChapter,
            mediaType = src.mediaKind,
        )
    }

    /**
     * 限时收集多源搜索的原始命中（每个书源自己的 Hit，不合并）。
     * 与 search() 不同：不等全部书源结束，超时即返回已到达的结果，用于换源列表/补齐字段。
     */
    suspend fun searchHitsTimed(
        keyword: String,
        context: Context,
        timeoutMs: Long = 12_000L,
        mediaType: Int = 0,
    ): List<Hit> = withContext(Dispatchers.IO) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return@withContext emptyList()
        val collected = LinkedHashMap<String, Hit>()
        val lock = Any()
        // 搜索放到独立作用域：书源解析是阻塞网络调用，取消也要等 IO 返回；
        // 放在当前协程里会让换源面板被卡住几十秒，这里到点直接取已到达的结果返回。
        val searchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val job = searchScope.launch {
            runCatching {
                searchStreaming(
                    keyword = kw,
                    context = context,
                    mediaType = mediaType,
                    onBatch = { _, outcomes ->
                        synchronized(lock) {
                            outcomes.forEach { o ->
                                o.hits.forEach { h ->
                                    collected.putIfAbsent(h.sourceKey + "\u0000" + h.url, h)
                                }
                            }
                        }
                    },
                    onDone = { _, _ -> },
                )
            }
        }
        val deadline = System.currentTimeMillis() + timeoutMs
        while (job.isActive && System.currentTimeMillis() < deadline) delay(80)
        job.cancel()
        synchronized(lock) { collected.values.toList() }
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
            val src = legadoSource(context, hit) ?: return@runCatching ""
            BookSourceEngine.content(src, chapter.url, chapter.title)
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

    /** 取音频/短剧章节的真实媒体地址（解析 ruleContent / sourceRegex / 直链）。 */
    fun resolveMedia(hit: Hit, chapter: Chapter, context: Context): com.dafeiyu.toolsapp.feature.culture.novel.legado.source.MediaPlay {
        val src = legadoSource(context, hit) ?: return com.dafeiyu.toolsapp.feature.culture.novel.legado.source.MediaPlay("")
        return runCatching {
            BookSourceEngine.mediaUrl(
                source = src,
                chapterUrl = chapter.url,
                chapterTitle = chapter.title,
                bookUrl = hit.url,
                extra = hit.extra,
            )
        }.getOrElse { com.dafeiyu.toolsapp.feature.culture.novel.legado.source.MediaPlay("") }
    }

    private fun cacheKey(keyword: String, mediaType: Int): String =
        if (mediaType == 0) normalize(keyword) else normalize(keyword) + "@" + mediaType

    /** 空结果只缓存 10 分钟，避免书源临时故障让用户一直看到旧结果。 */
    fun cachedSearch(context: Context, keyword: String, mediaType: Int = 0): List<Hit>? {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val raw = prefs.getString(KEY_CACHE, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val obj = root.optJSONObject(cacheKey(keyword, mediaType)) ?: return null
            val age = System.currentTimeMillis() - obj.optLong("at")
            val ttl = if (obj.optBoolean("empty")) 10 * 60_000L else 24 * 3600_000L
            if (age > ttl) return null
            val arr = obj.optJSONArray("items") ?: return null
            val hits = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::hitFrom) }
            // 旧版本缓存里可能存着未合并的同书记录，读取时再合并一次，保证列表 key 唯一。
            mergeSameBooks(hits)
        }.getOrNull()
    }

    fun saveSearch(context: Context, keyword: String, hits: List<Hit>, mediaType: Int = 0) {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val root = runCatching { JSONObject(prefs.getString(KEY_CACHE, null) ?: "{}") }.getOrDefault(JSONObject())
        val obj = JSONObject().put("at", System.currentTimeMillis()).put("empty", hits.isEmpty())
        val arr = JSONArray()
        hits.take(40).forEach { arr.put(hitJson(it)) }
        obj.put("items", arr)
        root.put(cacheKey(keyword, mediaType), obj)
        prefs.edit().putString(KEY_CACHE, root.toString()).apply()
    }

    private fun hitJson(h: Hit) = JSONObject()
        .put("t", h.title).put("a", h.author).put("c", h.cover)
        .put("d", h.desc).put("s", h.source).put("u", h.url).put("x", h.sources)
        .put("k", h.sourceKey).put("g", h.kind).put("l", h.lastChapter)
        .put("mt", h.mediaType)
        .put("e", JSONObject().apply { h.extra.forEach { (k, v) -> put(k, v) } })

    private fun hitFrom(o: JSONObject): Hit {
        val extra = LinkedHashMap<String, String>()
        o.optJSONObject("e")?.let { e ->
            e.keys().forEach { k -> extra[k] = e.optString(k) }
        }
        return Hit(
            title = o.optString("t"), author = cleanAuthor(o.optString("a")), cover = o.optString("c"),
            desc = o.optString("d"), source = o.optString("s"), url = o.optString("u"),
            sources = o.optString("x"), sourceKey = o.optString("k"), extra = extra,
            kind = o.optString("g"), lastChapter = o.optString("l"),
            mediaType = o.optInt("mt", 0),
        )
    }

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
