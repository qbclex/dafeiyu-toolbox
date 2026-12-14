package com.dafeiyu.toolsapp.feature.recommend.hachimi

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** 哈奇米音乐（api.hachimi.world 接口证据；字段解析为宽松推断）。 */
object HachimiKit {
    const val TITLE = "哈奇米音乐"
    const val BASE = "https://api.hachimi.world"
    val TABS = listOf("探索", "精选", "焦点", "分类")
    const val EMPTY = "暂无歌曲"
    const val FAIL = "服务器连接失败"
    const val SEARCH_HINT = "搜索歌曲、歌手"

    fun recentUrl(page: Int, size: Int = 20): String =
        "$BASE/song/recent_v2?limit=$size&offset=${(page - 1) * size}"

    fun featuredUrl(): String = "$BASE/song/tag/recommend_anonymous"

    fun searchUrl(keyword: String, page: Int, size: Int = 20): String =
        "$BASE/song/search?q=${URLEncoder.encode(keyword, "UTF-8")}&limit=$size&offset=${(page - 1) * size}"

    fun detailUrl(id: String): String = "$BASE/song/detail_by_id?id=$id"

    data class Song(
        val id: String,
        val title: String,
        val artist: String,
        val cover: String,
        val audio: String,
    )

    fun parse(body: String): List<Song> {
        val out = LinkedHashMap<String, Song>()
        runCatching {
            walk(JSONObject("{\"root\":" + body + "}").opt("root"), out)
        }
        if (out.isEmpty()) runCatching { walk(JSONArray(body), out) }
        return out.values.toList()
    }

    private fun walk(value: Any?, out: MutableMap<String, Song>) {
        when (value) {
            is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i), out)
            is JSONObject -> {
                val title = firstString(value, "title", "name", "song_name", "songName")
                val id = firstString(value, "id", "song_id", "songId")
                if (title.isNotBlank() && id.isNotBlank()) {
                    val cover = firstString(value, "cover", "cover_url", "coverUrl", "pic", "image", "album_cover")
                    val audio = firstString(value, "audio", "audio_url", "audioUrl", "url", "play_url", "playUrl", "src")
                    val artist = firstString(value, "artist", "singer", "author", "artist_name", "artistName")
                    out.putIfAbsent(id, Song(id, title, artist, cover, audio))
                }
                val keys = value.keys()
                while (keys.hasNext()) walk(value.opt(keys.next()), out)
            }
        }
    }

    private fun firstString(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val raw = obj.opt(key) ?: continue
            when (raw) {
                is String -> if (raw.isNotBlank() && raw != "null") return raw.replace("\\/", "/")
                is JSONObject -> {
                    val nested = firstString(raw, "url", "name", "title", "large", "normal")
                    if (nested.isNotBlank()) return nested
                }
                is JSONArray -> if (raw.length() > 0) {
                    val first = raw.opt(0)
                    if (first is String && first.isNotBlank()) return first
                    if (first is JSONObject) {
                        val nested = firstString(first, "name", "title", "url")
                        if (nested.isNotBlank()) return nested
                    }
                }
            }
        }
        return ""
    }
}
