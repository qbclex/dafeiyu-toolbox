package com.dafeiyu.toolsapp.feature.culture.novel

import org.json.JSONObject
import java.net.URLEncoder

/**
 * 小说热榜（q08 / ni0）：m.sm.cn Novelnew.home。
 * 请求参数 gender=男频/女频，cate=分类（全部为空串），rank=榜单代码；
 * 数据路径 data.res.hits.hit.item.novel_list.novel_item[]。
 */
object NovelHotListKit {
    const val TITLE = "小说热榜"
    const val BASE = "https://m.sm.cn/api/rest?method=Novelnew.home&format=json&schema=v2"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val REFRESH = "刷新"
    const val GENDER_MALE = "男频"
    const val GENDER_FEMALE = "女频"
    const val ALL = "全部"
    const val STATUS_DEFAULT = "连载"

    val MALE_CATEGORIES = listOf("全部", "玄幻", "武侠", "仙侠", "奇幻", "科幻", "都市", "历史", "军事", "游戏", "体育", "灵异悬疑", "轻小说", "同人")
    val FEMALE_CATEGORIES = listOf("全部", "现言", "古言", "幻言", "纯爱", "同人", "校园")
    val RANKS = listOf(
        "热搜榜" to "rank_hot",
        "好评榜" to "rank_good",
        "蹿升榜" to "rank_increase",
        "完结榜" to "rank_finish",
        "新书榜" to "rank_new",
        "勤更榜" to "rank_update",
    )

    data class Book(
        val title: String,
        val author: String,
        val description: String,
        val icon: String,
        val url: String,
        val status: String,
        val score: String,
        val tag: String,
        val tagLabel: String,
        val hotLabel: String,
        val hhHot: String,
    )

    fun url(gender: String, category: String, rankCode: String): String {
        val cate = if (category == ALL) "" else category
        return BASE +
            "&gender=" + URLEncoder.encode(gender, "UTF-8") +
            "&cate=" + URLEncoder.encode(cate, "UTF-8") +
            "&rank=" + URLEncoder.encode(rankCode, "UTF-8")
    }

    fun parse(body: String): List<Book> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val list = root.optJSONObject("data")
            ?.optJSONObject("res")
            ?.optJSONObject("hits")
            ?.optJSONObject("hit")
            ?.optJSONObject("item")
            ?.optJSONObject("novel_list")
            ?.optJSONArray("novel_item")
            ?: return emptyList()
        val out = ArrayList<Book>()
        for (i in 0 until list.length()) {
            val obj = list.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim()
            if (title.isEmpty()) continue
            out.add(
                Book(
                    title = title,
                    author = obj.optString("author", "").trim(),
                    description = obj.optString("description", "").trim(),
                    icon = obj.optString("icon", ""),
                    url = obj.optString("url", ""),
                    status = obj.optString("status", ""),
                    score = obj.optString("mark_score", ""),
                    tag = obj.optString("tag", ""),
                    tagLabel = obj.optString("tag_label", ""),
                    hotLabel = obj.optString("hot_label", ""),
                    hhHot = obj.optString("hh_hot", ""),
                )
            )
        }
        return out
    }
}
