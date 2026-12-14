package com.dafeiyu.toolsapp.feature.news.mmnews

import com.dafeiyu.toolsapp.feature.news.FeedParse
import com.dafeiyu.toolsapp.feature.news.FeedRow
import com.dafeiyu.toolsapp.feature.news.OfflineContent

/**
 * 另有无标题兜底。接口域名未保留，联网加载进入失败态。
 */
object MmNewsKit {
    const val TITLE = "美漫新闻"
    const val EMPTY = "暂无新闻"
    const val FAIL = "服务器连接失败"
    const val RETRY = "下拉或点击重试"
    const val RELOAD = "重新加载"
    const val UNTITLED = "无标题"

    fun parse(payload: String): List<FeedRow> {
        val rows = FeedParse.generic(payload)
        if (rows.isNotEmpty()) return rows
        val summary = FeedParse.summaryOnly(payload)
        return if (summary.isBlank()) emptyList() else listOf(FeedRow(title = UNTITLED, summary = summary))
    }

    fun load(): Result<List<FeedRow>> =
        Result.success(OfflineContent.feeds("mmnews"))
}
