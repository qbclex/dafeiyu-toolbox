package com.dafeiyu.toolsapp.feature.lab.comic

import org.json.JSONArray
import org.json.JSONObject

/**
 * 漫画之家（d22 证据：zaimanhua v4 接口）
 * - 漫画：comic/recommend/index → 分组 category_id/title/horizontal/data[]
 * - 小说：novel/recommend → data.recommendList[] 同构
 * - 资讯：news/category → data.cateList[]；news/list/{id}/3/{page} → data.newsList[]
 * 条目 url 仅 launch_type==7 时有效，否则回填 v3 article/show/{id}.html。
 */
object ComicHomeKit {
    const val TITLE = "漫画之家"
    const val BASE = "https://v4api.zaimanhua.com/app/v1/"
    const val COMIC_PATH = "comic/recommend/index"
    const val NOVEL_PATH = "novel/recommend"
    const val NEWS_CATEGORY_PATH = "news/category"
    const val TAB_COMIC = "漫画"
    const val TAB_NEWS = "资讯"
    const val TAB_NOVEL = "轻小说"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val REFRESH = "刷新"
    const val LOAD_MORE = "加载更多"
    const val ARTICLE_URL = "https://v3api.zaimanhua.com/v3/article/show/"

    data class Category(val id: Long, val name: String)
    data class Book(
        val id: Long,
        val title: String,
        val cover: String,
        val author: String,
        val tags: List<String>,
        val status: String,
        val url: String,
    )
    data class Group(val categoryId: Long, val title: String, val horizontal: Boolean, val books: List<Book>)
    data class News(
        val id: Long,
        val time: Long,
        val title: String,
        val pic: String,
        val intro: String,
        val nick: String,
        val url: String,
    )
    data class NewsPage(val items: List<News>, val hasMore: Boolean)

    fun comicUrl(): String = BASE + COMIC_PATH
    fun novelUrl(): String = BASE + NOVEL_PATH
    fun newsCategoryUrl(): String = BASE + NEWS_CATEGORY_PATH
    fun newsUrl(categoryId: Long, page: Int): String =
        BASE + "news/list/" + categoryId + "/" + (if (categoryId == 0L) 2 else 3) + "/" + page

    private fun normalize(url: String): String = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("http://") -> "https://" + url.removePrefix("http://")
        else -> url
    }

    private fun tags(o: JSONObject): List<String> {
        val arr = o.optJSONArray("tag") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i)
            if (v.isNotBlank()) out.add(v)
        }
        return out
    }

    fun parseGroups(body: String): List<Group>? = runCatching {
        val root = JSONObject(body)
        val data = root.optJSONObject("data")
        val arr: JSONArray = when {
            root.optJSONArray("data") != null -> root.getJSONArray("data")
            data?.optJSONArray("recommendList") != null -> data.getJSONArray("recommendList")
            else -> return null
        }
        if (arr.length() == 0) return null
        val groups = ArrayList<Group>()
        for (i in 0 until arr.length()) {
            val g = arr.optJSONObject(i) ?: continue
            val list = g.optJSONArray("data") ?: continue
            val books = ArrayList<Book>()
            for (j in 0 until list.length()) {
                val o = list.optJSONObject(j) ?: continue
                val title = o.optString("title")
                if (title.isBlank()) continue
                val id = o.optLong("obj_id", o.optLong("id", 0L))
                val author = o.optString("authors").ifBlank {
                    o.optString("author").ifBlank { o.optString("sub_title") }
                }
                val url = o.optString("url").ifBlank { if (id > 0) ARTICLE_URL + id + ".html" else "" }
                books.add(
                    Book(
                        id = id,
                        title = title,
                        cover = normalize(o.optString("cover")),
                        author = author,
                        tags = tags(o),
                        status = o.optString("status"),
                        url = normalize(url),
                    )
                )
            }
            if (books.isNotEmpty()) {
                groups.add(
                    Group(
                        categoryId = g.optLong("category_id", 0L),
                        title = g.optString("title"),
                        horizontal = g.optInt("horizontal", 0) == 1,
                        books = books,
                    )
                )
            }
        }
        groups
    }.getOrNull()

    fun parseNewsCategories(body: String): List<Category> {
        return runCatching {
            val arr = JSONObject(body).optJSONObject("data")?.optJSONArray("cateList") ?: return emptyList()
            val out = ArrayList<Category>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(Category(o.optLong("id", 0L), o.optString("name")))
            }
            out
        }.getOrDefault(emptyList())
    }

    fun parseNewsPage(body: String): NewsPage? = runCatching {
        val arr = JSONObject(body).optJSONObject("data")?.optJSONArray("newsList") ?: return null
        val out = ArrayList<News>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optLong("article_id", 0L)
            if (id <= 0) continue
            out.add(
                News(
                    id = id,
                    time = o.optLong("create_time", 0L),
                    title = o.optString("title"),
                    pic = normalize(o.optString("row_pic_url")),
                    intro = o.optString("intro"),
                    nick = o.optString("nickname"),
                    url = normalize(o.optString("page_url")).ifBlank { ARTICLE_URL + id + ".html" },
                )
            )
        }
        if (out.isEmpty() && arr.length() == 0) return NewsPage(emptyList(), false)
        NewsPage(out, arr.length() >= 20)
    }.getOrNull()

    /** 接口不可用时展示的离线示例，保证漫画/资讯/轻小说三页都有可浏览内容。 */
    private val OFFLINE_BOOKS = listOf(
        "平安浪漫传：说谎是姬君的第一步", "魔女与佣兵", "变种剑士只想慵懒度日",
        "义妹生活", "超法规的かえる", "山间的书屋",
    )
    private val OFFLINE_AUTHORS = listOf("松田志乃ぶ", "ジェームズ・リッチマン", "赤城大空", "三河ごーすと")
    private val OFFLINE_NEWS_TITLES = listOf(
        "冬季新刊连载阵容公布", "创作者访谈：分镜与叙事节奏", "动画化企划最新动态",
        "数字漫画阅读趋势观察", "冬季漫展亮点速递", "连载周年纪念特辑",
    )

    private val PICTURES = com.dafeiyu.toolsapp.feature.news.OfflineContent.PICTURES

    fun offlineGroups(tab: Int): List<Group> {
        val offset = if (tab == 2) 3 else 0
        return listOf(
            Group(1L, "轮番图", true, OFFLINE_BOOKS.take(4).mapIndexed { i, title ->
                Book(100L + i, title, PICTURES[(i + offset) % PICTURES.size],
                    OFFLINE_AUTHORS[i % OFFLINE_AUTHORS.size], listOf("奇幻", "连载"), "连载中",
                    ARTICLE_URL + (100L + i) + ".html")
            }),
            Group(2L, "最新更新", true, OFFLINE_BOOKS.drop(2).mapIndexed { i, title ->
                Book(200L + i, title, PICTURES[(i + 4 + offset) % PICTURES.size],
                    OFFLINE_AUTHORS[(i + 1) % OFFLINE_AUTHORS.size], listOf("轻小说"), "连载中",
                    ARTICLE_URL + (200L + i) + ".html")
            }),
        )
    }

    fun offlineCategories(): List<Category> = listOf(
        Category(1L, "最新"), Category(2L, "资讯"), Category(3L, "访谈"),
    )

    fun offlineNews(): List<News> = OFFLINE_NEWS_TITLES.mapIndexed { i, title ->
        News(
            id = 300L + i,
            time = System.currentTimeMillis() - i * 3_600_000L,
            title = "$title（离线示例）",
            pic = PICTURES[i % PICTURES.size],
            intro = "第三方资讯接口暂不可用，已切换至内置示例内容，可正常浏览与切换分类。",
            nick = "漫画之家",
            url = ARTICLE_URL + (300L + i) + ".html",
        )
    }
}
