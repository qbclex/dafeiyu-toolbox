package com.dafeiyu.toolsapp.feature.media.tools

/** 多媒体工具（ky0 / bf3 / og / ut0 / it0 证据）：提取帧、拆分、合成。 */
object MediaToolsKit {
    const val TITLE = "多媒体工具"
    val TABS = listOf("提取帧", "拆分音视频", "合成视频")

    const val PERMISSION_FRAME = "提取视频帧需要存储权限，用于将输出图片保存到 Download/大肥鱼 文件夹。"
    const val PERMISSION_SPLIT = "拆分音视频需要存储权限，用于将输出文件保存到 Download/大肥鱼 文件夹。"
    const val PERMISSION_MERGE = "合成视频需要存储权限，用于将输出文件保存到 Download/大肥鱼 文件夹。"
    const val MERGE_LEGACY_PERMISSION = "此安卓版本需要存储权限，才能将合成视频保存到下载目录。"

    const val MUX_VIDEO_TRACK = "正在合成视频轨..."
    const val MUX_AUDIO_TRACK = "正在合成音频轨..."
    const val FRAME_FAIL = "无法在该时间点提取帧"
    const val PICK_AS_VIDEO = "选为合成视频文件"
    const val PICK_AS_AUDIO = "选为合成音频文件"
    const val PICK_SOURCE = "选择音视频文件"
    const val PICK_VIDEO = "选择视频文件"

    const val NO_VIDEO_TRACK = "未找到视频轨"
    const val NO_AUDIO_TRACK = "未找到音频轨"
    const val DONE = "已保存到 Download/大肥鱼"
    const val FAIL = "处理失败："

    fun parseTimeMs(input: String, durationMs: Long): Long? {
        val seconds = input.trim().toDoubleOrNull() ?: return null
        if (seconds < 0) return null
        val ms = (seconds * 1000).toLong()
        return ms.coerceAtMost(durationMs.coerceAtLeast(0))
    }

    fun timeLabel(ms: Long): String {
        val total = ms / 1000
        return "%02d:%02d".format(total / 60, total % 60)
    }

    fun frameFileName(base: String, timeMs: Long): String = "${base}_${timeMs / 1000}s.jpg"

    fun splitVideoName(base: String): String = "${base}_视频.mp4"

    fun splitAudioName(base: String): String = "${base}_音频.m4a"

    fun mergedName(base: String): String = "${base}_合成.mp4"
}
