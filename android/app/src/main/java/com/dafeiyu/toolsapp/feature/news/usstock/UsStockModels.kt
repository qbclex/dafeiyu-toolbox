package com.dafeiyu.toolsapp.feature.news.usstock

import com.dafeiyu.toolsapp.feature.news.FeedRow
import com.dafeiyu.toolsapp.feature.news.OfflineContent

/**
 * （"✦ FINEWS 美股盘后日报" / " · 次日更新" / 日期正则
 * FiNews\s*美股日报\s*[·•]\s*(\d{4}-\d{2}-\d{2})），接口域名未保留。
 */
object UsStockKit {
    const val TITLE = "✦ FINEWS 美股盘后日报"
    const val SUBTITLE = " · 次日更新"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"

    private val dateByTitle = Regex("""FiNews\s*美股日报\s*[·•]\s*(\d{4}-\d{2}-\d{2})""")

    fun dateOf(text: String): String = dateByTitle.find(text)?.groupValues?.get(1) ?: ""

    fun load(): Result<List<FeedRow>> =
        Result.success(OfflineContent.feeds("usstock"))
}
