package com.dafeiyu.toolsapp.feature.news.jiyao

import com.dafeiyu.toolsapp.feature.news.FeedRow
import com.dafeiyu.toolsapp.feature.news.OfflineContent
import org.json.JSONObject

/**
 * 纪妖：志异传说内容。APK 中保留了四个栏目的解析键（code / data.list /
 * custom_id / title / brief / date_nl / date_year / category），但未包含接口域名，
 * 因此联网加载在证据缺失时进入失败态，解析逻辑按保留键实现。
 */
object JiyaoKit {
    const val TITLE = "纪妖"
    const val FAIL = "服务器连接失败"
    const val EMPTY = "暂无数据"
    const val FOOTER = "本功能由纪妖app官方提供。"
    const val ORIGIN_LABEL = "原典"
    const val PROVIDER_LABEL = "服务提供方"

    val tabs = listOf("岁时志异", "百妖图鉴", "文化考据", "志怪故事")

    fun parse(payload: String): List<FeedRow> {
        val root = runCatching { JSONObject(payload) }.getOrNull() ?: return emptyList()
        if (root.optInt("code", -1) != 1) return emptyList()
        val list = root.optJSONObject("data")?.optJSONArray("list") ?: return emptyList()
        val out = ArrayList<FeedRow>(list.length())
        for (i in 0 until list.length()) {
            val o = list.optJSONObject(i) ?: continue
            val title = o.optString("title").trim()
            if (title.isBlank()) continue
            val date = listOf(o.optString("date_year"), o.optString("date_nl"))
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            out += FeedRow(
                title = title,
                summary = o.optString("brief").take(300),
                body = o.optString("brief").take(4000),
                source = o.optString("category"),
                time = date,
            )
            if (out.size >= 60) break
        }
        return out
    }

    fun load(tab: Int): Result<List<FeedRow>> =
        Result.success(OfflineContent.feeds("jiyao", tab))
}
