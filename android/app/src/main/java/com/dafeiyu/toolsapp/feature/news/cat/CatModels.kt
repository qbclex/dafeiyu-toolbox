package com.dafeiyu.toolsapp.feature.news.cat

import org.json.JSONArray
import org.json.JSONObject

/**
 * 猫咪图鉴 —— `n17`/`sl0`/`sk1`：读取 `assets/catbreed/catalog.json`（v7，7 模块 / 233 条），
 * 支持品种搜索与分类浏览；内容为自编科普，不替代诊疗。
 */
object CatKit {
    data class Module(val id: String, val title: String, val subtitle: String, val cover: String, val tool: String)
    data class Item(
        val id: String,
        val module: String,
        val title: String,
        val summary: String,
        val body: String,
        val tags: List<String>,
        val remoteUrl: String,
    )
    data class Catalog(val version: Int, val modules: List<Module>, val items: List<Item>)

    const val TITLE = "猫咪图鉴"
    const val SUBTITLE = "图解、饮食、叫声、行为、养护与喂养估算。内容为自编科普，不能替代诊疗。"
    const val SEARCH = "搜索猫品种"
    const val SEARCH_HINT = "试试「波斯猫」「巧克力」或「喵」"
    const val EMPTY = "没有匹配的内容"
    const val EMPTY_HINT = "换个关键词试试"
    const val FOOD_NOTE = "估算日粮，仅供参考"
    const val ALL = "全部"

    fun parse(json: String): Catalog = runCatching {
        val root = JSONObject(json)
        val modules = ArrayList<Module>()
        val moduleArray = root.optJSONArray("modules") ?: JSONArray()
        for (i in 0 until moduleArray.length()) {
            val o = moduleArray.optJSONObject(i) ?: continue
            modules += Module(
                o.optString("id"),
                o.optString("title"),
                o.optString("subtitle"),
                o.optString("coverUrl"),
                o.optString("tool"),
            )
        }
        val items = ArrayList<Item>()
        val itemArray = root.optJSONArray("items") ?: JSONArray()
        for (i in 0 until itemArray.length()) {
            val o = itemArray.optJSONObject(i) ?: continue
            val tags = ArrayList<String>()
            val tagArray = o.optJSONArray("tags") ?: JSONArray()
            for (t in 0 until tagArray.length()) tags += tagArray.optString(t)
            items += Item(
                o.optString("id"),
                o.optString("module"),
                o.optString("title"),
                o.optString("summary"),
                o.optString("body"),
                tags,
                o.optString("remoteUrl"),
            )
        }
        Catalog(root.optInt("version", 0), modules, items)
    }.getOrDefault(Catalog(0, emptyList(), emptyList()))

    fun search(items: List<Item>, moduleId: String?, query: String): List<Item> {
        val q = query.trim()
        return items.asSequence()
            .filter { moduleId == null || it.module == moduleId }
            .filter {
                q.isEmpty() || it.title.contains(q, true) || it.summary.contains(q, true) ||
                    it.body.contains(q, true) || it.tags.any { tag -> tag.contains(q, true) }
            }
            .take(100)
            .toList()
    }
}
