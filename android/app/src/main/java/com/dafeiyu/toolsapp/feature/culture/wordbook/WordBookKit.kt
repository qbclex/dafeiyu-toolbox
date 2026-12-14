package com.dafeiyu.toolsapp.feature.culture.wordbook

import android.content.Context

/**
 * 单词本 —— 还原鱼儿工具箱 v101 的 `WordActivity` / `WordBook`。
 *
 * 词库直接取安装包 assets/wordbooks 下的 12 个 txt（v101 原样搬运），
 * 每行 `单词 \t [音标] \t 释义`，释义里的换行是字面量 `\n`。
 * 已掌握 / 生词本 / 阅读进度都存本地 prefs，不联网。
 */
object WordBookKit {
    const val TITLE = "单词本"
    const val PREFS = "wordbook_hub"

    /** 一本词库。id 与 assets 文件名一致。 */
    data class Book(
        val id: String,
        val title: String,
        val subtitle: String,
        val total: Int,
    )

    data class Word(val word: String, val phonetic: String, val meaning: String)

    /**
     * 高考 → 四级 → 六级 → 考研 → 专升本 → 专四专八 → 雅思托福 → BEC）。
     * total 只是词条的展示量级，实际条数以 assets 解析结果为准。
     */
    val BOOKS: List<Book> = listOf(
        Book("gaokao3500", "高考词汇", "高中大纲 3500 词", 3500),
        Book("gaokao688", "高考核心词", "大纲高频 688 词", 688),
        Book("cet4", "四级词汇", "CET-4 高频词", 4500),
        Book("cet6", "六级词汇", "CET-6 高频词", 3800),
        Book("kaoyan5500", "考研词汇", "考研英语 5500 词", 5500),
        Book("kaoyan_core", "考研核心词", "真题高频核心", 2000),
        Book("zhuanshengben", "专升本词汇", "专升本英语大纲", 3200),
        Book("zhuansi", "专四词汇", "英语专业四级", 8000),
        Book("zhuanba", "专八词汇", "英语专业八级", 6000),
        Book("ielts", "雅思词汇", "IELTS 学术类", 3800),
        Book("toefl", "托福词汇", "TOEFL 核心词", 4200),
        Book("bec", "BEC商务英语", "剑桥商务英语", 2200),
    )

    fun bookOf(id: String): Book? = BOOKS.firstOrNull { it.id == id }

    val EMPTY = "这本词库没有可读词条，换个词库试试"

    /** 内存缓存：一本词库第一次解析后留在内存，翻页不用再读 assets。 */
    private val cache = HashMap<String, List<Word>>()

    fun load(context: Context, id: String): List<Word> {
        cache[id]?.let { return it }
        val text = runCatching {
            context.assets.open("wordbooks/$id.txt").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyList()
        val list = parse(text)
        if (list.isNotEmpty()) cache[id] = list
        return list
    }

    /** 解析 `单词 \t [音标] \t 释义`，容忍缺音标 / 缺释义 / BOM / 空行。 */
    internal fun parse(text: String): List<Word> {
        val out = ArrayList<Word>(4096)
        text.lineSequence().forEach { raw ->
            val line = raw.removePrefix("\uFEFF").trim()
            if (line.isEmpty()) return@forEach
            val cells = line.split('\t')
            val word = cells.getOrNull(0)?.trim().orEmpty()
            if (word.isEmpty()) return@forEach
            val phonetic = cells.getOrNull(1)?.trim().orEmpty()
            val meaning = (if (cells.size > 2) cells.drop(2).joinToString("\t") else "")
                .replace("\\n", "\n")
                .trim()
            out.add(Word(word, phonetic, meaning.ifEmpty { "—" }))
        }
        return out
    }

    /** 已掌握 / 生词本用 StringSet，key 前缀区分词库。 */
    fun mastered(context: Context, id: String): Set<String> =
        prefs(context).getStringSet("mastered_$id", emptySet())?.toSet() ?: emptySet()

    fun setMastered(context: Context, id: String, words: Set<String>) {
        prefs(context).edit().putStringSet("mastered_$id", words).apply()
    }

    fun marked(context: Context, id: String): Set<String> =
        prefs(context).getStringSet("marked_$id", emptySet())?.toSet() ?: emptySet()

    fun setMarked(context: Context, id: String, words: Set<String>) {
        prefs(context).edit().putStringSet("marked_$id", words).apply()
    }

    fun index(context: Context, id: String): Int =
        prefs(context).getInt("index_$id", 0)

    fun setIndex(context: Context, id: String, value: Int) {
        prefs(context).edit().putInt("index_$id", value).apply()
    }

    fun clearProgress(context: Context, id: String) {
        prefs(context).edit()
            .remove("mastered_$id").remove("marked_$id").remove("index_$id")
            .apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, 0)
}
