package io.legado.app.ui.book.read

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import splitties.init.appCtx

/** 简繁转换模式。 */
object ZhMode {
    const val ORIGINAL = 0
    const val SIMPLIFIED = 1
    const val TRADITIONAL = 2

    fun label(mode: Int): String = when (mode) {
        SIMPLIFIED -> "简体"
        TRADITIONAL -> "繁体"
        else -> "原样"
    }
}

/** 替换净化规则。 */
data class ReplaceRule(
    val id: Long,
    val pattern: String,
    val replacement: String,
    val isRegex: Boolean,
    val enabled: Boolean,
)

/** 书签（按页记录，书架内通用）。 */
data class ReaderBookmark(
    val bookUrl: String,
    val chapterIndex: Int,
    val pageIndex: Int,
    val chapterTitle: String,
    val preview: String,
    val createdAt: Long,
)

/**
 * 阅读页内容处理与本地数据：替换净化、简繁转换、书签。
 * 全部按 SharedPreferences 持久化，不依赖 legado 的 Room 数据库。
 */
object ReaderContentTools {
    private const val PREF_RULES = "reader_replace_rules"
    private const val PREF_BOOKMARKS = "reader_bookmarks"
    private const val PREF_ZH_MODE = "reader_zh_mode"

    private val prefs by lazy {
        appCtx.getSharedPreferences("legado_reader_content", Context.MODE_PRIVATE)
    }

    // ------------------------------------------------------------ 简繁转换

    @Volatile
    private var stMap: Map<Char, Char>? = null

    @Volatile
    private var tsMap: Map<Char, Char>? = null

    fun zhMode(): Int = prefs.getInt(PREF_ZH_MODE, ZhMode.ORIGINAL)

    fun setZhMode(mode: Int) {
        prefs.edit().putInt(PREF_ZH_MODE, mode.coerceIn(0, 2)).apply()
    }

    private fun loadMap(assetName: String): Map<Char, Char> {
        val map = HashMap<Char, Char>(2048)
        runCatching {
            appCtx.assets.open(assetName).bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { line ->
                    if (line.isEmpty() || line[0] == '#') return@forEach
                    val tab = line.indexOf('\t')
                    if (tab <= 0) return@forEach
                    val key = line[0]
                    val valuePart = line.substring(tab + 1)
                    val end = valuePart.indexOf(' ')
                    val value = if (end > 0) valuePart.substring(0, end) else valuePart
                    if (value.isNotEmpty()) map[key] = value[0]
                }
            }
        }
        return map
    }

    fun convertZh(text: String, mode: Int = zhMode()): String {
        if (mode == ZhMode.ORIGINAL || text.isEmpty()) return text
        val map = if (mode == ZhMode.SIMPLIFIED) {
            tsMap ?: loadMap("zh_ts.txt").also { tsMap = it }
        } else {
            stMap ?: loadMap("zh_st.txt").also { stMap = it }
        }
        if (map.isEmpty()) return text
        val sb = StringBuilder(text.length)
        for (c in text) sb.append(map[c] ?: c)
        return sb.toString()
    }

    // ------------------------------------------------------------ 替换净化

    @Volatile
    private var cachedRules: List<ReplaceRule>? = null

    fun replaceRules(): List<ReplaceRule> {
        cachedRules?.let { return it }
        val list = ArrayList<ReplaceRule>()
        runCatching {
            val raw = prefs.getString(PREF_RULES, null) ?: return@runCatching
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pattern = o.optString("pattern")
                if (pattern.isEmpty()) continue
                list.add(
                    ReplaceRule(
                        id = o.optLong("id", i + 1L),
                        pattern = pattern,
                        replacement = o.optString("replacement"),
                        isRegex = o.optBoolean("regex", false),
                        enabled = o.optBoolean("enabled", true),
                    )
                )
            }
        }
        cachedRules = list
        return list
    }

    private fun saveRules(list: List<ReplaceRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("pattern", r.pattern)
                    .put("replacement", r.replacement)
                    .put("regex", r.isRegex)
                    .put("enabled", r.enabled)
            )
        }
        prefs.edit().putString(PREF_RULES, arr.toString()).apply()
        cachedRules = list
    }

    /** 返回 null 表示添加成功，否则返回错误原因。 */
    fun addReplaceRule(pattern: String, replacement: String, isRegex: Boolean): String? {
        val p = pattern.replace("\r\n", "\n")
        if (p.isEmpty()) return "查找内容不能为空"
        if (isRegex) {
            val err = runCatching { Regex(p) }.exceptionOrNull()
            if (err != null) return "正则表达式无效：${err.message?.take(60) ?: "语法错误"}"
        }
        val list = replaceRules().toMutableList()
        val nextId = (list.maxOfOrNull { it.id } ?: 0L) + 1L
        list.add(ReplaceRule(nextId, p, replacement, isRegex, true))
        saveRules(list)
        return null
    }

    fun deleteReplaceRule(id: Long) {
        saveRules(replaceRules().filterNot { it.id == id })
    }

    fun setReplaceRuleEnabled(id: Long, enabled: Boolean) {
        saveRules(replaceRules().map { if (it.id == id) it.copy(enabled = enabled) else it })
    }

    fun clearReplaceRules() {
        saveRules(emptyList())
    }

    fun replaceRuleCount(): Int = replaceRules().size

    fun enabledReplaceRuleCount(): Int = replaceRules().count { it.enabled }

    /** 按当前启用规则净化正文。 */
    fun applyReplace(text: String): String {
        if (text.isEmpty()) return text
        val rules = replaceRules().filter { it.enabled }
        if (rules.isEmpty()) return text
        var result = text
        rules.forEach { rule ->
            result = runCatching {
                if (rule.isRegex) {
                    Regex(rule.pattern).replace(result, rule.replacement)
                } else {
                    result.replace(rule.pattern, rule.replacement)
                }
            }.getOrDefault(result)
        }
        return result
    }

    // ------------------------------------------------------------ 书签

    private fun readBookmarks(): MutableList<ReaderBookmark> {
        val list = ArrayList<ReaderBookmark>()
        runCatching {
            val raw = prefs.getString(PREF_BOOKMARKS, null) ?: return@runCatching
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    ReaderBookmark(
                        bookUrl = o.optString("bookUrl"),
                        chapterIndex = o.optInt("chapterIndex"),
                        pageIndex = o.optInt("pageIndex"),
                        chapterTitle = o.optString("chapterTitle"),
                        preview = o.optString("preview"),
                        createdAt = o.optLong("createdAt"),
                    )
                )
            }
        }
        return list
    }

    private fun writeBookmarks(list: List<ReaderBookmark>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject()
                    .put("bookUrl", b.bookUrl)
                    .put("chapterIndex", b.chapterIndex)
                    .put("pageIndex", b.pageIndex)
                    .put("chapterTitle", b.chapterTitle)
                    .put("preview", b.preview)
                    .put("createdAt", b.createdAt)
            )
        }
        prefs.edit().putString(PREF_BOOKMARKS, arr.toString()).apply()
    }

    fun bookmarksOf(bookUrl: String): List<ReaderBookmark> =
        readBookmarks().filter { it.bookUrl == bookUrl }.sortedWith(
            compareBy<ReaderBookmark> { it.chapterIndex }.thenBy { it.pageIndex }
        )

    fun isBookmarked(bookUrl: String, chapterIndex: Int, pageIndex: Int): Boolean =
        readBookmarks().any {
            it.bookUrl == bookUrl && it.chapterIndex == chapterIndex && it.pageIndex == pageIndex
        }

    fun addBookmark(bookmark: ReaderBookmark) {
        val list = readBookmarks()
        list.removeAll {
            it.bookUrl == bookmark.bookUrl &&
                it.chapterIndex == bookmark.chapterIndex &&
                it.pageIndex == bookmark.pageIndex
        }
        list.add(bookmark)
        writeBookmarks(list)
    }

    fun removeBookmark(bookUrl: String, chapterIndex: Int, pageIndex: Int) {
        val list = readBookmarks()
        if (list.removeAll {
                it.bookUrl == bookUrl &&
                    it.chapterIndex == chapterIndex &&
                    it.pageIndex == pageIndex
            }
        ) writeBookmarks(list)
    }
}
