package com.dafeiyu.toolsapp.feature.news.junpin

import com.dafeiyu.toolsapp.feature.news.FeedParse
import com.dafeiyu.toolsapp.feature.news.FeedRow
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.news.OfflineContent

/**
 * 军品志（战甲网）：列表取站点首页锚点，正文按详情页 HTML 去标签。
 * 返回列表 / 数据来源：战甲网 junpin360.com（授权依据待核验）。
 */
object JunpinKit {
    const val TITLE = "军品志"
    const val BASE = "https://www.junpin360.com"
    const val EMPTY = "暂无文章"
    const val FAIL = "服务器连接失败"
    const val RETRY = "换个分类或点击重试"
    const val READ = "阅读"
    const val BODY = "正文"
    const val BACK = "返回列表"
    const val SOURCE = "数据来源：战甲网 junpin360.com"

    fun parse(html: String): List<FeedRow> =
        FeedParse.anchors(html, BASE, 40).map { it.copy(source = "战甲网") }

    fun parseArticle(html: String): String =
        FeedParse.stripTags(html).take(12000)

    suspend fun load(): Result<List<FeedRow>> =
        NewsNet.get(BASE + "/", userAgent = NewsNet.UA_DESKTOP, readTimeoutMs = 6_000)
            .map { parse(it).ifEmpty { OfflineContent.feeds("junpin") } }
            .recoverCatching { OfflineContent.feeds("junpin") }

    suspend fun article(row: FeedRow): Result<String> =
        NewsNet.get(row.link, userAgent = NewsNet.UA_DESKTOP).map { parseArticle(it) }
}
