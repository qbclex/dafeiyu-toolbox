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
    val pendingRss = mutableStateOf<String?>(null)

    fun offer(src: String, kind: String = "book") {
        if (kind == "rss") {
            pendingRss.value = src.trim().takeIf { it.isNotEmpty() }
        } else {
            pending.value = src.trim().takeIf { it.isNotEmpty() }
        }
    }

    fun consume(): String? {
        val v = pending.value
        pending.value = null
        return v
    }

    fun consumeRss(): String? {
        val v = pendingRss.value
        pendingRss.value = null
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
        val path = data.path?.lowercase().orEmpty()

        val explicitType = data.getQueryParameter("host") ?: data.getQueryParameter("type")

        // 订阅源协议：legado://import/rssSource?src= / yuedu://rsssource/importonline?src=
        val isRss = segments.any { it == "rsssource" } ||
            host.contains("rsssource") || path.contains("rsssource") ||
            explicitType?.lowercase()?.contains("rss") == true

        // 明确非书源/订阅源的规则类型：识别出来并提示「暂不支持」
        val nonBook = when {
            segments.any { it == "replacerule" } -> "替换净化规则"
            segments.any { it == "texttocr" } -> "TXT 目录规则"
            segments.any { it == "httptts" } -> "在线朗读引擎"
            segments.any { it == "dictrule" } -> "词典规则"
            segments.any { it == "theme" } -> "主题"
            segments.any { it == "autotask" } -> "自动任务"
            segments.any { it == "readconfig" } -> "阅读设置"
            else -> null
        }
        if (nonBook != null) return ParsedRequest(null, false, nonBook)

        if (isRss) {
            val src = extractSrc(data)
            return ParsedRequest(src, src != null, "订阅源")
        }
        // 书源判断：dafeiyu 一律书源；importonline/import 无 host 参数默认书源在线导入；
        // host 或路径含 booksource/book_source 也算书源；host=booksource/book 参数也认。
        val bookSource = when {
            scheme == "dafeiyu" -> true
            (host == "importonline" || host == "import" || first == "importonline") &&
                explicitType.isNullOrBlank() -> true
            host.contains("booksource") || host.contains("book_source") ||
                path.contains("booksource") || path.contains("book_source") -> true
            explicitType?.lowercase()?.let {
                it.contains("booksource") || it.contains("book_source") || it == "book"
            } == true -> true
            else -> false
        }

        if (!bookSource) {
            val typeName = explicitType ?: host.ifBlank { first }.ifBlank { "未知" }
            return ParsedRequest(null, false, typeName)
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