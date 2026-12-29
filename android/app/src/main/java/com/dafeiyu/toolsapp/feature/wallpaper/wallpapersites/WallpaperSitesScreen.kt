package com.dafeiyu.toolsapp.feature.wallpaper.wallpapersites

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.platform.web.SiteHubScreen
import com.dafeiyu.toolsapp.feature.platform.web.WebSite

/** 壁纸网站：华缘社壁纸聚合筛选出的可内嵌打开壁纸站。 */
object WallpaperSitesKit {
    const val TITLE = "壁纸网站"
    const val SUBTITLE = "高清 · 动漫 · 手机 · 游戏壁纸站，应用内打开保存"
    val SITES: List<WebSite> = listOf(
        WebSite("哲风壁纸", "高清精选壁纸", "https://haowallpaper.com/", "高清"),
        WebSite("拾光壁纸", "精美壁纸合集", "https://snake.timeline.ink", "合集"),
        WebSite("花猫壁纸", "二次元动漫壁纸", "https://huamaobizhi.com/", "动漫"),
        WebSite("Chiikawa壁纸", "可爱角色壁纸", "https://chiikawawallpaper.com/zh-Hans", "动漫"),
        WebSite("SomeACG", "ACG 美图与壁纸", "https://www.someacg.top/", "动漫"),
        WebSite("壁纸汇", "高清壁纸库", "https://www.bizhihui.com/", "高清"),
        WebSite("壁纸湖", "综合壁纸分享", "https://bizihu.com/", "综合"),
        WebSite("元气壁纸", "手机电脑壁纸", "https://bizhi.cheetahfun.com", "综合"),
        WebSite("4K高清壁纸", "4K 分辨率壁纸", "https://www.4kbizhi.com/", "4K"),
        WebSite("雨薇动漫壁纸", "动漫美图壁纸", "http://www.yuwei.online/", "动漫"),
        WebSite("森片", "摄影类壁纸", "https://www.senpian.com/", "摄影"),
        WebSite("手机壁纸大全", "手机壁纸图库", "https://www.3gbizhi.com/", "手机"),
        WebSite("彼岸图网", "高清壁纸与风景", "https://pic.netbian.com", "高清"),
        WebSite("必应壁纸", "必应每日壁纸存档", "https://www.todaybing.com", "每日"),
        WebSite("游戏壁纸", "游戏原画壁纸", "https://pic.gamersky.com/bz", "游戏"),
        WebSite("天极图片", "壁纸与美图", "https://pic.yesky.com", "综合"),
        WebSite("9宫格壁纸", "分区壁纸分享", "http://guozhivip.com/bz", "综合"),
        WebSite("ZOL壁纸", "数码主题壁纸", "https://sj.zol.com.cn/bizhi", "数码"),
        WebSite("原神壁纸", "米哈游原神官方壁纸", "https://act.mihoyo.com/ys/event/community-content-collection/index.html#/wallpaper", "游戏"),
        WebSite("故宫壁纸", "故宫博物院文物壁纸", "https://www.dpm.org.cn/lights/royal.html", "文化"),
    )
}

@Composable
fun WallpaperSitesScreen(onBack: () -> Unit) {
    SiteHubScreen(
        title = WallpaperSitesKit.TITLE,
        subtitle = WallpaperSitesKit.SUBTITLE,
        sites = WallpaperSitesKit.SITES,
        onBack = onBack,
    )
}
