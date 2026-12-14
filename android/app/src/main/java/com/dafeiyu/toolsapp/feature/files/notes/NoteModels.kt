package com.dafeiyu.toolsapp.feature.files.notes

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mark笔记 —— `tm5.J` / `kz7` 列表与编辑预览。
 * 实体字段与 `qy7` 对齐：id / title / contentHtml / contentMarkdown /
 * updatedAt / isFavorite / isPinned。筛选标签为「全部 N · 置顶 N · 收藏 N」。
 */

data class Note(
    val id: String,
    val title: String,
    val contentMarkdown: String,
    val contentHtml: String = NoteKit.markdownToHtml(contentMarkdown),
    val updatedAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
)

enum class NoteFilter(val labelPrefix: String) {
    ALL("全部"), PINNED("置顶"), FAVORITE("收藏")
}

sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(val ordered: Boolean, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Code(val language: String, val code: String) : MdBlock
    data object Divider : MdBlock
}

object NoteKit {
    const val TITLE = "Mark笔记"
    const val SUBTITLE = "Markdown 编辑与预览"
    const val EMPTY_TITLE = "还没有笔记"
    const val EMPTY_DESC = "用 Markdown 记录灵感、清单与草稿"
    const val EMPTY_ACTION = "新建第一篇"
    const val SELECT_TITLE = "选择一篇笔记"
    const val SELECT_DESC = "从左侧列表打开笔记，或新建一篇"
    const val UNTITLED = "无标题"
    const val PINNED = "已置顶"
    const val FAVORITE = "已收藏"
    const val SEARCH_HINT = "搜索标题或正文"
    const val NEW_NOTE = "新建笔记"
    const val SAVE = "保存"
    const val PREVIEW = "预览"
    const val EDIT = "编辑"
    const val DELETE = "删除"
    const val EXPORT = "导出 Mark 笔记"
    const val EXPORT_PERMISSION = "导出 Mark 笔记需要写入存储，文件将保存到 Download/大肥鱼 文件夹，便于你在文件管理器中备份与查看。"
    const val EXPORT_OK = "已导出到 Download/大肥鱼"
    const val EXPORT_FAIL = "导出失败："
    const val DELETED = "已删除笔记"
    const val TITLE_HINT = "标题"
    const val BODY_HINT = "开始用 Markdown 写作…"
    const val LINK_HINT = "支持 [[笔记 id]] 双链"

    fun emptyNote(id: String, now: Long = System.currentTimeMillis()): Note =
        Note(id = id, title = "", contentMarkdown = "", contentHtml = "", updatedAt = now)

    fun displayTitle(note: Note): String = note.title.ifBlank {
        note.contentMarkdown.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty().ifBlank { UNTITLED }
    }

    fun excerpt(note: Note, limit: Int = 80): String {
        val text = note.contentMarkdown
            .replace(Regex("[#>*`\\[\\]()!-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (text.length <= limit) text else text.take(limit) + "…"
    }

    fun sortNotes(notes: List<Note>): List<Note> =
        notes.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })

    fun filter(notes: List<Note>, query: String, filter: NoteFilter): List<Note> {
        val q = query.trim()
        return sortNotes(
            notes.filter { note ->
                val passFilter = when (filter) {
                    NoteFilter.ALL -> true
                    NoteFilter.PINNED -> note.isPinned
                    NoteFilter.FAVORITE -> note.isFavorite
                }
                val passQuery = q.isEmpty() ||
                    note.title.contains(q, ignoreCase = true) ||
                    note.contentMarkdown.contains(q, ignoreCase = true)
                passFilter && passQuery
            }
        )
    }

    fun filterLabel(filter: NoteFilter, count: Int): String = "${filter.labelPrefix} $count"

    fun updatedText(now: Long, updatedAt: Long): String {
        val delta = (now - updatedAt).coerceAtLeast(0)
        val minute = 60_000L
        return when {
            delta < minute -> "刚刚"
            delta < 60 * minute -> "${delta / minute} 分钟前"
            delta < 24 * 60 * minute -> "${delta / (60 * minute)} 小时前"
            delta < 7 * 24 * 60 * minute -> "${delta / (24 * 60 * minute)} 天前"
            else -> SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(updatedAt))
        }
    }

    fun exportFileName(note: Note): String {
        val base = displayTitle(note).replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").trim('_')
        return (base.ifEmpty { TITLE }) + ".md"
    }

    fun wikiLinks(markdown: String): List<String> =
        Regex("\\[\\[([^\\]|]+)(?:\\|[^\\]]*)?]]").findAll(markdown).map { it.groupValues[1].trim() }.toList()

    fun markdownToHtml(markdown: String): String = buildString {
        var inCode = false
        var listType = 0
        fun flushList() {
            if (listType == 1) append("</ul>\n")
            if (listType == 2) append("</ol>\n")
            listType = 0
        }
        for (raw in markdown.lines()) {
            val line = raw.trimEnd()
            if (line.startsWith("```")) {
                if (inCode) {
                    append("</code></pre>\n")
                    inCode = false
                } else {
                    flushList()
                    append("<pre><code>")
                    inCode = true
                }
                continue
            }
            if (inCode) {
                append(escapeHtml(line)).append('\n')
                continue
            }
            when {
                line.isBlank() -> flushList()
                line.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$")) -> { flushList(); append("<hr>\n") }
                line.startsWith("#") -> {
                    flushList()
                    val level = line.takeWhile { it == '#' }.length.coerceIn(1, 6)
                    append("<h$level>").append(inlineHtml(line.drop(level).trim())).append("</h$level>\n")
                }
                line.matches(Regex("^\\s*[-*+]\\s+.*")) -> {
                    if (listType != 1) { flushList(); append("<ul>\n"); listType = 1 }
                    append("<li>").append(inlineHtml(line.replaceFirst(Regex("^\\s*[-*+]\\s+"), ""))).append("</li>\n")
                }
                line.matches(Regex("^\\s*\\d+[.)]\\s+.*")) -> {
                    if (listType != 2) { flushList(); append("<ol>\n"); listType = 2 }
                    append("<li>").append(inlineHtml(line.replaceFirst(Regex("^\\s*\\d+[.)]\\s+"), ""))).append("</li>\n")
                }
                line.startsWith(">") -> {
                    flushList()
                    append("<blockquote>").append(inlineHtml(line.drop(1).trim())).append("</blockquote>\n")
                }
                else -> {
                    flushList()
                    append("<p>").append(inlineHtml(line)).append("</p>\n")
                }
            }
        }
        if (inCode) append("</code></pre>\n")
        flushList()
    }.trimEnd()

    fun previewBlocks(markdown: String): List<MdBlock> {
        val blocks = mutableListOf<MdBlock>()
        val paragraph = StringBuilder()
        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                blocks += MdBlock.Paragraph(paragraph.toString().trim())
                paragraph.setLength(0)
            }
        }
        var codeLang = ""
        var inCode = false
        val code = StringBuilder()
        for (raw in markdown.lines()) {
            val line = raw.trimEnd()
            if (line.startsWith("```")) {
                if (inCode) {
                    blocks += MdBlock.Code(codeLang, code.toString().trimEnd())
                    code.setLength(0)
                    codeLang = ""
                    inCode = false
                } else {
                    flushParagraph()
                    inCode = true
                    codeLang = line.removePrefix("```").trim()
                }
                continue
            }
            if (inCode) { code.append(line).append('\n'); continue }
            when {
                line.isBlank() -> flushParagraph()
                line.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$")) -> { flushParagraph(); blocks += MdBlock.Divider }
                line.startsWith("#") -> {
                    flushParagraph()
                    val level = line.takeWhile { it == '#' }.length.coerceIn(1, 6)
                    blocks += MdBlock.Heading(level, line.drop(level).trim())
                }
                line.matches(Regex("^\\s*[-*+]\\s+.*")) -> {
                    flushParagraph()
                    blocks += MdBlock.Bullet(false, line.replaceFirst(Regex("^\\s*[-*+]\\s+"), ""))
                }
                line.matches(Regex("^\\s*\\d+[.)]\\s+.*")) -> {
                    flushParagraph()
                    blocks += MdBlock.Bullet(true, line.replaceFirst(Regex("^\\s*\\d+[.)]\\s+"), ""))
                }
                line.startsWith(">") -> { flushParagraph(); blocks += MdBlock.Quote(line.drop(1).trim()) }
                else -> {
                    if (paragraph.isNotEmpty()) paragraph.append(' ')
                    paragraph.append(line.trim())
                }
            }
        }
        if (inCode && code.isNotEmpty()) blocks += MdBlock.Code(codeLang, code.toString().trimEnd())
        flushParagraph()
        return blocks
    }

    private fun inlineHtml(text: String): String {
        var out = escapeHtml(text)
        out = Regex("`([^`]+)`").replace(out) { "<code>${it.groupValues[1]}</code>" }
        out = Regex("\\[\\[([^\\]|]+)(?:\\|([^\\]]*))?]]").replace(out) {
            val id = it.groupValues[1]
            val alias = it.groupValues[2].ifBlank { id }
            "<a href=\"note:$id\">${escapeHtml(alias)}</a>"
        }
        out = Regex("\\[([^]]+)]\\(([^)]+)\\)").replace(out) {
            "<a href=\"${it.groupValues[2]}\">${it.groupValues[1]}</a>"
        }
        out = Regex("\\*\\*([^*]+)\\*\\*").replace(out) { "<strong>${it.groupValues[1]}</strong>" }
        out = Regex("(?<!\\*)\\*([^*]+)\\*(?!\\*)").replace(out) { "<em>${it.groupValues[1]}</em>" }
        return out
    }

    fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
