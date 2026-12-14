package com.dafeiyu.toolsapp.feature.media.imghost

/** 图床（l92/ie3 证据：图床 / 关于图床 / 上传配置 / 上传结果；上传接口为推断的可配置实现）。 */
object ImgHostKit {
    const val TITLE = "图床"
    const val ABOUT = "关于图床"
    const val CONFIG = "上传配置"
    const val RESULT = "上传结果"
    const val UPLOAD = "上传图片"
    const val PICK_IMAGE = "选择图片"
    const val EMPTY_RESULT = "上传后在此展示返回结果"
    const val ENDPOINT_HINT = "上传接口地址"
    const val TOKEN_HINT = "Token / 密钥（可选）"
    const val FIELD_HINT = "文件字段名"
    const val DEFAULT_FIELD = "file"
    const val NEED_ENDPOINT = "请先填写上传接口地址"
    const val COPY = "复制"

    val HOSTS = listOf("default", "cloudflare", "edgeone", "esa", "anycast")
    val HOST_LABELS = listOf("默认", "CloudFlare", "EdgeOne", "ESA大陆", "Anycast")
    val FORMATS = listOf("auto", "jpg", "png", "webp")
    val FORMAT_LABELS = listOf("自动", "JPEG", "PNG", "WebP")

    fun mimeOf(format: String, sourceMime: String): String = when (format) {
        "jpg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> sourceMime.ifBlank { "image/jpeg" }
    }

    fun extensionOf(format: String, sourceMime: String): String = when (format) {
        "jpg" -> "jpg"
        "png" -> "png"
        "webp" -> "webp"
        else -> when (sourceMime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
    }
}
