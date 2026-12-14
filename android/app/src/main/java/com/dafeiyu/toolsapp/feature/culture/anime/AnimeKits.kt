package com.dafeiyu.toolsapp.feature.culture.anime

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar

object AnimeRankingKit {
    const val TITLE = "番剧排行"
    val TABS = listOf("周榜", "月榜", "总榜")
    const val URL_BASE = "https://api.agedm.io/v2/rank?year="
    const val EMPTY = "暂无排行数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    val YEARS = (2000..Calendar.getInstance().get(1)).reversed().map { it.toString() }

    data class Row(val no: Int, val title: String, val count: String)

    fun url(year: String): String = URL_BASE + year

    fun parse(body: String): List<List<Row>> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val rank = root.optJSONArray("rank") ?: return emptyList()
        val out = ArrayList<List<Row>>()
        for (i in 0 until rank.length()) {
            val group = rank.optJSONArray(i) ?: continue
            val rows = ArrayList<Row>()
            for (j in 0 until group.length()) {
                val obj = group.optJSONObject(j) ?: continue
                rows.add(
                    Row(
                        no = obj.optInt("NO", j + 1),
                        title = obj.optString("Title"),
                        count = obj.optString("CCnt"),
                    )
                )
            }
            out.add(rows)
        }
        return out
    }
}

/** 番剧更新（api.agedm.io/v2/update?page=&size=30；字段 videos/AID/Title/PicSmall/NewTitle）。 */
object AnimeUpdatesKit {
    const val TITLE = "番剧更新"
    const val EMPTY = "暂无番剧更新"
    const val FAIL = "番剧更新加载失败"
    const val CONNECT_FAIL = "服务器连接失败"

    data class Row(val aid: String, val title: String, val pic: String, val newTitle: String)

    fun url(page: Int, size: Int = 30): String = "https://api.agedm.io/v2/update?page=$page&size=$size"

    fun parse(body: String): Pair<List<Row>, Int> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList<Row>() to 0
        val videos = root.optJSONArray("videos") ?: return emptyList<Row>() to 0
        val total = root.optString("total").toIntOrNull() ?: 0
        val rows = ArrayList<Row>()
        for (i in 0 until videos.length()) {
            val obj = videos.optJSONObject(i) ?: continue
            val aid = obj.optLong("AID").toString()
            val title = obj.optString("Title")
            if (title.isBlank()) continue
            rows.add(Row(aid, title, obj.optString("PicSmall"), obj.optString("NewTitle")))
        }
        return rows to total
    }
}

/** 新番时间表（原屏无接口证据，改用 Bangumi 公开日历，属推断）。 */
object SeasonalAnimeKit {
    const val TITLE = "新番时间表"
    const val URL = "https://api.bgm.tv/calendar"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"

    data class Item(val name: String, val cover: String, val score: String, val airDate: String)
    data class Day(val label: String, val items: List<Item>)

    fun parse(body: String): List<Day> {
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return emptyList()
        val days = ArrayList<Day>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val weekday = obj.optJSONObject("weekday")
            val label = weekday?.optString("cn").orEmpty().ifBlank { "周${i + 1}" }
            val items = ArrayList<Item>()
            val list = obj.optJSONArray("items")
            if (list != null) {
                for (j in 0 until list.length()) {
                    val item = list.optJSONObject(j) ?: continue
                    val images = item.optJSONObject("images")
                    val rating = item.optJSONObject("rating")
                    items.add(
                        Item(
                            name = item.optString("name_cn").ifBlank { item.optString("name") },
                            cover = images?.optString("large").orEmpty().ifBlank { images?.optString("common").orEmpty() },
                            score = rating?.optString("score").orEmpty().takeIf { it.isNotBlank() && it != "0" } ?: "",
                            airDate = item.optString("air_date"),
                        )
                    )
                }
            }
            days.add(Day(label, items))
        }
        return days
    }

    /** bgm.tv 日历接口不可用时展示的离线示例新番表。 */
    private val OFFLINE_TITLES = listOf(
        "夜色下的旅人", "星海食堂", "剑与齿轮", "春日回声",
        "深蓝信号", "山间书房", "疾风球场上", "云端的信",
        "雾港侦探", "小小天文台", "铁道尽头", "冬日序曲",
    )

    fun offline(): List<Day> {
        val pics = com.dafeiyu.toolsapp.feature.news.OfflineContent.PICTURES
        val labels = listOf("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")
        return labels.mapIndexed { d, label ->
            Day(
                label = label,
                items = (0 until 3).map { i ->
                    val idx = (d * 3 + i) % OFFLINE_TITLES.size
                    Item(
                        name = OFFLINE_TITLES[idx] + "（离线示例）",
                        cover = pics[(d + i) % pics.size],
                        score = String.format("%.1f", 8.6 - (d + i) * 0.12),
                        airDate = "2026-01-${5 + d}",
                    )
                },
            )
        }
    }
}

/** 哔哩哔哩番剧排行（api.bilibili.com/pgc/season/rank/v2/list，签名与参数来自 fu0.e）。 */
object BilibiliAnimeRankKit {
    const val TITLE = "哔哩哔哩番剧榜"
    val TABS = listOf("热门", "漫改", "原创", "搞笑", "机战", "萌系")
    const val EMPTY = "暂无排行数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"

    data class Row(val rank: Int, val title: String, val subtitle: String, val cover: String, val score: String, val newEp: String, val url: String)

    fun listUrl(styleId: Int): String {
        val oid = URLEncoder.encode("{\"season_type\":1,\"style_id\":$styleId}", "UTF-8")
        val statistics = URLEncoder.encode("{\"appId\":14,\"platform\":3,\"version\":\"3.20.4\",\"abtest\":\"\"}", "UTF-8")
        val ts = System.currentTimeMillis() / 1000
        return "https://api.bilibili.com/pgc/season/rank/v2/list?appkey=bb3101000e232e27&build=8230800" +
            "&c_locale=zh_CN&channel=master&disable_rcmd=0&from_spmid=pgc.bangumi-tab.function.139416" +
            "&mobi_app=android_i&oid=$oid&platform=android&rank_id=0&s_locale=zh_CN&statistics=$statistics" +
            "&ts=$ts&sign=00000000000000000000000000000000"
    }

    fun parse(body: String): List<Row> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        if (root.optInt("code", 0) != 0) return emptyList()
        val list = root.optJSONObject("data")?.optJSONArray("season_vo_list") ?: return emptyList()
        val rows = ArrayList<Row>()
        for (i in 0 until list.length()) {
            val obj = list.optJSONObject(i) ?: continue
            val ratingRaw = obj.optString("rating")
            val cover = obj.optString("cover").ifEmpty { ratingRaw.takeIf { it.startsWith("http") }.orEmpty() }
            val score = ratingRaw.takeIf { it.isNotBlank() && !it.startsWith("http") }.orEmpty()
            rows.add(
                Row(
                    rank = obj.optInt("rank", i + 1),
                    title = obj.optString("title"),
                    subtitle = obj.optString("subtitle"),
                    cover = cover,
                    score = score,
                    newEp = obj.optJSONObject("new_ep")?.optString("index_show").orEmpty(),
                    url = obj.optString("url"),
                )
            )
        }
        return rows
    }
}
