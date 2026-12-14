package com.dafeiyu.toolsapp.feature.media.cover

/** 音频封面（vv1 证据）：内嵌封面 + 元数据档案。 */
object CoverKit {
    const val TITLE = "音频封面"
    const val EXPORT_PERMISSION = "导出音频封面需要存储权限。"
    const val RESULT_TITLE = "提取结果"
    const val EMPTY_COVER = "未找到内嵌封面"
    const val PICK_AUDIO = "选择音频文件"
    const val SAVE = "保存封面"

    val TAG_LABELS = listOf(
        "标题" to "title",
        "艺术家" to "artist",
        "专辑" to "album",
        "专辑艺术家" to "albumartist",
        "年份" to "year",
        "流派" to "genre",
        "时长" to "duration",
        "比特率" to "bitrate",
    )

    fun durationText(ms: Long): String {
        if (ms <= 0) return "--:--"
        val total = ms / 1000
        return "%d:%02d".format(total / 60, total % 60)
    }

    fun coverFileName(base: String): String = "${base}_封面.jpg"

    fun bitrateText(bitrate: Int): String = if (bitrate > 0) "${bitrate / 1000} kbps" else ""
}
