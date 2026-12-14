package com.dafeiyu.toolsapp.feature.life.stores

import com.dafeiyu.toolsapp.feature.life.LifeRow
import com.dafeiyu.toolsapp.feature.news.FeedParse
import java.net.URLEncoder

object OpenApkKit {
    const val TITLE = "OpenAPK"
    const val BASE = "https://www.openapk.net"
    const val NOTE = "本功能数据来源于openapk.net，本功能仅作功能MD3E设计界面示范，版权由其应用开发者或其他所有。"
    const val SEARCH_HINT = "搜索 OpenAPK 应用"
    const val EMPTY = "无搜索结果"
    const val EMPTY_HINT = "换个关键词试试"

    fun searchUrl(keyword: String): String = "$BASE/?s=" + URLEncoder.encode(keyword, "UTF-8")

    fun parse(html: String): List<LifeRow> =
        FeedParse.anchors(html, BASE, 60)
            .filter { row ->
                row.link.contains(BASE) && !row.link.contains("/page/") && row.title.length in 3..80
            }
            .map { LifeRow(it.title, it.summary, it.body, it.link) }
}

object AppSearchKit {
    const val TITLE = "应用搜索"
    const val HINT = "输入应用名称"
    const val XIAOMI_SEARCH = "https://app.mi.com/searchAll?keywords="

    fun xiaomiUrl(keyword: String): String = XIAOMI_SEARCH + URLEncoder.encode(keyword, "UTF-8")

    fun parse(html: String): List<LifeRow> = FeedParse.anchors(html, "https://app.mi.com", 40)
        .filter { it.link.contains("details?id=") || it.link.contains("/details") }
        .map { LifeRow(it.title, it.summary, it.body, it.link) }

    /** 其他三家以网页搜索页承接（请求签名不可还原）。 */
    fun extra(keyword: String): List<LifeRow> {
        val q = URLEncoder.encode(keyword, "UTF-8")
        return listOf(
            LifeRow("在 vivo 商店搜索「$keyword」", "vivo 应用商店", "", "https://h5.appstore.vivo.com.cn/#/searchResult/$q"),
            LifeRow("在 OPPO 商店搜索「$keyword」", "OPPO 软件商店", "", "https://store.oppomobile.com/search-result?keyword=$q"),
            LifeRow("在 TapTap 搜索「$keyword」", "TapTap", "", "https://www.taptap.cn/search/$q"),
        )
    }
}

object ThemeKit {
    const val TITLE = "主题下载"
    const val HINT = "搜索主题名称"
    const val VIVO_DL = "https://theme.vivo.com.cn/v3/resource/dl?packageId="
    const val XIAOMI_SEARCH = "https://api.zhuti.xiaomi.com/app/v9/uipages/search/"
    const val NOTE = "数据来源：vivo 主题商店 / 小米主题商店。下载与安装请以商店页为准。"

    fun vivoDownload(packageId: String): String = VIVO_DL + packageId

    val entries = listOf(
        LifeRow("小米主题商店", "zhuti.xiaomi.com", "打开网页浏览与购买主题", "https://zhuti.xiaomi.com/"),
        LifeRow("vivo 主题商店", "theme.vivo.com.cn", "打开网页浏览主题与字体", "https://theme.vivo.com.cn/"),
        LifeRow("OPPO 主题商店", "ops.oppomobile.com", "打开网页浏览主题", "https://ops.oppomobile.com/"),
    )

    fun load(): List<LifeRow> = entries
}
