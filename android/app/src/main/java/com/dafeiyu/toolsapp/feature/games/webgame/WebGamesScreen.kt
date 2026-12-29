package com.dafeiyu.toolsapp.feature.games.webgame

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.platform.web.SiteHubScreen
import com.dafeiyu.toolsapp.feature.platform.web.WebSite

/** 网页小游戏：内嵌打开 H5/页游站点，不占本地空间。 */
object WebGamesKit {
    const val TITLE = "网页小游戏"
    const val SUBTITLE = "H5 休闲 · 红白机 · 桌游在线玩，应用内直接打开"
    val SITES: List<WebSite> = listOf(
        WebSite("4399 H5", "海量 H5 休闲小游戏", "https://h.4399.com/", "休闲"),
        WebSite("17yy 网页游戏", "HTML5 在线游戏合集", "https://www.17yy.com/s/html5youxi", "休闲"),
        WebSite("微伞小游戏", "小而美的创意小游戏", "https://www.wesane.com/", "创意"),
        WebSite("233乐园", "热门 H5 游戏聚合", "https://www.233leyuan.com", "休闲"),
        WebSite("一起玩红白机", "红白机游戏在线怀旧", "https://playfc.cn/", "FC"),
        WebSite("回味童年", "童年经典游戏合集", "https://www.52wan.cc/", "童年"),
        WebSite("桌游合集", "在线桌游网页版", "https://game.hullqin.cn/", "桌游"),
        WebSite("小霸王FC在线", "FC 小霸王游戏在线玩", "https://game.seenav.cn/", "FC"),
        WebSite("2155小游戏", "海量在线小游戏", "https://www.2155.cn", "休闲"),
        WebSite("灵动游戏", "精选网页小游戏", "https://www.mhhf.com/", "休闲"),
        WebSite("跳跃的小球", "轻量跳跃闯关", "http://guozhivip.com/fun/", "休闲"),
        WebSite("象棋道", "在线中国象棋", "http://m.xqdao.com/", "棋类"),
        WebSite("AI五子棋", "人机对战五子棋", "http://wap.lltskb.com/shfw/game/wzq/index.html", "棋类"),
        WebSite("贪吃蛇", "经典贪吃蛇", "https://snake.org.cn/", "益智"),
        WebSite("俄罗斯方块", "经典俄罗斯方块", "http://guozhivip.com/fun/els/", "益智"),
        WebSite("在线拼图", "网页拼图游戏", "https://home.azad.asia/pingtu/", "益智"),
        WebSite("烟花模拟器", "绚烂烟花模拟", "https://home.azad.asia/fireworks/", "创意"),
        WebSite("多摸鱼", "摸鱼小游戏合集", "https://duomoyu.com/hot-list", "休闲"),
        WebSite("理想游戏", "网页小游戏聚合", "https://game.52python.cn/", "休闲"),
    )
}

@Composable
fun WebGamesScreen(onBack: () -> Unit) {
    SiteHubScreen(
        title = WebGamesKit.TITLE,
        subtitle = WebGamesKit.SUBTITLE,
        sites = WebGamesKit.SITES,
        onBack = onBack,
    )
}
