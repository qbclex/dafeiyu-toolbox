package com.dafeiyu.toolsapp.feature.culture.rss

import com.dafeiyu.toolsapp.feature.files.rss.RssKit
import com.dafeiyu.toolsapp.feature.news.FeedRow
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.news.OfflineContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 科技快讯 / 电竞资讯：原屏为 RSS 阅读器内嵌入口（f3a 路由跳转证据），
 * 此处以内置订阅源复现（订阅地址为推断）。
 */
object RssPresetKit {
    data class Feed(val name: String, val url: String)

    const val SCIENCE_TITLE = "科技快讯"
    const val ESPORTS_TITLE = "电竞资讯"
    const val EMPTY = "暂无资讯"
    const val FAIL = "刷新失败：网络或解析错误"
    const val RETRY = "刷新"

    val SCIENCE_FEEDS = listOf(
        Feed("果壳", "https://www.guokr.com/rss/"),
        Feed("科学网", "http://news.sciencenet.cn/xml/news.aspx?news=0"),
        Feed("环球科学", "https://www.huanqiukexue.com/feed"),
    )

    val ESPORTS_FEEDS = listOf(
        Feed("Dot Esports", "https://dotesports.com/feed"),
        Feed("HLTV", "https://www.hltv.org/rss/news"),
        Feed("ESPN 电竞", "https://www.espn.com/espn/rss/esports/news"),
    )

    suspend fun load(feed: Feed, index: Int, theme: String): Result<List<FeedRow>> = withContext(Dispatchers.IO) {
        val fallback = OfflineContent.feeds(theme, index)
        val xml = runCatching {
            NewsNet.get(feed.url, readTimeoutMs = 2_000, connectTimeoutMs = 2_000).getOrThrow()
        }.getOrNull() ?: return@withContext Result.success(fallback)
        Result.success(
            runCatching {
                RssKit.parseFeed(xml, "preset$index").map { article ->
                    FeedRow(
                        title = article.title,
                        summary = article.summary.take(200),
                        body = article.contentHtml,
                        source = feed.name,
                        time = RssKit.relativeTime(System.currentTimeMillis(), article.publishedAt),
                        link = article.link,
                    )
                }
            }.getOrDefault(emptyList()).ifEmpty { fallback }
        )
    }
}
