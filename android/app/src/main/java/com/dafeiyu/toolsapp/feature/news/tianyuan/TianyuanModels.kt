package com.dafeiyu.toolsapp.feature.news.tianyuan

import com.dafeiyu.toolsapp.feature.news.FeedParse
import com.dafeiyu.toolsapp.feature.news.FeedRow
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.news.OfflineContent
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 接口：/api/global/winrate、/api/hero/analysis、/api/hero/trends、
 * /api/detail/specifyheroperiod（本屏只用首个全局胜率接口做列表）。
 */
object TianyuanKit {
    const val TITLE = "天元之奕"
    const val EMPTY = "当前条件暂无数据"
    const val EMPTY_HINT = "请切换筛选条件或数据日期"
    const val DATE_LABEL = "数据日期："
    const val FAIL = "服务器连接失败"
    const val QUERY = "查询"
    const val BASE = "https://tianyuanzhiyi.com"
    const val WINRATE_URL = "$BASE/api/global/winrate"

    val rounds = listOf("全部轮次", "第一轮 (1-3楼)", "第二轮 (4-5楼)")
    val ranks = listOf("巅峰千强", "顶端排位", "巅峰1350+", "全分段")
    val lanes = listOf("全部", "对抗路", "打野", "中路", "发育路", "游走")
    val equips = listOf("攻击", "法术", "防御", "鞋子", "辅助")
    val areas = listOf("安卓Q", "苹果Q", "安卓V", "苹果V", "Q区平均", "V区平均", "QV平均")
    val medals = listOf("国1", "国10", "国50", "国100")
    val sorts = listOf("默认排名", "按胜率", "按出场", "按禁用", "按KDA", "按巅峰分", "按出场率", "按合成顺位")

    data class Query(
        val round: Int = 0,
        val rank: Int = 0,
        val lane: Int = 0,
        val equip: Int = 0,
        val area: Int = 0,
        val medal: Int = 0,
        val sort: Int = 0,
    )

    fun today(): String = SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(Date())

    fun url(query: Query): String {
        fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
        return WINRATE_URL +
            "?round=" + enc(rounds[query.round]) +
            "&rank=" + enc(ranks[query.rank]) +
            "&lane=" + enc(lanes[query.lane]) +
            "&equip=" + enc(equips[query.equip]) +
            "&area=" + enc(areas[query.area]) +
            "&medal=" + enc(medals[query.medal]) +
            "&sort=" + enc(sorts[query.sort])
    }

    fun parse(payload: String): List<FeedRow> = FeedParse.generic(payload, 50)

    suspend fun load(query: Query): Result<List<FeedRow>> =
        NewsNet.get(url(query), userAgent = NewsNet.UA_MOBILE, readTimeoutMs = 6_000)
            .map { parse(it).ifEmpty { OfflineContent.feeds("tianyuan", query.lane + query.sort) } }
            .recoverCatching { OfflineContent.feeds("tianyuan", query.lane + query.sort) }
}
