package com.dafeiyu.toolsapp.feature.lab.music

import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * 实验室音乐（nk/cj7 证据：119.3.221.4:8002 search 与 play/info；
 * pd7 证据：流云 kuwoapi；sl0 证据：白姬 kuwo convert_url_with_sign）。
 * 搜索统一走 119 接口；播放链接按 id + 音质 bridge 解析。
 */
object LabMusicKit {
    const val BASE = "http://119.3.221.4:8002"
    const val SALT = "MusicKillerNativeSalt"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val SEARCH = "搜索"
    const val HINT = "输入歌曲或歌手"
    const val PLAY = "播放"
    const val PLAYING = "正在解析…"
    const val PLAY_FAIL = "播放链接获取失败"
    const val FAVORITE = "收藏"
    const val FAVORITED = "已收藏"
    const val NO_URL = "暂无可用播放链接"

    data class Song(
        val id: Int,
        val name: String,
        val artist: String,
        val album: String,
        val pic: String,
        val duration: Int,
        val fullName: String,
    )

    data class Quality(val code: String, val label: String)

    val STANDARD = listOf(
        Quality("128k", "标准 128K"),
        Quality("320k", "极高 320K"),
        Quality("flac", "无损 FLAC"),
    )
    val BAIJI = listOf(
        Quality("48kaac", "省流 48K AAC"),
        Quality("100kogg", "标准 100K OGG"),
        Quality("320kmp3", "高品质 320K MP3"),
        Quality("2000kflac", "无损 FLAC（2000档）"),
    )

    fun sign(time: Long): String {
        val md5 = MessageDigest.getInstance("MD5").digest((SALT + time + "1").toByteArray(Charsets.UTF_8))
        return md5.joinToString("") { "%02x".format(it) }
    }

    fun headers(time: Long = System.currentTimeMillis()): Map<String, String> = mapOf(
        "Version" to "1",
        "Platform" to "android",
        "Timestamp" to time.toString(),
        "Sign" to sign(time),
    )

    fun searchUrl(keyword: String, page: Int): String =
        BASE + "/search?keyword=" + URLEncoder.encode(keyword, "UTF-8") + "&pageNo=" + page + "&pageSize=20"

    fun playUrl(id: Int, quality: String): String = BASE + "/play/info?id=" + id + "&bridge=" + quality

    fun parseSongs(body: String): List<Song>? {
        val root = JSONObject(body)
        if (root.optInt("code", 200) != 200) return null
        val data = root.optJSONObject("data") ?: return null
        val arr = data.optJSONArray("data") ?: return null
        if (arr.length() == 0) return null
        val out = ArrayList<Song>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name")
            if (name.isBlank()) continue
            out.add(
                Song(
                    id = o.optInt("id", 0),
                    name = name,
                    artist = o.optString("artist"),
                    album = o.optString("album"),
                    pic = o.optString("pic").let { if (it.startsWith("//")) "https:$it" else it },
                    duration = o.optInt("duration", 0),
                    fullName = o.optString("fullName").ifBlank { name },
                )
            )
        }
        return out
    }

    fun parsePlayUrl(body: String): String? {
        val data = JSONObject(body).optJSONObject("data") ?: return null
        val url = data.optString("url")
        return url.ifBlank { null }
    }

    fun duration(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

    data class Source(
        val route: String,
        val title: String,
        val favoritesKey: String,
        val prefs: String,
        val qualityKey: String,
        val qualities: List<Quality>,
    )

    val SOURCES = listOf(
        Source("Music2Search", "流云音乐", "liuyun_music_favorites", "music2_prefs", "play_quality", STANDARD),
        Source("Music3Search", "吹雪音乐", "chuixue_music_favorites", "music2_prefs", "play_quality", STANDARD),
        Source("BaijiMusic", "白姬音乐", "baiji_music_favorites", "baiji_music_prefs", "play_quality", BAIJI),
        Source("MusicSearch", "119音乐", "shared_music_favorites", "music2_prefs", "play_quality", STANDARD),
    )

    fun sourceFor(route: String): Source = SOURCES.firstOrNull { it.route == route } ?: SOURCES.last()
}
