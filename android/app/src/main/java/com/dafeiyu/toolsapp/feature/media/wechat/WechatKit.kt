package com.dafeiyu.toolsapp.feature.media.wechat

/** 公众号图集解析（z6c 证据：msg= 参数提取与文章图片解析）。 */
object WechatKit {
    const val TITLE = "公众号图集解析"
    const val HINT = "请输入公众号文章链接"
    const val PARSE = "解析图集"
    const val EMPTY = "未解析到图片"
    const val SAVE_ALL = "保存全部"
    const val SAVE_PERMISSION = "保存图片需要存储权限，用于将图片保存到 Download/大肥鱼 文件夹。"

    fun extractMsg(url: String): String {
        if (!url.contains("msg=")) return ""
        return url.substringAfter("msg=").substringBefore('&').substringBefore('#').trim()
    }

    fun normalize(url: String): String = url.trim()

    private val DATA_SRC = Regex("""data-src="(https?://[^"]+)"""")
    private val SRC = Regex("""src="(https?://[^"]+)"""")
    private val IMAGE_HOST = Regex("""mmbiz\.qpic\.cn|mmbiz\.qlogo\.cn|qpic\.cn""")

    fun imageUrls(html: String): List<String> {
        val found = LinkedHashSet<String>()
        (DATA_SRC.findAll(html) + SRC.findAll(html)).forEach { match ->
            val url = match.groupValues[1]
            if (IMAGE_HOST.containsMatchIn(url)) found.add(url)
        }
        return found.toList()
    }

    fun fileName(index: Int): String = "公众号图集_${index}.jpg"
}
