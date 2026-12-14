package com.dafeiyu.toolsapp.feature.recommend.avatar

import org.json.JSONArray
import org.json.JSONObject

/** 头像大全（mi0 证据：最新/推荐封面资源与 12 个分类；og 证据：adesk avatar 接口）。 */
object AvatarListKit {
    const val TITLE = "头像大全"
    const val LATEST_COVER = "https://api.dafeiyu-app.vip/i/app_assets/featured/avatar_latest.webp"
    const val RECOMMEND_COVER = "https://api.dafeiyu-app.vip/i/app_assets/featured/avatar_recommend.png"
    val CATEGORIES = listOf("最新", "推荐", "情侣", "男生", "女生", "闺蜜", "动漫", "可爱", "萌宠", "萌娃", "古风", "搞怪", "背景")
    const val BADGE_LATEST = "每日更新"
    const val BADGE_RECOMMEND = "编辑精选"
    const val EMPTY = "暂无数据"
    const val CONNECT_FAIL = "服务器连接失败"
    const val SAVE = "保存"
    const val SAVE_DONE = "已保存到 Download/大肥鱼"

    fun listUrl(category: Int, page: Int, pageSize: Int = 24): String {
        val skip = (page - 1) * pageSize
        return if (category == 1) {
            "http://service.avatar.adesk.com/v1/avatar/recommend?limit=$pageSize&skip=$skip"
        } else {
            "http://service.avatar.adesk.com/v1/avatar/avatar?limit=$pageSize&skip=$skip"
        }
    }

    private val media = Regex("https?://[^\"'\\\\\\s]+?\\.(?:jpg|jpeg|png|webp)(?:\\?[^\"'\\\\\\s]*)?")

    fun parse(body: String): List<String> {
        val out = LinkedHashSet<String>()
        runCatching {
            val root = JSONObject(body)
            collect(root, out)
        }
        if (out.isEmpty()) for (m in media.findAll(body)) out.add(m.value)
        return out.take(60)
    }

    private fun collect(value: Any?, out: MutableSet<String>) {
        when (value) {
            is JSONArray -> for (i in 0 until value.length()) collect(value.opt(i), out)
            is JSONObject -> {
                for (key in listOf("url", "preview", "thumb", "cover", "img")) {
                    val s = value.optString(key, "")
                    if (s.startsWith("http")) out.add(s.replace("\\/", "/"))
                }
                val keys = value.keys()
                while (keys.hasNext()) collect(value.opt(keys.next()), out)
            }
        }
    }

    fun fileName(index: Int): String = "avatar_${System.currentTimeMillis()}_$index.jpg"
}
