package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.mutableStateOf

/**
 * 承接 legado:// / yuedu:// 的一键导入请求，把 src 交给小说工具的书源管理面板。
 * 支持 legado-E / 阅读 / Yiove / aoaostar 等站点的常见写法：
 *   legado://import/bookSource?src=https://...
 *   legado://import/importonline?host=booksource&src=https://...
 *   yuedu://booksource/importonline?src=https://...
 *   legado://booksource/importonline?src=https://...
 */
object NovelImportBridge {
    val pending = mutableStateOf<String?>(null)

    fun offer(src: String) {
        pending.value = src.trim().takeIf { it.isNotEmpty() }
    }

    fun consume(): String? {
        val v = pending.value
        pending.value = null
        return v
    }

    data class ParsedRequest(val src: String?, val supported: Boolean, val typeName: String)

    fun parse(intent: Intent?): ParsedRequest? {
        val data = intent?.data ?: return null
        val scheme = data.scheme?.lowercase().orEmpty()
        if (scheme !in setOf("legado", "yuedu", "dafeiyu")) return null
        val host = data.host?.lowercase().orEmpty()
        val segments = data.pathSegments.map { it.lowercase() }
        val first = segments.firstOrNull().orEmpty()

        // 判断是否书源类导入
        var bookSource = false
        var typeName = ""
        when {
            host == "import" || host == "importonline" -> {
                when (first) {
                    "booksource", "book_source", "booksources" -> { bookSource = true; typeName = "书源" }
                    "importonline", "" -> {
                        val h = (data.getQueryParameter("host") ?: data.getQueryParameter("type") ?: host).lowercase()
                        bookSource = h.contains("booksource") || h.contains("book_source") || h.contains("book")
                        typeName = if (bookSource) "书源" else h.ifBlank { "未知" }
                    }
                    "rsssource", "replacerule", "texttocr", "httpTTS".lowercase(), "dictrule",
                    "theme", "autotask", "auto", "readconfig" -> {
                        typeName = when (first) {
                            "rsssource" -> "订阅源"
                            "replacerule" -> "替换净化规则"
                            "texttocr" -> "TXT 目录规则"
                            "httpTTS".lowercase() -> "在线朗读引擎"
                            "dictrule" -> "词典规则"
                            "theme" -> "主题"
                            "autotask" -> "自动任务"
                            "readconfig" -> "阅读设置"
                            else -> first
                        }
                    }
                }
            }
            scheme == "yuedu" -> {
                // yuedu://booksource/importonline?src=...
                if (host.contains("booksource") || host.contains("book_source") ||
                    first.contains("booksource") || first.contains("book_source")
                ) {
                    bookSource = true
                    typeName = "书源"
                } else {
                    typeName = host.ifBlank { first.ifBlank { "未知" } }
                }
            }
            scheme == "dafeiyu" -> {
                bookSource = true
                typeName = "书源"
            }
        }
        if (!bookSource) {
            return ParsedRequest(null, false, if (typeName.isBlank()) "未知类型" else typeName)
        }
        val src = extractSrc(data)
        return ParsedRequest(src, src != null, "书源")
    }

    private fun extractSrc(data: Uri): String? {
        val direct = data.getQueryParameter("src")
            ?: data.getQueryParameter("url")
            ?: data.getQueryParameter("link")
            ?: data.getQueryParameter("source")
        if (!direct.isNullOrBlank()) return direct.trim()
        // 少数站点把地址直接拼在路径末尾：legado://import/bookSource/https://...
        val raw = data.toString()
        val idx = raw.indexOf("http://").takeIf { it >= 0 } ?: raw.indexOf("https://").takeIf { it >= 0 }
        if (idx != null && idx >= 0) return raw.substring(idx).trim().trimEnd('/').let { s ->
            // 保留地址自身的查询参数，只去掉末尾多余的右括号
            s.trimEnd(')', '）', ']', '}')
        }
        // 兜底从原始 query 里截取 src（可能内部还带 & 参数）
        val q = data.encodedQuery ?: data.query ?: return null
        val m = Regex("(?:^|&)src=([^&]+)").find(q) ?: return null
        return runCatching { java.net.URLDecoder.decode(m.groupValues[1], "UTF-8") }.getOrNull()?.trim()
    }
}