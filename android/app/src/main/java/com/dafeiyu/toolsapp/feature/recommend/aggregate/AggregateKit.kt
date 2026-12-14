package com.dafeiyu.toolsapp.feature.recommend.aggregate

import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject

/**
 * 聚合壁纸（pjd 证据：拾光/画册/全网图库/摄影/Craft/倾心/Arst/SY/Expert/Spot/Phone/Stokie/Picks/奥斯/巴斯/蜂巢/Pic/IO/Walli/Github/必应/Un 等来源清单）
 * 与聚合搜图（og 证据：头像1 maiba、头像2 adesk、头像3 f9111）。
 */
object AggregateKit {
    const val WALL_TITLE = "壁纸"
    const val SEARCH_TITLE = "聚合搜图"
    const val EMPTY = "暂无图片"
    const val SEARCH_EMPTY = "暂无图片"
    const val SEARCH_HINT = "换一个关键词再试试"
    const val CONNECT_FAIL = "服务器连接失败"
    const val OPEN_SITE = "打开来源"
    const val SAVE = "保存"
    const val SAVE_DONE = "已保存到 Download/大肥鱼"

    /** 拾光图库开放接口：列表接口需要授权，random/today 无需授权即可取图。 */
    const val TIMELINE_BASE = "https://api.nguaduot.cn"
    private const val TIMELINE_PREFIX = "tl:"

    data class Source(val key: String, val title: String, val subtitle: String, val site: String)

    val WALL_SOURCES = listOf(
        Source("tl:timeline", "拾光精选", "拾光社区每周精选壁纸", "https://gallery.timeline.ink/"),
        Source("tl:wallhaven", "Wallhaven", "全球壁纸社区热门精选", "https://wallhaven.cc/"),
        Source("tl:snake", "自然画廊", "自然风光与野生动物摄影", "https://gallery.timeline.ink/feed/snake"),
        Source("tl:glutton", "名画博物馆", "世界名画与艺术藏品", "https://gallery.timeline.ink/feed/glutton"),
        Source("tl:spotlight", "摄影聚光", "微软聚光高清摄影", "https://gallery.timeline.ink/feed/spotlight"),
        Source("tl:bing", "必应每日", "必应每日一图", "https://www.bing.com/"),
        Source("tl:nasa", "NASA 天文", "NASA 天文每日图", "https://apod.nasa.gov/"),
        Source("tl:portrait", "人像摄影", "Unsplash 人像精选", "https://unsplash.com/"),
        Source("tl:pixiv", "Pixiv 插画", "Pixiv 人气插画", "https://www.pixiv.net/"),
        Source("tl:netbian", "彼岸图网", "高清风景壁纸", "https://pic.netbian.com/"),
        Source("tl:zzzmh", "极简壁纸", "极简风每日壁纸", "https://zzzmh.cn/"),
        Source("tl:one", "ONE 每日", "每日一句 · 每日一图", "http://wufazhuce.com/"),
        Source("tl:pixabay", "Pixabay", "免费高清图库精选", "https://pixabay.com/"),
        Source("tl:abyss", "彼岸画廊", "动漫游戏高清壁纸", "https://wall.alphacoders.com/"),
        Source("tl:huamao", "花猫壁纸", "热门动漫游戏壁纸", "https://huamao.ink/"),
        Source("tl:qingbz", "轻壁纸", "轻量高清壁纸合集", "https://q-bz.com/"),
        Source("wallspic", "综合精选", "精选通用壁纸合集", "https://wallspic.com/cn/"),
        Source("lagguy", "壁纸墙", "全网高清壁纸库", "https://lagguy.xyz/"),
        Source("wallpaperscraft", "全球摄影", "高质量摄影作品", "https://wallpaperscraft.com/"),
        Source("tophdwalls", "超清精选", "Craft精选高清壁纸", "https://tophdwalls.com/"),
        Source("appixo", "每日心动", "倾心精选高清壁纸", "https://appixo.dev/"),
        Source("wall360", "4K超清", "360超清壁纸精选", "http://wallpaper.apc.360.cn/"),
        Source("pexels", "风光视觉", "Pexels 精美壁纸合集", "https://www.pexels.com/"),
        Source("unsplash", "竖屏专区", "Unsplash 精品手机壁纸", "https://unsplash.com/"),
    )

    fun isTimeline(source: Source): Boolean = source.key.startsWith(TIMELINE_PREFIX)

    fun timelineProvider(source: Source): String = source.key.removePrefix(TIMELINE_PREFIX)

    /** 拾光 random 接口每次只回一张，并发多取后去重，凑够一屏；portrait 可按宽高筛竖/横屏。 */
    suspend fun timelineImages(source: Source, count: Int = 18, portrait: Boolean? = null): List<String> = coroutineScope {
        val provider = timelineProvider(source)
        (1..count).map {
            async(Dispatchers.IO) {
                NewsNet.get("$TIMELINE_BASE/$provider/random?json=1").getOrNull()?.let { body ->
                    runCatching {
                        JSONObject(body).optJSONObject("data")?.let { data ->
                            val url = data.optString("imgurl")
                            val w = data.optInt("width")
                            val h = data.optInt("height")
                            Triple(url, w, h)
                        }
                    }.getOrNull()
                }
            }
        }.awaitAll()
            .filterNotNull()
            .filter { (url, w, h) ->
                url.startsWith("http") && when (portrait) {
                    null -> true
                    true -> w == 0 || h == 0 || h >= w
                    false -> w == 0 || h == 0 || w > h
                }
            }
            .map { it.first }
            .distinct()
    }

    val SEARCH_SOURCES = listOf(
        Source("avatar1", "头像1", "社区投稿头像", "https://spare.maibaapp.com/"),
        Source("avatar2", "头像2", "精选头像合集", "http://service.avatar.adesk.com/"),
        Source("avatar3", "头像3", "随机头像接口", "https://demo.f9111.xyz/"),
    )
    val SEARCH_CATEGORIES = listOf("全部", "图案", "抽象", "纹理", "渐变", "暗色")

    fun wallUrl(source: Source, page: Int): String = when (source.key) {
        "wallspic" -> "https://wallspic.com/rest/v2/gallery?amount=27&sort=latest&page=$page&resolution=1440x3056&lang=zh"
        "lagguy" -> "https://lagguy.xyz/api/wallpapers/v2?page=$page&app__value=WallFever&search=&ordering=-created"
        "wallpaperscraft" -> "https://api.wallpaperscraft.com/images?screen%5Bwidth%5D=1440&screen%5Bheight%5D=3200&lang=en&limit=30&types%5B%5D=free&types%5B%5D=private&offset=$page"
        "tophdwalls" -> "https://tophdwalls.com/scripts/api.php?limit=24&action=previews&page=$page&type=ico_v"
        "appixo" -> "https://appixo.dev/wallspot/api/wallpapers?category_id=-1&isCollection=0&type=mobile&page=$page"
        "wall360" -> "http://wallpaper.apc.360.cn/index.php?c=WallPaper&a=getAppsByCategory&cid=1&start=${(page - 1) * 15}&count=15"
        "pexels" -> "https://api.pexels.com/v1/search/?page=$page&query=wallpaper"
        "unsplash" -> "https://api.unsplash.com/photos?page=$page"
        else -> source.site
    }

    fun searchUrl(source: Source, keyword: String, page: Int): String {
        val q = java.net.URLEncoder.encode(keyword, "UTF-8")
        return when (source.key) {
            "avatar2" -> "http://service.avatar.adesk.com/v1/avatar/avatar?limit=24&skip=${(page - 1) * 24}"
            "avatar1" -> "https://spare.maibaapp.com/bbs/newUgc/category/info/0/1/${(page - 1) * 20}/20"
            "avatar3" -> "https://demo.f9111.xyz/index.php/GetImages?id=$q&page=$page"
            else -> "https://wallspic.com/rest/v2/gallery?amount=27&search=$q&page=$page"
        }
    }

    private val httpUrl = Regex("https?://[^\"'\\\\\\s<>]+")
    private val imgTag = Regex("(?:data-src|data-original|src)=\"([^\"]+?)\"", RegexOption.IGNORE_CASE)
    private val imgExt = Regex("\\.(jpg|jpeg|png|webp|gif)(\\?|$)", RegexOption.IGNORE_CASE)

    fun parseImages(body: String): List<String> {
        // 不少图源（wallspic/appixo 等）把 URL 里的 / 转义成 \/，必须先还原再匹配
        val text = body.replace("\\/", "/")
        val out = LinkedHashSet<String>()
        for (m in httpUrl.findAll(text)) {
            val u = m.value.trimEnd(',', ';')
            if (imgExt.containsMatchIn(u) && !u.contains("avatar_default") && !u.contains("logo")) out.add(u)
        }
        if (out.isEmpty()) {
            for (m in imgTag.findAll(text)) {
                val u = m.groupValues[1]
                if (u.startsWith("http")) out.add(u)
            }
        }
        return out.take(60)
    }

    fun fileName(index: Int): String = "aggregate_${System.currentTimeMillis()}_$index.jpg"
}
