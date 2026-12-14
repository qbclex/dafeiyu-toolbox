package com.dafeiyu.toolsapp.feature.news.cctv

import com.dafeiyu.toolsapp.feature.news.FeedParse
import com.dafeiyu.toolsapp.feature.news.FeedRow
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.news.OfflineContent

/** 央视新闻：首页与要闻焦点来自新闻频道的公开页面。 */
object CctvKit {
    const val TITLE = "央视新闻"
    const val TAB_HEADLINE = "央视头条"
    const val TAB_FOCUS = "要闻焦点"
    const val READ = "阅读"
    const val REALTIME = "央视网实时要闻"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "下拉或点击重试"

    const val HEADLINE_URL = "https://news.cctv.com/"
    const val FOCUS_URL = "https://news.cctv.com/china/"

    val tabs = listOf(TAB_HEADLINE, TAB_FOCUS)

    fun pageUrl(tab: Int): String = if (tab == 0) HEADLINE_URL else FOCUS_URL

    fun parse(html: String): List<FeedRow> {
        val rows = FeedParse.anchors(html, HEADLINE_URL, 40)
        return rows.map { it.copy(source = "央视网") }
    }

    suspend fun load(tab: Int): Result<List<FeedRow>> =
        NewsNet.get(pageUrl(tab), userAgent = NewsNet.UA_MOBILE, readTimeoutMs = 6_000)
            .map { parse(it).ifEmpty { OfflineContent.feeds("cctv", tab) } }
            .recoverCatching { OfflineContent.feeds("cctv", tab) }
}
