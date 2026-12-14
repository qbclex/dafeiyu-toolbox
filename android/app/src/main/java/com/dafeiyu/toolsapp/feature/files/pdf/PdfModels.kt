package com.dafeiyu.toolsapp.feature.files.pdf

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PDF 阅读器（`m5d`）与 PDF 图片互转（`ay5.i` + `ry2`）。
 * 阅读器：导入后复制到应用私有书库，列表展示、打开分页、分享；
 * 互转：多图合成 PDF / PDF 抽帧图片 / 多页拼无缝长图，产物保存到 Download/大肥鱼。
 */

data class PdfDoc(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val addedAt: Long,
    val storedPath: String,
)

enum class PdfToolMode(val label: String) {
    IMAGES_TO_PDF("图片转 PDF"),
    PDF_TO_IMAGES("PDF 转图片"),
    MERGE_LONG_IMAGE("合并长图"),
}

object PdfKit {
    const val TITLE = "PDF阅读器"
    const val READER_TITLE = "PDF 阅读"
    const val IMPORT = "导入 PDF"
    const val EMPTY_TITLE = "还没有 PDF"
    const val EMPTY_DESC = "导入本地 PDF 后在应用内阅读，或分享给其他应用"
    const val UNKNOWN = "未知错误"
    const val OPEN_FAILED = "打开失败："
    const val MISSING = "文件已不存在"
    const val MISSING_REFRESH = "文件已不存在，正在刷新书库"
    const val LOAD_FAILED = "书库加载失败："
    const val SHARE = "分享 PDF"
    const val SHARE_FAILED = "分享失败："
    const val PAGE = "页"
    const val PAGE_INVALID = "PDF 预览页码无效"
    const val ZOOM = "缩放"
    const val FIT = "适合页面"
    const val DELETE = "删除"

    fun cleanedMessage(count: Int): String = "已清理 $count 个不存在的文件"

    fun sizeText(bytes: Long): String = when {
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
        bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    fun pageLabel(page: Int, total: Int): String = "${page.coerceIn(0, total.coerceAtLeast(0))} / $total"

    fun importName(original: String, now: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now))
        return "pdf_$stamp.bin"
    }

    fun removeMissing(docs: List<PdfDoc>, exists: (PdfDoc) -> Boolean): Pair<List<PdfDoc>, Int> {
        val kept = docs.filter(exists)
        return kept to (docs.size - kept.size)
    }

    fun nextPage(page: Int, total: Int, forward: Boolean): Int =
        if (forward) (page + 1).coerceAtMost(total) else (page - 1).coerceAtLeast(1)
}

object PdfToolsKit {
    const val TITLE = "PDF图片互转"
    const val PERMISSION = "导出 PDF 或图片需要存储权限，用于保存到 Download/大肥鱼。"
    const val SAVE_OK_PDF = "已保存原图 PDF 到 Download/大肥鱼"
    const val EXPORT_PDF_FAIL = "导出 PDF 失败："
    const val EXPORT_OOM = "导出失败：可用内存不足，请减少图片后重试；未降低原图画质"
    const val CHECK_PERMISSION = "请检查原图访问权限和可用存储空间"
    const val PICK_IMAGES = "选择图片"
    const val PICK_PDF = "选择 PDF"
    const val IMAGE_COUNT = "张图片"
    const val PDF_PAGES = "页"
    const val GENERATE = "生成"
    const val LONG_IMAGE_NOTE = "按页面宽度等比拼接，保持原始像素，不做二次压缩。"
    const val PDF_NOTE = "每张图片按原像素尺寸单独成页，不重编码、不降低画质。"

    fun outputPdfName(now: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now))
        return "大肥鱼_$stamp.pdf"
    }

    fun extractedName(pdfName: String, page: Int): String {
        val base = pdfName.substringBeforeLast('.').ifEmpty { "document" }
        return "${base}_p$page.png"
    }

    fun longImageName(pdfName: String): String {
        val base = pdfName.substringBeforeLast('.').ifEmpty { "document" }
        return "${base}_long.png"
    }

    data class LongLayout(val width: Int, val height: Int, val offsets: List<Int>)

    fun mergeLayout(widths: List<Int>, heights: List<Int>): LongLayout {
        require(widths.size == heights.size && widths.isNotEmpty()) { "没有可合并的页面" }
        val width = widths.max()
        val offsets = mutableListOf<Int>()
        var y = 0
        for ((i, h) in heights.withIndex()) {
            offsets += y
            y += (h * width / widths[i].coerceAtLeast(1)).coerceAtLeast(1)
        }
        return LongLayout(width, y, offsets)
    }

    fun modeHint(mode: PdfToolMode): String = when (mode) {
        PdfToolMode.IMAGES_TO_PDF -> PDF_NOTE
        PdfToolMode.PDF_TO_IMAGES -> "逐页以原始分辨率导出 PNG，文件名追加页码。"
        PdfToolMode.MERGE_LONG_IMAGE -> LONG_IMAGE_NOTE
    }
}
