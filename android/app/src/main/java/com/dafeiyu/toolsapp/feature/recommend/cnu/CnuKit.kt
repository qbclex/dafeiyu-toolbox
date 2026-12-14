package com.dafeiyu.toolsapp.feature.recommend.cnu

/** CNU视觉联盟（r00/lu1/jid 证据：www.cnu.cc discoveryPage/inspirationPage/selectedsFlow，imgoss 图片与 style/content 裁剪）。 */
object CnuKit {
    const val TITLE = "CNU视觉联盟"
    val TABS = listOf("发现", "灵感", "精选")
    const val EMPTY = "暂无内容"
    const val CONNECT_FAIL = "服务器连接失败"
    const val SAVE = "保存"
    const val SAVE_DONE = "已保存到 Download/大肥鱼"
    const val OPEN_SITE = "打开 CNU"

    fun listUrl(tab: Int, page: Int): String = when (tab) {
        1 -> "http://www.cnu.cc/inspirationPage/recent-0?page=$page"
        2 -> "http://www.cnu.cc/selectedsFlow/$page"
        else -> "http://www.cnu.cc/discoveryPage/recent-0?page=$page"
    }

    private val img = Regex("(?:imgoss\\.cnu\\.cc/)([^\"'?\\\\\\s]+)")
    private val title = Regex("<div class=\"title\">([^<]{1,80})</div>")

    fun parse(html: String): List<String> {
        val out = LinkedHashSet<String>()
        for (m in img.findAll(html)) {
            val path = m.groupValues[1].trim().trimEnd('.')
            if (path.isBlank() || path.length < 6) continue
            out.add("http://imgoss.cnu.cc/$path?x-oss-process=style/content")
        }
        return out.take(60)
    }

    fun titles(html: String): List<String> = title.findAll(html).map { it.groupValues[1].trim() }.filter { it.isNotBlank() }.take(30).toList()

    fun fileName(index: Int): String = "cnu_${System.currentTimeMillis()}_$index.jpg"
}
