package com.dafeiyu.toolsapp.feature.culture.rick

import org.json.JSONObject

/** 瑞克与莫蒂角色浏览（sb0/cb9）：rickandmortyapi.com 分页接口。 */
object RickMortyKit {
    const val TITLE = "瑞克与莫蒂"
    const val BASE = "https://rickandmortyapi.com/api/character?page="
    const val FAIL = "服务器连接失败"
    const val EMPTY = "暂无数据"
    const val RETRY = "重试"
    const val LOAD_MORE = "加载更多"
    const val LABEL_TYPE = "类型"
    const val LABEL_ORIGIN = "起源"
    const val LABEL_LOCATION = "位置"
    const val LABEL_EPISODES = "出场集数"
    const val EPISODE_UNIT = " 集"

    data class Character(
        val id: Int,
        val name: String,
        val status: String,
        val species: String,
        val type: String,
        val gender: String,
        val origin: String,
        val location: String,
        val episodeCount: Int,
        val image: String,
    )

    data class Page(val items: List<Character>, val hasNext: Boolean)

    fun url(page: Int): String = BASE + page

    fun parse(body: String): Page? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val info = root.optJSONObject("info") ?: return null
        val results = root.optJSONArray("results") ?: return null
        val items = ArrayList<Character>()
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            items.add(
                Character(
                    id = obj.optInt("id"),
                    name = obj.optString("name", ""),
                    status = obj.optString("status", ""),
                    species = obj.optString("species", ""),
                    type = obj.optString("type", ""),
                    gender = obj.optString("gender", ""),
                    origin = obj.optJSONObject("origin")?.optString("name", "") ?: "",
                    location = obj.optJSONObject("location")?.optString("name", "") ?: "",
                    episodeCount = obj.optJSONArray("episode")?.length() ?: 0,
                    image = obj.optString("image", ""),
                )
            )
        }
        val next = info.optString("next", "")
        return Page(items, next.isNotBlank())
    }
}
