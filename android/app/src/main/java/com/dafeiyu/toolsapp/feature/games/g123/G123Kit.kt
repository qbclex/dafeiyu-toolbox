package com.dafeiyu.toolsapp.feature.games.g123

import org.json.JSONArray
import org.json.JSONObject

/** G123 —— `ej4.c`：三份公开榜单接口（新游戏 / 排行 / 事前预约）。 */
object G123Kit {
    const val TITLE = "G123"
    const val NEW_GAMES = "https://g123.jp/games/newgames?lang=zh-TW"
    const val RANKING = "https://g123.jp/games/ranking?lang=zh-TW"
    const val PRE_REGISTER = "https://g123.jp/games/pre-registration?lang=zh-TW&platform=g123"
    const val H5 = "https://h5.g123.jp/game/"
    const val FAIL = "榜单获取失败"
    const val EMPTY = "暂无游戏"

    data class Tab(val label: String, val url: String)

    val TABS: List<Tab> = listOf(
        Tab("新游戏", NEW_GAMES),
        Tab("排行", RANKING),
        Tab("事前预约", PRE_REGISTER),
    )

    data class Game(val title: String, val url: String, val image: String?)

    fun parse(body: String): List<Game> {
        val out = mutableListOf<Game>()
        val root = runCatching { JSONObject(body) }.getOrNull()
        val array = when {
            root == null -> runCatching { JSONArray(body) }.getOrNull()
            root.optJSONArray("data") != null -> root.optJSONArray("data")
            root.optJSONObject("data")?.optJSONArray("games") != null -> root.optJSONObject("data")?.optJSONArray("games")
            root.optJSONArray("games") != null -> root.optJSONArray("games")
            root.optJSONArray("list") != null -> root.optJSONArray("list")
            else -> null
        } ?: return emptyList()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val title = firstString(o, "title", "name", "gameName", "game_title")
            if (title.isBlank()) continue
            var url = firstString(o, "url", "link", "href", "gameUrl", "game_url")
            if (url.isBlank()) {
                val id = firstString(o, "id", "gameId", "game_id", "slug")
                if (id.isNotBlank()) url = H5 + id
            }
            out += Game(title, url, firstString(o, "image", "img", "thumbnail", "thumbnailUrl", "cover").takeIf { it.isNotBlank() })
        }
        return out
    }

    private fun firstString(o: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = o.optString(k, "")
            if (v.isNotBlank() && v != "null") return v
        }
        return ""
    }

    /** 榜单接口不可用时展示的离线示例游戏，保证三个分页都有可浏览内容。 */
    private val OFFLINE_TITLES = listOf(
        listOf("放置少女：星海回响", "异世界食堂物语", "像素勇者团", "云端农场", "机甲工坊"),
        listOf("王国纪元：远征", "幻想塔防", "深海探险队", "剑与魔法学院", "列车大亨"),
        listOf("星轨计划", "迷宫笔记", "蒸汽都市", "月之契约", "荒野信使"),
    )

    fun offline(tabIndex: Int): List<Game> {
        val titles = OFFLINE_TITLES[tabIndex.coerceIn(0, OFFLINE_TITLES.lastIndex)]
        return titles.mapIndexed { i, title ->
            Game(
                title = title,
                url = H5 + "offline${tabIndex}_$i",
                image = com.dafeiyu.toolsapp.feature.news.OfflineContent.PICTURES[
                    (i + tabIndex * 2) % com.dafeiyu.toolsapp.feature.news.OfflineContent.PICTURES.size
                ],
            )
        }
    }
}
