package com.dafeiyu.toolsapp.feature.media.girl

import org.json.JSONObject

/** 随机小姐姐（qa2/v50 证据）：52vmy 随机美女图片接口，上下滑动浏览。 */
object GirlKit {
    const val TITLE = "随机小姐姐"
    const val LABEL = "随机美女"
    const val API = "https://api.52vmy.cn/api/img/tu/girl"
    const val REFRESH = "换一个"
    const val SAVE = "保存"
    const val SAVE_PERMISSION = "保存图片需要存储权限，用于将图片保存到 Download/大肥鱼 文件夹。"
    const val FAIL = "图片加载失败"

    fun parseUrl(body: String): String? {
        val text = body.trim()
        if (text.startsWith("http")) return text
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
        val data = root.opt("data")
        if (data is String && data.startsWith("http")) return data
        if (data is JSONObject) {
            val url = data.optString("url")
            if (url.startsWith("http")) return url
        }
        val url = root.optString("url")
        return url.takeIf { it.startsWith("http") }
    }

    fun fileName(stamp: Long): String = "随机小姐姐_$stamp.jpg"
}
