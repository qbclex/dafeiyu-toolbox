package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 书架 / 阅读历史 / 下载记录 / 阅读器偏好，全部落本机 prefs。 */
object NovelStore {

    private const val PREFS = "novel_v2"
    private const val KEY_SHELF = "shelf"
    private const val KEY_HISTORY = "history"
    private const val KEY_DOWNLOAD = "downloads"
    private const val KEY_RANK = "rank_hot_v1"
    private const val KEY_RANK_AT = "rank_hot_at"
    private const val KEY_RECENT = "recent_search"

    data class Saved(
        val title: String,
        val author: String,
        val source: String,
        val url: String,
        val cover: String,
        val chapterIndex: Int = 0,
        val chapterTitle: String = "",
        val updatedAt: Long = 0L,
        /** 章内页码，重进书时恢复到同一页。 */
        val page: Int = 0,
        /** 书源唯一标识（bookSourceUrl），用于书架/历史继续按原源解析。 */
        val sourceKey: String = "",
        /** 分类标签（book.kind），部分书源目录/正文规则需要它拼 URL。 */
        val kind: String = "",
        /** 书源搜索/详情返回的扩展字段，缺少它重新打开书时可能取不到目录。 */
        val extra: Map<String, String> = emptyMap(),
    )

    data class Download(
        val title: String,
        val source: String,
        val url: String,
        val path: String,
        val done: Int = 0,
        val total: Int = 0,
        val at: Long = 0L,
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, 0)

    // ---------------------------------------------------------------- 书架

    fun shelf(context: Context): List<Saved> = readSaved(context, KEY_SHELF)

    fun history(context: Context): List<Saved> = readSaved(context, KEY_HISTORY)

    fun isOnShelf(context: Context, url: String): Boolean = shelf(context).any { it.url == url }

    fun addShelf(context: Context, book: Saved) {
        val list = shelf(context).filterNot { it.url == book.url }
        writeSaved(context, KEY_SHELF, listOf(book) + list)
    }

    fun removeShelf(context: Context, url: String) {
        writeSaved(context, KEY_SHELF, shelf(context).filterNot { it.url == url })
    }

    /** 记住读到哪：同时更新书架条目与阅读历史。 */
    fun markRead(context: Context, book: Saved) {
        val now = System.currentTimeMillis()
        val entry = book.copy(updatedAt = now)
        val hist = history(context).filterNot { it.url == entry.url }
        writeSaved(context, KEY_HISTORY, (listOf(entry) + hist).take(60))
        val shelf = shelf(context)
        if (shelf.any { it.url == entry.url }) {
            writeSaved(context, KEY_SHELF, shelf.map { if (it.url == entry.url) entry else it })
        }
    }

    fun removeHistory(context: Context, url: String) {
        writeSaved(context, KEY_HISTORY, history(context).filterNot { it.url == url })
    }

    /** 补齐书源扩展字段（kind/extra），避免从历史/书架重进书时目录取不到。 */
    fun updateMeta(context: Context, url: String, kind: String, extra: Map<String, String>) {
        if (kind.isBlank() && extra.isEmpty()) return
        fun patch(list: List<Saved>) = list.map {
            if (it.url == url) {
                it.copy(
                    kind = kind.ifBlank { it.kind },
                    extra = if (extra.isNotEmpty()) extra else it.extra,
                )
            } else it
        }
        val hist = history(context)
        if (hist.any { it.url == url }) writeSaved(context, KEY_HISTORY, patch(hist))
        val shelf = shelf(context)
        if (shelf.any { it.url == url }) writeSaved(context, KEY_SHELF, patch(shelf))
    }

    fun clearHistory(context: Context) = writeSaved(context, KEY_HISTORY, emptyList())

    // ---------------------------------------------------------------- 搜索历史 / 书源开关

    fun recentSearches(context: Context): List<String> = runCatching {
        val raw = prefs(context).getString(KEY_RECENT, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it, null) }
    }.getOrDefault(emptyList())

    fun addRecentSearch(context: Context, keyword: String) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return
        val list = (listOf(kw) + recentSearches(context).filterNot { it == kw }).take(12)
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_RECENT, arr.toString()).apply()
    }

    fun clearRecentSearches(context: Context) =
        prefs(context).edit().remove(KEY_RECENT).apply()

    // ---------------------------------------------------------------- 下载

    fun downloads(context: Context): List<Download> = runCatching {
        val raw = prefs(context).getString(KEY_DOWNLOAD, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let {
                Download(
                    it.optString("t"), it.optString("s"), it.optString("u"),
                    it.optString("p"), it.optInt("done"), it.optInt("total"), it.optLong("at"),
                )
            }
        }
    }.getOrDefault(emptyList())

    fun putDownload(context: Context, item: Download) {
        val list = downloads(context).filterNot { it.url == item.url }
        val arr = JSONArray()
        (listOf(item) + list).take(50).forEach { d ->
            arr.put(
                JSONObject().put("t", d.title).put("s", d.source).put("u", d.url)
                    .put("p", d.path).put("done", d.done).put("total", d.total).put("at", d.at),
            )
        }
        prefs(context).edit().putString(KEY_DOWNLOAD, arr.toString()).apply()
    }

    fun removeDownload(context: Context, url: String) {
        val arr = JSONArray()
        downloads(context).filterNot { it.url == url }.forEach { d ->
            arr.put(
                JSONObject().put("t", d.title).put("s", d.source).put("u", d.url)
                    .put("p", d.path).put("done", d.done).put("total", d.total).put("at", d.at),
            )
        }
        prefs(context).edit().putString(KEY_DOWNLOAD, arr.toString()).apply()
    }

    // ---------------------------------------------------------------- 首页热榜缓存

    fun rank(context: Context): List<NovelHotListKit.Book> = runCatching {
        val raw = prefs(context).getString(KEY_RANK, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let {
                NovelHotListKit.Book(
                    title = it.optString("t"),
                    author = it.optString("a"),
                    description = it.optString("d"),
                    icon = it.optString("i"),
                    url = it.optString("u"),
                    status = it.optString("st"),
                    score = it.optString("sc"),
                    tag = it.optString("tg"),
                    tagLabel = it.optString("tl"),
                    hotLabel = it.optString("hl"),
                    hhHot = it.optString("hh"),
                )
            }
        }
    }.getOrDefault(emptyList())

    fun rankSavedAt(context: Context): Long = prefs(context).getLong(KEY_RANK_AT, 0L)

    fun saveRank(context: Context, books: List<NovelHotListKit.Book>) {
        val arr = JSONArray()
        books.take(20).forEach { b ->
            arr.put(
                JSONObject().put("t", b.title).put("a", b.author).put("d", b.description)
                    .put("i", b.icon).put("u", b.url).put("st", b.status)
                    .put("sc", b.score).put("tg", b.tag).put("tl", b.tagLabel)
                    .put("hl", b.hotLabel).put("hh", b.hhHot),
            )
        }
        prefs(context).edit()
            .putString(KEY_RANK, arr.toString())
            .putLong(KEY_RANK_AT, System.currentTimeMillis())
            .apply()
    }

    // ---------------------------------------------------------------- 阅读器

    fun fontIndex(context: Context): Int = prefs(context).getInt("reader_font", 0)
    fun setFontIndex(context: Context, v: Int) = prefs(context).edit().putInt("reader_font", v).apply()

    // 默认「无纹理」：正文页面干净，不叠竹影/水山，阅读更专注；用户可在设置里自选纹理
    fun backgroundIndex(context: Context): Int = prefs(context).getInt("reader_bg", 0)
    fun setBackgroundIndex(context: Context, v: Int) = prefs(context).edit().putInt("reader_bg", v).apply()

    fun brightness(context: Context): Float = prefs(context).getFloat("reader_brightness", 0.82f)
    fun setBrightness(context: Context, v: Float) =
        prefs(context).edit().putFloat("reader_brightness", v.coerceIn(0.15f, 1f)).apply()

    fun oneHand(context: Context): Boolean = prefs(context).getBoolean("reader_one_hand", false)
    fun setOneHand(context: Context, v: Boolean) = prefs(context).edit().putBoolean("reader_one_hand", v).apply()

    fun showProgress(context: Context): Boolean = prefs(context).getBoolean("reader_show_progress", true)
    fun setShowProgress(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean("reader_show_progress", v).apply()

    fun fontSize(context: Context): Int = prefs(context).getInt("reader_size", 24)
    fun setFontSize(context: Context, v: Int) =
        prefs(context).edit().putInt("reader_size", v.coerceIn(13, 32)).apply()

    fun paper(context: Context): Int = prefs(context).getInt("reader_paper", 0)
    fun setPaper(context: Context, v: Int) = prefs(context).edit().putInt("reader_paper", v).apply()

    fun turnMode(context: Context): Int = prefs(context).getInt("reader_turn", 0)
    fun setTurnMode(context: Context, v: Int) = prefs(context).edit().putInt("reader_turn", v).apply()

    fun lineSpacing(context: Context): Float = prefs(context).getFloat("reader_line", 1.75f)
    fun setLineSpacing(context: Context, v: Float) =
        prefs(context).edit().putFloat("reader_line", v.coerceIn(1.2f, 2.6f)).apply()

    fun paraSpacing(context: Context): Float = prefs(context).getFloat("reader_para", 0.9f)
    fun setParaSpacing(context: Context, v: Float) =
        prefs(context).edit().putFloat("reader_para", v.coerceIn(0f, 2.2f)).apply()

    fun eyeCare(context: Context): Boolean = prefs(context).getBoolean("reader_eye", false)
    fun setEyeCare(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean("reader_eye", v).apply()

    fun night(context: Context): Boolean = prefs(context).getBoolean("reader_night", false)
    fun setNight(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean("reader_night", v).apply()

    // ---------------------------------------------------------------- json

    private fun readSaved(context: Context, key: String): List<Saved> = runCatching {
        val raw = prefs(context).getString(key, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let {
                Saved(
                    it.optString("t"), it.optString("a"), it.optString("s"), it.optString("u"),
                    it.optString("c"), it.optInt("i"), it.optString("ct"), it.optLong("at"),
                    it.optInt("p"),
                    it.optString("sk"),
                    it.optString("k"),
                    runCatching {
                        val obj = it.optJSONObject("ex") ?: return@runCatching emptyMap<String, String>()
                        val map = LinkedHashMap<String, String>()
                        obj.keys().forEach { k -> map[k] = obj.optString(k) }
                        map
                    }.getOrDefault(emptyMap()),
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeSaved(context: Context, key: String, list: List<Saved>) {
        val arr = JSONArray()
        list.take(60).forEach { s ->
            val extraObj = JSONObject()
            s.extra.forEach { (k, v) -> extraObj.put(k, v) }
            arr.put(
                JSONObject().put("t", s.title).put("a", s.author).put("s", s.source)
                    .put("u", s.url).put("c", s.cover).put("i", s.chapterIndex)
                    .put("ct", s.chapterTitle).put("at", s.updatedAt).put("p", s.page)
                    .put("sk", s.sourceKey).put("k", s.kind)
                    .apply { if (s.extra.isNotEmpty()) put("ex", extraObj) },
            )
        }
        prefs(context).edit().putString(key, arr.toString()).apply()
    }
}
