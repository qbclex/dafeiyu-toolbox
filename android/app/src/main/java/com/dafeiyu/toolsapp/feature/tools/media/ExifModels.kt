package com.dafeiyu.toolsapp.feature.tools.media

/**
 * EXIF 读取与编辑 —— `ImageMetadata`（jx9）/`ExifTool`（su9）两屏共用。
 * 标签键直接使用平台 `ExifInterface.TAG_*` 的字符串值，保证可原样喂给 android.media.ExifInterface。
 */
object ExifKit {
    data class Field(val tag: String, val label: String, val value: String)

    const val TITLE = "EXIF 工具"
    const val META_TITLE = "图片元数据"
    const val EMPTY = "请选择一张 JPEG 图片"
    const val NO_EXIF = "该图片不含可读取的 EXIF 信息"
    const val AUTHOR = "作者"
    const val COPYRIGHT = "版权"
    const val DESCRIPTION = "描述"
    const val SAVE_META = "保存元数据"
    const val STRIP = "导出无元数据副本"
    const val STRIP_NOTE = "重新编码为 JPEG，不携带任何 EXIF/GPS 字段。"
    const val EDIT_NOTE = "仅修改作者/版权/描述三项，不重编码像素。"
    const val SAVED = "已保存"

    val displayTags: List<Pair<String, String>> = listOf(
        "Make" to "制造商",
        "Model" to "机型",
        "DateTime" to "拍摄时间",
        "ExposureTime" to "曝光时间",
        "FNumber" to "光圈",
        "ISOSpeedRatings" to "ISO",
        "Flash" to "闪光灯",
        "FocalLength" to "焦距",
        "ImageWidth" to "宽度",
        "ImageLength" to "高度",
        "Orientation" to "方向",
        "Software" to "软件",
        "Artist" to "作者",
        "Copyright" to "版权",
        "ImageDescription" to "描述",
        "GPSLatitude" to "纬度",
        "GPSLongitude" to "经度",
    )

    val editableTags: List<String> = listOf("Artist", "Copyright", "ImageDescription")

    fun fields(tags: Map<String, String>): List<Field> = displayTags.mapNotNull { (tag, label) ->
        val value = tags[tag]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        Field(tag, label, value)
    }

    fun orientationText(value: String?): String = when (value) {
        "1" -> "正常"
        "3" -> "旋转 180°"
        "6" -> "顺时针 90°"
        "8" -> "逆时针 90°"
        "9" -> "镜像"
        else -> value ?: "未知"
    }

    fun stripFileName(original: String): String {
        val base = original.substringBeforeLast('.').ifBlank { "image" }
        return "${base}_无元数据.jpg"
    }

    fun hasGps(tags: Map<String, String>): Boolean =
        tags["GPSLatitude"].orEmpty().isNotBlank() && tags["GPSLongitude"].orEmpty().isNotBlank()

    fun denseText(fields: List<Field>): String =
        fields.joinToString("\n") { "${it.label}: ${it.value}" }
}
