package com.dafeiyu.toolsapp.feature.platform.search

import com.dafeiyu.toolsapp.feature.life.LifeRow
import com.dafeiyu.toolsapp.feature.platform.RNet
import org.json.JSONArray
import org.json.JSONObject

/** Bing 图片搜索：壁纸类搜索页共用（WallpaperWallSearch / PicSearch / RetroGameSearch）。 */
object BingImageKit {
    const val TITLE_SUFFIX = "壁纸"

    fun searchUrl(query: String, page: Int = 0): String {
        val offset = page * 35 + 1
        return "https://www.bing.com/images/search?q=" + RNet.encode(query) +
            "&first=$offset&form=HDRSC2&mkt=zh-CN"
    }

    fun parse(html: String, limit: Int = 60): List<String> {
        val out = LinkedHashSet<String>()
        val patterns = listOf(
            Regex("\"murl\":\"(.*?)\""),
            Regex("murl&quot;:&quot;(.*?)&quot;"),
        )
        for (pattern in patterns) {
            for (match in pattern.findAll(html)) {
                var url = match.groupValues[1]
                url = url.replace("\\u0026", "&").replace("\\/", "/").replace("&quot;", "")
                if (url.startsWith("http") && url.length > 20) out += url
                if (out.size >= limit) break
            }
            if (out.size >= limit) break
        }
        return out.toList()
    }

    fun toRows(images: List<String>, source: String): List<LifeRow> =
        images.mapIndexed { index, url ->
            LifeRow("图片 ${index + 1}", source, "点击在浏览器中查看原图", url)
        }
}

/** 漫画之家搜索：zaimanhua v4 API（搜索页接口按其公开路径推断）。 */
object ComicSearchKit {
    const val TITLE = "漫画搜索"
    const val HINT = "输入漫画名 / 作者"
    const val BASE = "https://v4api.zaimanhua.com/app/v1/"
    const val EMPTY = "没有找到匹配的漫画"
    const val FAIL = "搜索失败，请稍后重试"

    data class Hit(val title: String, val cover: String, val author: String, val url: String, val note: String)

    fun searchUrl(keyword: String, page: Int = 1): String =
        BASE + "comic/search?keyword=" + RNet.encode(keyword) + "&page=$page"

    fun parse(body: String): List<Hit> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val out = LinkedHashMap<String, Hit>()
        fun first(o: JSONObject, keys: List<String>): String {
            for (k in keys) {
                val v = o.optString(k, "")
                if (v.isNotBlank() && v != "null") return v
            }
            return ""
        }
        fun walk(value: Any?) {
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
                is JSONObject -> {
                    val title = first(value, listOf("name", "title", "comic_name", "bookName"))
                    val id = first(value, listOf("id", "comic_id", "comicId"))
                    if (title.isNotBlank() && id.isNotBlank() && title.length <= 60) {
                        var cover = first(value, listOf("cover", "pic", "image", "coverUrl", "vertical_cover"))
                        if (cover.startsWith("//")) cover = "https:$cover"
                        val author = first(value, listOf("author", "authors", "author_name"))
                        val tags = first(value, listOf("status", "cat", "type_name", "tags"))
                        val url = first(value, listOf("url", "comic_url", "shareUrl"))
                            .ifBlank { "https://www.zaimanhua.com/comic/$id/" }
                        out.putIfAbsent(
                            title,
                            Hit(title, cover, author, if (url.startsWith("http")) url else "https://www.zaimanhua.com/comic/$id/", tags),
                        )
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) walk(value.opt(keys.next()))
                }
            }
        }
        walk(root)
        return out.values.take(80).toList()
    }
}

/** AniList GraphQL：AnimeHub 浏览与搜索共用（公开接口）。 */
object AniListKit {
    const val ENDPOINT = "https://graphql.anilist.co"
    const val TITLE_BROWSE = "AnimeHub 浏览"
    const val TITLE_SEARCH = "AnimeHub 搜索"
    const val HINT = "输入番剧名"
    const val EMPTY = "没有找到匹配的番剧"
    const val FAIL = "AnimeHub 数据获取失败"

    data class Hit(
        val title: String,
        val native: String,
        val cover: String,
        val url: String,
        val format: String,
        val episodes: Int,
        val score: Int,
    )

    fun query(search: String, page: Int = 1): String {
        val sort = if (search.isBlank()) "[TRENDING_DESC,POPULARITY_DESC]" else "[SEARCH_MATCH]"
        val arg = if (search.isBlank()) "" else "search:\"${search.replace("\"", "\\\"")}\","
        return "query { Page(page:$page, perPage:30) { media(${arg}type:ANIME, sort:$sort) { " +
            "title { romaji native } coverImage { large } siteUrl format episodes averageScore } } }"
    }

    fun parse(body: String): List<Hit> = runCatching {
        val page = JSONObject(body).optJSONObject("data")?.optJSONObject("Page") ?: return emptyList()
        val media = page.optJSONArray("media") ?: return emptyList()
        val out = ArrayList<Hit>()
        for (i in 0 until media.length()) {
            val o = media.optJSONObject(i) ?: continue
            val title = o.optJSONObject("title")
            val name = title?.optString("romaji").orEmpty().ifBlank { title?.optString("native").orEmpty() }
            if (name.isBlank()) continue
            out += Hit(
                title = name,
                native = title?.optString("native").orEmpty(),
                cover = o.optJSONObject("coverImage")?.optString("large").orEmpty(),
                url = o.optString("siteUrl"),
                format = o.optString("format"),
                episodes = o.optInt("episodes", 0),
                score = o.optInt("averageScore", 0),
            )
        }
        out
    }.getOrDefault(emptyList())

    fun rows(hits: List<Hit>): List<LifeRow> = hits.map {
        LifeRow(
            it.title,
            listOf(it.native, it.format, if (it.episodes > 0) "${it.episodes} 话" else "", if (it.score > 0) "★ ${it.score}" else "")
                .filter { s -> s.isNotBlank() }.joinToString(" · "),
            if (it.native.isNotBlank()) it.native else "",
            it.url,
        )
    }
}

/** 猫咪喂食估算：RER × 阶段 / 活动系数（kk1 证据文案）。 */
object CatFeedKit {
    const val TITLE = "猫咪喂食估算"
    val STAGES = listOf("幼猫", "成年", "绝育成年", "老年", "减肥")
    val ACTIVITY = listOf("室内少动", "普通", "活泼")
    const val WEIGHT_HINT = "体重（kg）"
    const val RESULT_TITLE = "建议日喂食量"
    const val NOTE = "估算仅供参考，不能替代兽医营养建议。"
    val ADVICE = listOf(
        "减肥不要低于基础代谢太多，也不要突然断食。",
        "老年猫更要保证饮水和定期称重，瘦得太快需要检查。",
        "幼猫生长快，建议少量多餐，并使用生长发育配方。",
        "绝育后更容易发胖，优先看腰线和体重变化，而不是一次喂满碗。",
    )

    fun rer(kg: Double): Double = 70.0 * Math.pow(kg.coerceIn(0.5, 12.0), 0.75)

    fun factor(stage: Int, activity: Int): Double {
        val base = when (stage) {
            0 -> 2.5
            2 -> 1.1
            3 -> 1.1
            4 -> 0.8
            else -> 1.2
        }
        val extra = when (activity) {
            0 -> -0.1
            2 -> 0.15
            else -> 0.0
        }
        return (base + extra).coerceAtLeast(0.6)
    }

    fun grams(kg: Double, stage: Int, activity: Int): Int = (rer(kg) * factor(stage, activity)).toInt()

    fun advice(stage: Int): String = when (stage) {
        0 -> ADVICE[2]
        2 -> ADVICE[3]
        3 -> ADVICE[1]
        4 -> ADVICE[0]
        else -> "按体重与活动量微调，腰线清晰比固定克数更重要。"
    }
}

/** Artificial Analysis 免费语言模型榜（x-api-key 为客户端内置证据值）。 */
object ModelLeaderboardKit {
    const val TITLE = "AI 模型榜单"
    const val SOURCE_NOTE =
        "数据来源于 Artificial Analysis（artificialanalysis.ai），仅作 MD3E 界面示范，版权归数据方所有。API 每日请求上限 100 次，若加载失败请次日再试。"
    const val API_KEY = "aa_SaakFjMMGXWIMwGZUwhNmmwuvyDAbwoA"
    const val FAIL = "排行榜获取失败，请稍后重试"

    data class Row(
        val company: String,
        val name: String,
        val intelligence: Double,
        val inputPrice: Double,
        val outputPrice: Double,
        val speed: Double,
        val latency: Double,
        val coding: Double,
        val agentic: Double,
    )

    data class Page(val rows: List<Row>, val hasMore: Boolean)

    fun url(page: Int): String = "https://artificialanalysis.ai/api/v2/language/models/free?page=$page"

    fun headers(): Map<String, String> = mapOf("x-api-key" to API_KEY, "Accept" to "application/json")

    fun parse(body: String): Page? = runCatching {
        val root = JSONObject(body)
        val data = root.optJSONArray("data") ?: return null
        val rows = ArrayList<Row>()
        for (i in 0 until data.length()) {
            val o = data.optJSONObject(i) ?: continue
            val name = o.optString("name").ifBlank { o.optString("slug") }
            if (name.isBlank()) continue
            val creator = o.opt("model_creator")
            val company = when (creator) {
                is JSONObject -> creator.optString("name")
                is String -> creator
                else -> ""
            }
            val eval = o.optJSONObject("evaluations")
            val price = o.optJSONObject("pricing")
            rows += Row(
                company = company,
                name = name,
                intelligence = eval?.optDouble("artificial_analysis_intelligence_index", 0.0) ?: 0.0,
                inputPrice = price?.optDouble("price_1m_input_tokens", 0.0) ?: 0.0,
                outputPrice = price?.optDouble("price_1m_output_tokens", 0.0) ?: 0.0,
                speed = o.optDouble("median_output_tokens_per_second", 0.0),
                latency = o.optDouble("median_time_to_first_answer_token_seconds", 0.0),
                coding = eval?.optDouble("artificial_analysis_coding_index", 0.0) ?: 0.0,
                agentic = eval?.optDouble("artificial_analysis_agentic_index", 0.0) ?: 0.0,
            )
        }
        val more = root.optJSONObject("pagination")?.optBoolean("has_more", false) ?: false
        Page(rows, more)
    }.getOrNull()

    fun money(value: Double): String = if (value <= 0.0) "—" else "$" + String.format("%.2f", value)
}

/** AI 搜索：聚合 AI 时讯与 AI 模型榜，按关键词过滤。 */
object AiSearchKit {
    const val TITLE = "AI 搜索"
    const val HINT = "搜索 AI 模型 / 时讯"
    const val EMPTY = "没有找到匹配的 AI 内容"
    const val FAIL = "AI 数据获取失败"

    data class Hit(val title: String, val subtitle: String, val body: String, val link: String)

    fun newsHits(query: String): List<Hit> = runCatching {
        val body = RNet.get("https://aihot.virxact.com/api/public/items?mode=all").getOrThrow()
        val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
        val out = ArrayList<Hit>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val title = o.optString("title")
            if (title.isBlank()) continue
            if (query.isNotBlank() && !title.contains(query, true) &&
                !o.optString("summary").contains(query, true)
            ) continue
            out += Hit(title, "AI 时讯 · " + o.optString("source"), o.optString("summary"), o.optString("url"))
        }
        out
    }.getOrDefault(emptyList())

    fun modelHits(query: String): List<Hit> {
        if (query.isBlank()) return emptyList()
        return runCatching {
            val body = RNet.get("https://aitier.net/api/models").getOrThrow()
            val root = JSONObject(body)
            val array = root.optJSONArray("models") ?: root.optJSONArray("data") ?: JSONArray()
            val out = ArrayList<Hit>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val name = o.optString("name").ifBlank { o.optString("id") }
                if (name.isBlank() || !name.contains(query, true)) continue
                out += Hit(name, "AI 模型 · " + o.optString("provider").ifBlank { o.optString("org") }, "", "https://aitier.net")
            }
            out
        }.getOrDefault(emptyList())
    }
}
