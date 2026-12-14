package com.dafeiyu.toolsapp.feature.life.nmc

/** 中央气象台实况图 —— 证据 `hx7`：9 个 nmc.cn 图页 + 信息卡文案。 */
object NmcKit {
    const val TITLE = "中央气象台"
    const val INFO = " · 实况图信息"
    const val CATEGORY = "图片分类"
    const val GEN_TIME = "图片生成时间"
    const val UNKNOWN = "未知"
    const val SOURCE = "数据来源"
    const val SOURCE_VALUE = "中央气象台 nmc.cn"
    const val PAGE = "实况网页"
    const val IMAGE_URL = "图片地址"

    data class Chart(val name: String, val url: String)

    val charts = listOf(
        Chart("天气图", "http://www.nmc.cn/publish/observations/china/dm/weatherchart-h000.htm"),
        Chart("卫星云图", "http://www.nmc.cn/publish/satellite/fy4b-visible.htm"),
        Chart("雷达图", "http://www.nmc.cn/publish/radar/chinaall.html"),
        Chart("降水量", "http://www.nmc.cn/publish/observations/hourly-precipitation.html"),
        Chart("气温", "http://www.nmc.cn/publish/observations/hourly-temperature.html"),
        Chart("风", "http://www.nmc.cn/publish/observations/hourly-winds.html"),
        Chart("能见度", "http://www.nmc.cn/publish/sea/seaplatform1.html"),
        Chart("强对流", "http://www.nmc.cn/publish/observations/lighting.html"),
        Chart("土壤水分", "http://www.nmc.cn/publish/soil-moisture/10cm.html"),
    )
}
