package com.dafeiyu.toolsapp.feature.recommend.douban

import org.json.JSONObject

/**
 * 影视（豆瓣 rexxar 接口）：首页推荐 / 电影 / 电视剧 / 综艺 / 动画 / 纪实 的片单，
 * 以及筛选与排行榜用的年份、地区、类型、导演、主演等元信息。
 */
object DoubanKit {
    const val EMPTY = "没有找到相关影片，换个条件试试"
    const val EMPTY_HINT = "试试其他筛选条件"
    const val CONNECT_FAIL = "服务器连接失败，请检查网络后重试"

    val TABS = listOf("推荐", "电影", "剧集", "综艺", "动画", "纪实")
    val SORTS = listOf("近期热门", "最新上映", "高分优先")
    val TYPES = listOf(
        "全部类型", "喜剧", "爱情", "动作", "科幻", "悬疑", "犯罪", "惊悚", "冒险", "音乐",
        "历史", "奇幻", "恐怖", "战争", "传记", "歌舞", "武侠", "灾难", "西部", "古装", "家庭", "剧情", "动画",
    )
    val REGIONS = listOf(
        "全部地区", "华语", "欧美", "韩国", "日本", "中国大陆", "美国", "中国香港", "中国台湾",
        "英国", "法国", "德国", "意大利", "西班牙", "印度", "泰国", "俄罗斯", "加拿大",
        "澳大利亚", "爱尔兰", "瑞典", "巴西", "丹麦",
    )

    /** 筛选页的四个频道。 */
    val CATS = listOf("电影", "电视剧", "动画电影", "动画动漫")

    data class Item(
        val title: String,
        val subtitle: String,
        val cover: String,
        val thumb: String,
        val rating: String,
        val url: String,
        val year: String = "",
        val area: String = "",
        val genres: String = "",
        val director: String = "",
        val actors: String = "",
        val episodes: String = "",
    ) {
        val ratingValue: Double get() = rating.toDoubleOrNull() ?: 0.0

        /** 筛选/推荐卡片副标题：年份 / 地区 / 类型。 */
        val shortMeta: String
            get() = listOf(year, area, genres).filter { it.isNotBlank() }.joinToString(" / ")

        /** 排行榜卡片副标题：导演 · 主演。 */
        val crewMeta: String
            get() = buildString {
                if (director.isNotBlank()) append(director)
                if (actors.isNotBlank()) {
                    if (isNotEmpty()) append(" 主演: ")
                    append(actors)
                }
            }.ifBlank { shortMeta }
    }

    /** 片单接口：0 推荐、1 电影、2 剧集、3 综艺、4 动画、5 纪实。 */
    fun listUrl(tab: Int, limit: Int = 24): String = when (tab) {
        0 -> "https://m.douban.com/rexxar/api/v2/movie/suggestion?start=0&count=$limit&new_struct=1&with_review=1&for_mobile=1"
        1 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/movie?start=0&limit=$limit"
        2 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=$limit&category=tv&type=tv"
        3 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=$limit&category=show&type=show"
        4 -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=$limit&category=tv&type=tv_animation"
        else -> "https://m.douban.com/rexxar/api/v2/subject/recent_hot/tv?start=0&limit=$limit&category=tv&type=tv_documentary"
    }

    /** 豆瓣电影 Top250 榜单（排行页）。 */
    fun topUrl(limit: Int = 60): String =
        "https://m.douban.com/rexxar/api/v2/subject_collection/movie_top250/items?os=android&for_mobile=1&start=0&count=$limit"

    /** 筛选频道对应的片单：电影 / 动画电影 → 电影片单，电视剧 → 剧集片单，动画动漫 → 动画片单。 */
    fun baseFeed(cat: String): Int = when (cat) {
        CATS[1] -> 2
        CATS[3] -> 4
        else -> 1
    }

    fun parse(body: String): List<Item> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items")
            ?: root.optJSONArray("subjects")
            ?: root.optJSONArray("subject_collection_items")
            ?: return emptyList()
        val out = ArrayList<Item>(items.length())
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val title = o.optString("title").trim()
            if (title.isEmpty()) continue
            val pic = o.optJSONObject("pic")
            val normal = pic?.optString("normal").orEmpty()
            val large = pic?.optString("large").orEmpty()
            val subtitle = o.optString("card_subtitle").trim()
            val parts = subtitle.split(" / ").map { it.trim() }
            val rating = o.optJSONObject("rating")?.optDouble("value", 0.0) ?: 0.0
            val yearRaw = parts.getOrNull(0).orEmpty()
            out.add(
                Item(
                    title = title,
                    subtitle = subtitle,
                    cover = large.ifBlank { normal },
                    thumb = normal.ifBlank { large },
                    rating = if (rating > 0.0) String.format("%.1f", rating) else "",
                    url = o.optString("url").ifBlank { o.optString("uri") },
                    year = if (yearRaw.length == 4 && yearRaw.all { it.isDigit() }) yearRaw else "",
                    area = parts.getOrNull(1).orEmpty(),
                    genres = parts.getOrNull(2).orEmpty(),
                    director = parts.getOrNull(3).orEmpty(),
                    actors = parts.drop(4).joinToString(" / "),
                    episodes = o.optString("episodes_info").trim(),
                ),
            )
        }
        return out
    }

    /** 「动画电影」频道只保留类型里含「动画」的影片；其余频道原样返回。 */
    fun filterCat(items: List<Item>, cat: String): List<Item> =
        if (cat == CATS[2]) items.filter { it.genres.contains("动画") } else items

    fun filter(items: List<Item>, type: String, region: String): List<Item> {
        var list = items
        if (type != TYPES[0]) list = list.filter { it.genres.contains(type) }
        if (region != REGIONS[0]) list = list.filter { areaMatch(it.area, region) }
        return list
    }

    fun sort(items: List<Item>, sort: Int): List<Item> = when (sort) {
        1 -> items.sortedByDescending { it.year.toIntOrNull() ?: 0 }
        2 -> items.sortedByDescending { it.ratingValue }
        else -> items
    }

    private fun areaMatch(area: String, region: String): Boolean = when (region) {
        "华语" -> area.contains("中国")
        else -> area.contains(region)
    }
}
