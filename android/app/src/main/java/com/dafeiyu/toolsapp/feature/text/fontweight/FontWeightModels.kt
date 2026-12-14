package com.dafeiyu.toolsapp.feature.text.fontweight

/**
 * 字重测试 —— `zd4` 控件参数还原。
 * 字重 100..900、字号 12..40sp、三种字族、可导入 ttf/otf/ttc/otc。
 */
object FontWeightCatalog {

    val weights: List<Int> = (1..9).map { it * 100 }
    val sizes: List<Int> = (12..40).toList()
    val families: List<String> = listOf("无衬线", "衬线", "等宽")
    val importExtensions: Set<String> = setOf("ttf", "otf", "ttc", "otc")

    const val SYSTEM_FONT = "当前：系统字体"
    const val LABEL_WEIGHT = "字重"
    const val LABEL_SIZE = "字号"
    const val LABEL_FONT_FILE = "字体文件"
    const val LABEL_STYLE = "样式"
    const val LABEL_ITALIC = "是否斜体"

    fun currentFont(fileName: String?): String =
        if (fileName.isNullOrBlank()) SYSTEM_FONT else "当前：$fileName"

    fun sampleText(weight: Int): String =
        "$weight-\n不以物喜，不以己悲。\n——范仲淹《岳阳楼记》\n\n" +
            "별빛이 흐르는 밤에\n月夜に星の光が流れる\n\n" +
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ\nabcdefghijklmnopqrstuvwxyz\n0123456789 !@#\$%^&*()"

    fun isImportable(fileName: String): Boolean =
        fileName.substringAfterLast('.', "").lowercase() in importExtensions
}
