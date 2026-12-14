package com.dafeiyu.toolsapp.feature.files.editor

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 导出文件名沿用 `yyyy-MM-dd HH:mm` 时间戳，保存到 Download/大肥鱼。
 */

data class EditorColor(val label: String, val argb: Long?) {
    val isDefault: Boolean get() = argb == null
}

object TextEditorKit {
    const val TITLE = "文本编辑器"
    const val HINT = "在此输入文本…"
    const val COLOR_LABEL = "文本颜色"
    const val EXPORT = "导出文本"
    const val EXPORT_PERMISSION = "导出文本需要存储权限，用于将文件保存到 Download/大肥鱼 文件夹。"
    const val EXPORT_OK = "已保存到 Download/大肥鱼"
    const val EXPORT_FAIL = "导出失败："
    const val EMPTY_TEXT = "没有可导出的内容"
    const val CLEAR = "清空"
    const val CLEARED = "已清空"

    val colors: List<EditorColor> = listOf(
        EditorColor("默认", null),
        EditorColor("红色", 0xFFE53935),
        EditorColor("蓝色", 0xFF1E88E5),
        EditorColor("绿色", 0xFF43A047),
        EditorColor("橙色", 0xFFFB8C00),
        EditorColor("紫色", 0xFF8E24AA),
        EditorColor("青色", 0xFF00ACC1),
        EditorColor("棕色", 0xFF6D4C41),
        EditorColor("灰蓝", 0xFF546E7A),
    )

    fun exportFileName(now: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(now)) + ".txt"

    fun byteCount(text: String): Int = text.toByteArray(Charsets.UTF_8).size

    fun charCount(text: String): Int = text.length

    fun lineCount(text: String): Int = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1

    fun statsText(text: String): String = "${charCount(text)} 字符 · ${lineCount(text)} 行 · ${byteCount(text)} 字节"
}
