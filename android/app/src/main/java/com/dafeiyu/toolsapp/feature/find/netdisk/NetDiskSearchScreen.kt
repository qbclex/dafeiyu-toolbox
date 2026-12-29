package com.dafeiyu.toolsapp.feature.find.netdisk

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.platform.web.SiteHubScreen
import com.dafeiyu.toolsapp.feature.platform.web.WebSite

/** 网盘搜索：聚合各网盘搜索引擎（已筛除磁力/种子/下载类）。 */
object NetDiskSearchKit {
    const val TITLE = "网盘搜索"
    const val SUBTITLE = "夸克 · 阿里 · 百度 · 蓝奏等网盘公开资源聚合搜索"
    val SITES: List<WebSite> = listOf(
        WebSite("小白盘", "老牌网盘资源搜索", "https://www.xiaobaipan.com", "综合"),
        WebSite("猫狸盘搜", "阿里云盘资源搜索", "https://alipansou.com", "阿里"),
        WebSite("秒搜", "多网盘聚合搜索", "https://miaosou.fun/", "综合"),
        WebSite("爱盘搜", "网盘资源聚合搜索", "https://www.aipanso.com/", "综合"),
        WebSite("大力盘", "百度网盘资源搜索", "https://www.dalipan.com/#/main/search?restype=1", "百度"),
        WebSite("毕方铺", "网盘资源聚合搜索", "https://www.iizhi.cn", "综合"),
        WebSite("学霸盘", "学习资料网盘搜索", "https://www.xuebapan.com", "学习"),
        WebSite("JJ搜", "夸克/阿里网盘搜索", "https://www.jjsou.com", "综合"),
        WebSite("97盘搜", "网盘资源聚合搜索", "https://pansoo.cn", "综合"),
        WebSite("全盘搜索", "全网盘聚合搜索", "https://quanpan.xyz/", "综合"),
        WebSite("随心盘搜", "网盘资源搜索", "https://pan.suixinso.com/", "综合"),
        WebSite("盘大师", "网盘资源搜索", "https://www.pandashi8.com/", "综合"),
        WebSite("橘子盘搜", "夸克网盘资源搜索", "https://www.nmme.one", "夸克"),
        WebSite("飞鱼盘搜", "阿里云盘资源搜索", "https://feiyu100.cn", "阿里"),
        WebSite("如风搜", "网盘资源搜索", "https://rufengso.com/", "综合"),
        WebSite("千帆搜索", "网盘聚合搜索", "https://pan.qianfan.app", "综合"),
        WebSite("小云搜索", "网盘资源搜索", "https://www.yunso.net", "综合"),
        WebSite("云盘库", "网盘资源搜索", "https://www.yunpanku.com/", "综合"),
        WebSite("大圣盘", "百度网盘资源搜索", "https://www.dashengpan.com/#/main/search?restype=1", "百度"),
        WebSite("UP云搜", "网盘资源搜索", "https://www.upyunso.com", "综合"),
        WebSite("蜂吧", "网盘资源聚合搜索", "https://www.fengba.net/", "综合"),
        WebSite("盘131", "网盘资源搜索", "https://www.pan131.com", "综合"),
        WebSite("夸克搜", "夸克网盘资源搜索", "https://kuake.so/", "夸克"),
        WebSite("VC搜索", "网盘资源聚合搜索", "https://vcsoso.com", "综合"),
        WebSite("大搜", "网盘资源搜索", "https://www.daysou.com", "综合"),
        WebSite("纷乐图", "网盘资源搜索", "https://pan.funletu.com", "综合"),
    )
}

@Composable
fun NetDiskSearchScreen(onBack: () -> Unit) {
    SiteHubScreen(
        title = NetDiskSearchKit.TITLE,
        subtitle = NetDiskSearchKit.SUBTITLE,
        sites = NetDiskSearchKit.SITES,
        onBack = onBack,
    )
}
