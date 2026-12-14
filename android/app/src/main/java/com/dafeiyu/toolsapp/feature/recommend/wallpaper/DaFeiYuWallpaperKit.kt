package com.dafeiyu.toolsapp.feature.recommend.wallpaper

import org.json.JSONArray
import org.json.JSONObject

/** 社区壁纸（gkc 证据：/api/wallpapers?channel=portrait|landscape&sort=latest、/api/wallpapers/rankings?kind=hot）。 */
object DaFeiYuWallpaperKit {
    const val TITLE = "社区壁纸"
    const val BASE = "https://api.dafeiyu-app.vip"
    val CHANNELS = listOf("竖屏", "横屏")
    val SORTS = listOf("最新", "热门")
    const val EMPTY = "暂无壁纸"
    const val CONNECT_FAIL = "服务器连接失败"
    const val SAVE = "保存"
    const val OPEN = "打开"
    const val SAVE_DONE = "已保存到 Download/大肥鱼"

    data class Wall(val id: String, val title: String, val thumb: String, val full: String)

    fun listUrl(channel: Int, sort: Int, page: Int = 1): String {
        val ch = if (channel == 0) "portrait" else "landscape"
        return if (sort == 1) {
            "$BASE/api/wallpapers/rankings?channel=$ch&kind=hot&page=$page"
        } else {
            "$BASE/api/wallpapers?channel=$ch&sort=latest&page=$page"
        }
    }

    fun parse(body: String): List<Wall> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val array = findArray(root) ?: return emptyList()
        val out = ArrayList<Wall>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val full = first(o, "url", "image", "pic", "cover", "original", "source")
            if (full.isBlank()) continue
            out.add(
                Wall(
                    id = o.optString("id").ifBlank { i.toString() },
                    title = o.optString("title").ifBlank { o.optString("name") },
                    thumb = first(o, "thumb", "thumbnail", "preview", "cover", "url", "image", "pic"),
                    full = full,
                ),
            )
        }
        return out
    }

    private fun first(o: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = o.optString(k)
            if (v.startsWith("http") || v.startsWith("/")) return if (v.startsWith("/")) BASE + v else v
        }
        return ""
    }

    private fun findArray(root: JSONObject): JSONArray? {
        for (key in listOf("items", "list", "wallpapers", "data")) {
            val v = root.opt(key)
            if (v is JSONArray) return v
            if (v is JSONObject) {
                for (inner in listOf("items", "list", "wallpapers")) {
                    val a = v.optJSONArray(inner)
                    if (a != null) return a
                }
            }
        }
        return root.optJSONArray("data")
    }

    fun fileName(wall: Wall): String = "dafeiyu_wall_${wall.id}.jpg"
}
