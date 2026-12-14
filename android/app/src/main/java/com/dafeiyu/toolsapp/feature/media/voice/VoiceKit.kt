package com.dafeiyu.toolsapp.feature.media.voice

/** 配音生成器（l4d 证据）：曼波语音样本 + 文本合成试听下载。 */
object VoiceKit {
    const val TITLE = "配音生成器"
    const val SAMPLE_TITLE = "曼波 AI 语音样本"
    const val SAMPLE_SUB = "高品质 MP3 · 动态音频引擎"

    val TABS = listOf("曼波日常", "搞怪互动")

    val DAILY = listOf(
        "曼波~ 曼波~ 曼波！",
        "别叫了，再叫曼波把你吃掉！",
        "你好呀，我是曼波，今天也要元气满满哦！",
    )

    val FUN = listOf(
        "不会吧不会吧，这都学不会？",
        "快起床啦！大懒虫！太阳晒屁股了！",
        "本曼波掐指一算，你今天必定暴富！",
    )

    const val INPUT_HINT = "请输入要转换的文本"
    const val LIMIT_TEXT = "字数超限（最多 299 字）"
    const val FAIL_PREFIX = "音频加载失败: "
    const val MAX_LENGTH = 299
    const val PLAY = "试听"
    const val SAVE = "下载"
    const val EXPORT_PERMISSION = "导出配音需要存储权限，用于将音频保存到 Download/大肥鱼 文件夹。"

    fun clamp(text: String): String = if (text.length > MAX_LENGTH) text.substring(0, MAX_LENGTH) else text

    fun overflow(text: String): Boolean = text.length > MAX_LENGTH

    fun fileName(index: Int): String = "曼波配音_${index}.wav"
}
