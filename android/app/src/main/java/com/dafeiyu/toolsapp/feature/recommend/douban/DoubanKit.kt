package com.dafeiyu.toolsapp.feature.recommend.douban

import org.json.JSONObject

/** 影视（zw6 证据：豆瓣 rexxar/frodo 接口、推荐/电影/剧集/综艺/动画/纪实、排序与类型地区筛选）。 */
object DoubanKit {
    const val TITLE = "影视"
    val TABS = listOf("推荐", "电影", "剧集", "综艺", "动画", "纪实")
    val SORTS = listOf("近期热门", "最新上映", "高分优先")
    val TYPES = listOf("全部类型", "喜剧", "爱情", "动作", "科幻", "悬疑", "犯罪", "惊悚", "冒险", "音乐", "历史", "奇幻", "恐怖", "战争", "传记", "歌舞", "武侠", "灾难", "西部", "古装", "家庭", "剧情")
    val REGIONS = listOf("全部地区", "华语", "欧美", "韩国", "日本", "中国大陆", "美国", "中国香港", "中国台湾", "英国", "法国", "德国", "意大利", "西班牙", "印度", "泰国", "俄罗斯", "加拿大", "澳大利亚", "爱尔兰", "瑞典", "巴西", "丹麦")
    const val EMPTY = "未搜索到结果"
    const val EMPTY_HINT = "试试其他筛选条件"
    const val CONNECT_FAIL = "服务器连接失败"

    data class Item(
        val title: String,
        val subtitle: String,
        val cover: String,
        val rating: String,
        val url: String,
    )

    fun listUrl(tab: Int): String = when (tab) {
        0 -> "https://m.douban.com/rexxar/api/v2/movie/suggestion?start=0&count=24&new_struct=1&with_review=1&for_mobile=1"
        1 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/movie?start=0&limit=24"
        2 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=24&category=tv&type=tv"
        3 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=24&category=show&type=show"
        4 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=24&category=tv&type=tv_animation"
        else -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=24&category=tv&type=tv_documentary"
    }

    fun parse(body: String): List<Item> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: root.optJSONArray("subjects") ?: return emptyList()
        val out = ArrayList<Item>(items.length())
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val title = o.optString("title")
            if (title.isBlank()) continue
            val pic = o.optJSONObject("pic")
            val cover = pic?.optString("large").orEmpty().ifBlank { pic?.optString("normal").orEmpty() }
            val rating = o.optJSONObject("rating")?.optDouble("value", 0.0) ?: 0.0
            out.add(
                Item(
                    title = title,
                    subtitle = o.optString("card_subtitle"),
                    cover = cover,
                    rating = if (rating > 0.0) String.format("%.1f", rating) else "",
                    url = o.optString("url").ifBlank { o.optString("sharing_url") },
                ),
            )
        }
        return out
    }

    fun filter(items: List<Item>, type: String, region: String): List<Item> {
        var list = items
        if (type != TYPES[0]) list = list.filter { it.subtitle.contains(type) }
        if (region != REGIONS[0]) list = list.filter { it.subtitle.contains(region) }
        return list
    }

    fun sort(items: List<Item>, sort: Int): List<Item> = when (sort) {
        2 -> items.sortedByDescending { it.rating.toDoubleOrNull() ?: 0.0 }
        else -> items
    }
}
