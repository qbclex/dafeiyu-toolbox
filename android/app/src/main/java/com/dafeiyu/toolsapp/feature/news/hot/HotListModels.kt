package com.dafeiyu.toolsapp.feature.news.hot

import com.dafeiyu.toolsapp.feature.news.OfflineContent
import org.json.JSONArray
import org.json.JSONObject

/**
 * 聚合热榜 —— `d65`：18 个平台的热搜接口与原站地址逐字固化，
 * 响应结构因平台而异，这里用通用提取器收集标题与热度字段。
 */
object HotListKit {
    data class Platform(
        val name: String,
        val api: String,
        val site: String,
        val headers: Map<String, String> = emptyMap(),
        val mobile: Boolean = false,
    )

    data class Entry(val title: String, val heat: String?)

    const val TITLE = "聚合热榜"
    const val HEADLINE = " · 榜首热议"
    const val FAIL = "热搜加载失败"
    const val OPEN = "打开原站"

    /** 平台接口不可达时的离线示例热榜。 */
    fun offline(): List<Entry> = OfflineContent.feeds("hotlist").map { Entry(it.title, it.time) }

    val platforms: List<Platform> = listOf(
        Platform("微博", "https://weibo.com/ajax/side/hotSearch", "https://www.weibo.com/"),
        Platform("抖音", "https://aweme.snssdk.com/aweme/v1/hot/search/list/?&source=3", "https://so-landing.douyin.com/landings/hotlist/"),
        Platform(
            "哔哩哔哩",
            "https://api.bilibili.com/x/web-interface/ranking/v2?type=all",
            "https://www.bilibili.com/",
            mapOf(
                "cookie" to "buvid3=49174264-463C-D5A1-EB78-4DEB7309C39311143infoc; b_nut=1770540311",
                "origin" to "https://www.bilibili.com",
            ),
        ),
        Platform("知乎", "https://api.zhihu.com/topstory/hot-list", "https://www.zhihu.com/"),
        Platform("百度", "https://top.baidu.com/api/board?platform=wise&tab=realtime", "https://www.baidu.com/"),
        Platform("贴吧", "https://tieba.baidu.com/hottopic/browse/topicList", "https://tieba.baidu.com/"),
        Platform("头条", "https://www.toutiao.com/hot-event/hot-board/?origin=toutiao_pc", "https://www.toutiao.com/"),
        Platform("必应", "https://www.bing.com/hp/api/v1/carousel?&format=json&ecount=50", "https://www.bing.com/"),
        Platform(
            "夸克",
            "https://iflow.quark.cn/iflow/api/v1/article/aggregation?aggregation_id=16665090098771297825&count=50",
            "https://123.quark.cn/",
        ),
        Platform("澎湃", "https://cache.thepaper.cn/contentapi/wwwIndex/rightSidebar", "https://www.thepaper.cn/"),
        Platform("腾讯", "https://r.inews.qq.com/gw/event/hot_ranking_list", "https://news.qq.com/"),
        Platform("网易", "https://m.163.com/fe/api/hot/news/flow", "https://news.163.com/"),
        Platform(
            "新浪",
            "https://interface.sina.cn/app.news/today_news.d.json?conf=page&order=desc&page=1&custom=%7B%22content_tag_id%22:%22%E7%83%AD%E9%97%A8,%E5%9B%BD%E9%99%85,%E6%97%B6%E6%94%BF,%E8%B4%A2%E7%BB%8F,%E7%A7%91%E6%8A%80,%E5%86%9B%E4%BA%8B,AI%22%7D&pageType=newsFlashv2",
            "https://sinanews.sina.cn/today/24news.d.html",
        ),
        Platform("财联社", "https://www.cls.cn/api/cache?name=telegraph", "https://www.cls.cn/"),
        Platform("华尔街", "https://api-one-wscn.awtmt.com/apiv1/content/lives?channel=global-channel&limit=50", "https://wallstreetcn.com/"),
        Platform("虎嗅", "https://moment-api.huxiu.com/web-v3/moment/feed?platform=www", "https://www.huxiu.com/"),
        Platform("搜狗", "https://so.html5.qq.com/landingpage/api/hotlist", "https://m.sogou.com/"),
        Platform("360热搜", "https://ranks.hao.360.com/mbsug-api/hotnewsquery?type=news&realhot_limit=50", "https://hao.360.com/"),
    )

    private val titleKeys = listOf("title", "word", "name", "query", "content", "hot_word", "keyword", "note", "topic")
    private val heatKeys = listOf("hot", "hotValue", "hot_value", "score", "heat", "num", "read_num", "view_num", "index")

    fun emptyText(platform: String): String = "暂无 $platform 热搜数据"

    fun parse(payload: String, limit: Int = 30): List<Entry> {
        val root = runCatching { JSONObject(payload) }.getOrNull()
        val array = runCatching { JSONArray(payload) }.getOrNull()
        val out = LinkedHashMap<String, Entry>()
        fun visit(value: Any?) {
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) visit(value.opt(i))
                is JSONObject -> {
                    var title: String? = null
                    for (key in titleKeys) {
                        val text = value.optString(key, "")
                        if (text.isNotBlank() && text.length in 2..120 && text.any { !it.isDigit() }) {
                            title = text.trim()
                            break
                        }
                    }
                    if (title != null) {
                        var heat: String? = null
                        for (key in heatKeys) {
                            if (value.has(key) && !value.isNull(key)) {
                                heat = value.optString(key, "").takeIf { it.isNotBlank() && it.length <= 16 }
                                break
                            }
                        }
                        out.putIfAbsent(title, Entry(title, heat))
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) visit(value.opt(keys.next()))
                }
            }
        }
        if (array != null) visit(array) else if (root != null) visit(root)
        return out.values.take(limit)
    }
}
