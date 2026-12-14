package com.dafeiyu.toolsapp.feature.lab.wallpaper

import com.dafeiyu.toolsapp.feature.recommend.aggregate.AggregateKit

/**
 * 实验室壁纸（z1c/rvb/o7c 证据：titankoders Latest/Popular/Featured；
 * u6/zi4 证据：backiee.com 与 editorial-selections；
 * jid 证据：MG/2D 标注“接口待核验”，保留说明页）。
 */
object LabWallpaperKit {
    const val EMPTY = "暂无壁纸"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val REFRESH = "刷新"
    const val LOAD_MORE = "加载更多"
    const val SAVE = "保存"
    const val SAVE_DONE = "已保存到 Download/大肥鱼"
    const val VERIFY_NOTICE = "接口待核验，暂仅提供说明与官网入口。"
    const val MG_DESC = "Magic精品壁纸合集 · 授权接口待核验"
    const val TWO_D_DESC = "二次元动漫游戏壁纸 · 接口待核验"

    data class Site(
        val route: String,
        val title: String,
        val tabs: List<String>,
        val desc: String,
        val verified: Boolean,
        val site: String,
    )

    val SITES = listOf(
        Site("MgWallpaper", "MG壁纸", emptyList(), MG_DESC, false, ""),
        Site("Titan", "泰坦壁纸", listOf("最新", "热门", "精选"), "海量高清壁纸资源", true, "https://titankoders.com/"),
        Site("Backiee", "Backiee壁纸", listOf("最新", "编辑精选"), "4K/5K/8K 原图与编辑精选", true, "https://backiee.com/"),
        Site("Wallpaper2D", "2D壁纸", emptyList(), TWO_D_DESC, false, ""),
    )

    fun siteFor(route: String): Site = SITES.firstOrNull { it.route == route } ?: SITES.last()

    fun pageUrl(site: Site, tab: String, page: Int, pageSize: Int = 20): String {
        val offset = (page - 1) * pageSize
        return when (site.route) {
            "Titan" -> when (tab) {
                "热门" -> "https://titankoders.com/script/9.0/data/PopularWallpapers.php?offset=$offset"
                "精选" -> "https://titankoders.com/script/9.0/data/FeaturedWallpapers.php?offset=$offset"
                else -> "https://titankoders.com/script/9.0/data/LatestWallpapers.php?offset=$offset"
            }
            "Backiee" -> {
                val base = if (tab == "编辑精选") "https://backiee.com/editorial-selections/" else "https://backiee.com/"
                if (page <= 1) base else base + "?page=$page"
            }
            else -> site.site
        }
    }

    fun parse(body: String): List<String> = AggregateKit.parseImages(body)
}
