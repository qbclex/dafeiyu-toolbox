package com.dafeiyu.toolsapp.feature.wallpaper

import com.dafeiyu.toolsapp.feature.recommend.aggregate.AggregateKit

/**
 * 壁纸组：每条 route 对应一个站点相册。
 * 站内抓取与图片提取复用 AggregateKit 的 23 个来源定义（字段来自各壁纸屏证据字符串）。
 */
object WallpaperKit {
    const val EMPTY = "暂无壁纸"
    const val CONNECT_FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val REFRESH = "刷新"
    const val LOAD_MORE = "加载更多"
    const val SAVE = "保存"
    const val SAVE_DONE = "已保存到 Download/大肥鱼"
    const val OPEN_SITE = "打开来源"

    data class Site(
        val route: String,
        val title: String,
        val sourceKey: String,
        val tabs: List<String> = emptyList(),
    )

    val SITES = listOf(
        Site("AnimeWall", "通用壁纸", "wallspic", listOf("手机", "电脑")),
        Site("Wallspic", "皮克壁纸", "wallspic", listOf("手机", "电脑")),
        Site("Memory", "拾光壁纸", "stokie"),
        Site("ZeFengWallpaper", "哲风壁纸", "haowall"),
        Site("ImageCollection", "图集", "loveanimer"),
        Site("WallpaperWall", "壁纸墙", "lagguy"),
        Site("Unsplash", "Unsplash", "unsplash"),
        Site("Craft", "Craft壁纸", "tophdwalls", listOf("热门", "推荐", "流行")),
        Site("Qingxin", "倾心壁纸", "appixo"),
        Site("Arst", "Arst壁纸", "wallarts", listOf("探索", "精选", "焦点", "分类")),
        Site("Sy", "SY壁纸", "wallspic"),
        Site("Expert", "Expert壁纸", "wall360", listOf("最新", "热门", "精选")),
        Site("Spot", "Spot壁纸", "pexels", listOf("基础", "高级", "热门")),
        Site("Phone", "Phone壁纸", "unsplash"),
        Site("Stokie", "Stokie壁纸", "stokie"),
        Site("Picks", "Picks壁纸", "wallspic"),
        Site("AosiWallpaper", "奥斯壁纸", "haowall"),
        Site("BasiGallery", "巴斯图库", "loveanimer"),
        Site("Hive", "蜂巢壁纸", "lagguy", listOf("全部", "社区", "分类")),
        Site("Pic", "Pic壁纸", "wallpaperscraft", listOf("最新", "流行", "热门", "分类")),
        Site("IoWallpaper", "IO壁纸", "pexels", listOf("图案", "抽象", "纹理", "渐变", "暗色")),
        Site("Walli", "Walli壁纸", "wallspic", listOf("最新", "推荐", "热门")),
        Site("GithubWall", "Github壁纸", "github"),
        Site("WallpaperCategory", "壁纸分类", "wallspic"),
        Site("UnWallpaper", "Un壁纸", "unsplash"),
        Site("ScraftWall", "Scraft壁纸", "wallpaperscraft", listOf("最热", "最新", "随机")),
        Site("AnimeWallCraft", "Anime Wall", "wallpaperscraft"),
        Site("YutuWallpaper", "玉兔壁纸", "loveanimer"),
    )

    fun siteFor(route: String): Site =
        SITES.firstOrNull { it.route == route } ?: Site(route, route, "wallspic")

    fun sourceOf(site: Site): AggregateKit.Source =
        AggregateKit.WALL_SOURCES.firstOrNull { it.key == site.sourceKey } ?: AggregateKit.WALL_SOURCES[0]

    fun pageUrl(site: Site, page: Int): String = AggregateKit.wallUrl(sourceOf(site), page)

    fun parse(body: String): List<String> = AggregateKit.parseImages(body)

    fun fileName(index: Int): String = "wallpaper_${System.currentTimeMillis()}_$index.jpg"
}
