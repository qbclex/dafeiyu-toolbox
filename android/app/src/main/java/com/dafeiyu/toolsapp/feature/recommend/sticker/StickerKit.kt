package com.dafeiyu.toolsapp.feature.recommend.sticker

/**
 * 表情包（qg9/zi4 证据：stickertop.art 资源站）与表情包搜索（lx5 证据：config.android.qqpy.sogou.com 搜索接口）。
 */
object StickerKit {
    const val TITLE = "表情包"
    const val ALBUM_TITLE = "精选表情专辑"
    const val ALBUM_SUB = "高清动态/静态表情套图"
    const val POINT_TITLE = "点数变更记录"
    const val POINT_SUB = "签到、活动与管理员调整明细"
    const val POINT_DETAIL = "查看明细"
    const val SEARCH_TITLE = "表情包搜索"
    const val SEARCH_API = "http://config.android.qqpy.sogou.com/QQinput/android/search/?keyword="
    const val SITE = "https://stickertop.art/"
    const val CONNECT_FAIL = "服务器连接失败"
    const val EMPTY = "暂无数据"
    const val SEARCH_FAIL = "网络请求失败，请检查网络后重试"
    const val SEARCH_ERROR = "没有找到相关表情，换个关键词试试"
    const val SEARCH_NO_LIST = "没有找到相关表情，换个关键词试试"
    const val SAVE = "保存"
    const val SAVE_DONE = "已保存到 Download/大肥鱼"

    private val img = Regex("(?:data-src|data-original|src)=\"(https?://[^\"]+?\\.(?:png|jpg|jpeg|webp|gif))\"", RegexOption.IGNORE_CASE)
    private val anyImg = Regex("https?://[^\"'\\\\\\s<>]+?\\.(?:png|jpg|jpeg|webp|gif)(?:\\?[^\"'\\\\\\s<>]*)?", RegexOption.IGNORE_CASE)

    fun parseStickers(body: String): List<String> {
        val out = LinkedHashSet<String>()
        for (m in img.findAll(body)) out.add(m.groupValues[1])
        if (out.isEmpty()) for (m in anyImg.findAll(body)) out.add(m.value)
        return out.take(80)
    }

    fun searchUrl(keyword: String): String = SEARCH_API + java.net.URLEncoder.encode(keyword, "UTF-8")

    fun parseSearch(body: String): List<String> {
        val out = LinkedHashSet<String>()
        for (m in anyImg.findAll(body)) {
            val u = m.value.replace("\\/", "/")
            if (!u.contains("logo") && !u.contains("avatar")) out.add(u)
        }
        return out.take(60)
    }

    fun fileName(index: Int): String = "sticker_${System.currentTimeMillis()}_$index.png"
}
