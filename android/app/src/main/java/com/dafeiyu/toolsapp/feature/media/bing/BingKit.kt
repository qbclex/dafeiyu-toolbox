package com.dafeiyu.toolsapp.feature.media.bing

import org.json.JSONObject

/** 必应壁纸（c9d 证据：手机/电脑双端、打开、查看完整榜单）。 */
object BingKit {
    const val TITLE = "必应壁纸"
    const val API = "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=zh-CN"
    const val BASE = "https://www.bing.com"
    const val GALLERY = "https://www.bing.com/images/feed?FORM=Z9LH"
    val TABS = listOf("手机", "电脑")
    const val CONNECT_FAIL = "服务器连接失败"
    const val OPEN = "打开"
    const val GALLERY_LABEL = "查看完整榜单"
    const val SAVE = "保存壁纸"
    const val SAVE_PERMISSION = "保存模糊图片需要存储权限，用于将图片保存到 Download/大肥鱼 文件夹。"
    const val EMPTY = "暂无壁纸"

    data class BingImage(val date: String, val title: String, val copyright: String, val urlBase: String, val url: String)

    fun parse(body: String): List<BingImage> {
        val root = JSONObject(body)
        val images = root.optJSONArray("images") ?: return emptyList()
        val out = ArrayList<BingImage>(images.length())
        for (i in 0 until images.length()) {
            val item = images.optJSONObject(i) ?: continue
            val urlBase = item.optString("urlbase")
            if (urlBase.isEmpty()) continue
            out.add(
                BingImage(
                    date = item.optString("startdate"),
                    title = item.optString("title"),
                    copyright = item.optString("copyright"),
                    urlBase = urlBase,
                    url = item.optString("url"),
                ),
            )
        }
        return out
    }

    fun fullUrl(image: BingImage, mobile: Boolean): String = if (mobile) {
        BASE + image.urlBase + "_1080x1920.jpg"
    } else {
        BASE + image.urlBase + "_UHD.jpg"
    }

    fun thumbnailUrl(image: BingImage): String = BASE + image.urlBase + "_400x240.jpg"

    fun fileName(date: String, mobile: Boolean): String =
        "bing_${date.ifBlank { "today" }}_" + (if (mobile) "mobile" else "desktop") + ".jpg"
}
