package com.dafeiyu.toolsapp.feature.settings.moviesources

/**
 * 内置直播源目录 —— 来自华缘社影视聚合（pub.vlinkx.cn/hysys）等导航页，
 * 逐条实测可达且内容确认为电视频道列表（#EXTM3U / 频道名,URL 格式）后内置。
 * 每个源是一个 m3u / txt 列表地址，点击后用 [TvBoxImporter.importLiveList] 解析成频道。
 */
data class BuiltinLiveSource(
    val id: String,
    val name: String,
    val url: String,
    val group: String,
)

object BuiltinLiveCatalog {

    val all: List<BuiltinLiveSource> = listOf(
        // 综合 IPTV
        BuiltinLiveSource("zbds4", "综合直播 · IPTV4", "https://live.zbds.top/tv/iptv4.m3u", "综合"),
        BuiltinLiveSource("zbds6", "综合直播 · IPTV6", "https://live.zbds.top/tv/iptv6.m3u", "综合"),
        BuiltinLiveSource("iptvnews", "新闻频道合集", "https://iptv-org.github.io/iptv/categories/news.m3u", "综合"),
        BuiltinLiveSource("cluniptv", "雨呢 IPTV", "https://clun.top/lib/iptv.m3u", "综合"),
        BuiltinLiveSource("szyyds", "综合直播 · 深影", "https://szyyds.cn/tv/live/x.txt", "综合"),
        BuiltinLiveSource("xhz", "小盒子直播", "http://xhztv.top/xhz/live.txt", "综合"),

        // 卫视 / 地方台
        BuiltinLiveSource("fmyslive", "驸马直播", "http://fmys.top/lib/live.m3u", "卫视"),
        BuiltinLiveSource("fmysyd", "驸马移动直播", "http://fmys.top/lib/yidong.m3u", "卫视"),
        BuiltinLiveSource("cttzb", "刺桐直播", "https://www.cttv.vip/ys/json/ctzb.txt", "卫视"),
        BuiltinLiveSource("yoursmile", "Yoursmile 直播", "https://7337.kstore.vip/xw/lib/Yoursmile.txt", "卫视"),
        BuiltinLiveSource("xinzb", "新直播", "http://47.120.41.246:8899/xinzb.txt", "卫视"),

        // 港澳台 / 海外
        BuiltinLiveSource("xinjiapo", "新加坡频道", "http://xtvantsc.xyz/%E6%96%B0%E5%8A%A0%E5%9D%A1.m3u", "海外"),
        BuiltinLiveSource("oumei2160", "欧美 2160", "http://xtvantsc.xyz/%E6%AC%A7%E7%BE%8E2160.m3u", "海外"),
        BuiltinLiveSource("mgtv", "芒果 TV 轮播", "https://mgtv.ottiptv.cc/mglist.m3u", "海外"),

        // 直播平台轮播
        BuiltinLiveSource("douyu", "斗鱼直播", "https://ztha.top/TVBox/lib/douyuyqk.m3u", "平台轮播"),
        BuiltinLiveSource("huya", "虎牙直播", "https://ztha.top/TVBox/lib/huyayqk.m3u", "平台轮播"),
        BuiltinLiveSource("bili", "B站直播", "https://ztha.top/TVBox/lib/bililive.m3u", "平台轮播"),
        BuiltinLiveSource("yy", "YY 轮播", "https://ztha.top/TVBox/lib/yylunbo.m3u", "平台轮播"),
    )
}
