package com.dafeiyu.toolsapp.feature.settings.moviesources

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户从 TVBox / 影视仓接口导入的「自定义影视源」持久化存储。
 * 与内置 [MovieSourceCatalog] 分离，导入源可独立增删，并参与影视聚合搜索。
 */
class UserMovieSourceStore(context: Context) {

    private val prefs = context.getSharedPreferences("user_movie_sources", Context.MODE_PRIVATE)

    fun load(): List<MovieSource> {
        val json = prefs.getString("sources", null) ?: return emptyList()
        return runCatching { parse(json) }.getOrDefault(emptyList())
    }

    fun saveAll(list: List<MovieSource>) {
        prefs.edit().putString("sources", serialize(list)).apply()
    }

    /** 追加导入（按 apiBase 去重，内置源不重复导入），返回合并后的完整列表。 */
    fun add(new: List<MovieSource>): List<MovieSource> {
        val builtinApis = MovieSourceCatalog.apis.map { it.apiBase.lowercase().trimEnd('/') }.toSet()
        val cur = load()
        val curApis = cur.map { it.apiBase.lowercase().trimEnd('/') }.toMutableSet()
        val merged = ArrayList(cur)
        for (s in new) {
            val key = s.apiBase.lowercase().trimEnd('/')
            if (key in curApis || key in builtinApis) continue
            merged.add(s)
            curApis.add(key)
        }
        saveAll(merged)
        return merged
    }

    fun remove(id: String): List<MovieSource> {
        val cur = load().filterNot { it.id == id }
        saveAll(cur)
        return cur
    }

    fun clear() = saveAll(emptyList())

    private fun serialize(list: List<MovieSource>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("kind", s.kind.name)
                    .put("summary", s.summary)
                    .put("apiBase", s.apiBase)
                    .put("searchable", s.searchable)
                    .put("defaultEnabled", s.defaultEnabled),
            )
        }
        return arr.toString()
    }

    private fun parse(json: String): List<MovieSource> {
        val arr = JSONArray(json)
        val out = ArrayList<MovieSource>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val kind = runCatching { SourceKind.valueOf(o.optString("kind")) }
                .getOrDefault(SourceKind.API)
            out.add(
                MovieSource(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    kind = kind,
                    summary = o.optString("summary"),
                    apiBase = o.optString("apiBase"),
                    searchable = o.optBoolean("searchable", true),
                    defaultEnabled = o.optBoolean("defaultEnabled", true),
                ),
            )
        }
        return out
    }
}
