package com.dafeiyu.toolsapp.feature.settings.moviesources

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户从 TVBox 接口导入的「直播频道」持久化存储。
 * 与影视源分离，频道可独立增删，点击后用 ExoPlayer 播放。
 */
class UserLiveStore(context: Context) {

    private val prefs = context.getSharedPreferences("user_live_channels", Context.MODE_PRIVATE)

    fun load(): List<LiveChannel> {
        val json = prefs.getString("channels", null) ?: return emptyList()
        return runCatching { parse(json) }.getOrDefault(emptyList())
    }

    fun saveAll(list: List<LiveChannel>) {
        prefs.edit().putString("channels", serialize(list)).apply()
    }

    /** 追加频道（按播放地址去重），返回合并后的完整列表。 */
    fun add(new: List<LiveChannel>): List<LiveChannel> {
        val cur = load()
        val merged = ArrayList(cur)
        val urls = cur.map { it.url }.toMutableSet()
        for (c in new) {
            if (c.url in urls) continue
            merged.add(c)
            urls.add(c.url)
        }
        saveAll(merged)
        return merged
    }

    fun remove(url: String): List<LiveChannel> {
        val cur = load().filterNot { it.url == url }
        saveAll(cur)
        return cur
    }

    fun clear() = saveAll(emptyList())

    private fun serialize(list: List<LiveChannel>): String {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject()
                    .put("name", c.name)
                    .put("logo", c.logo)
                    .put("url", c.url),
            )
        }
        return arr.toString()
    }

    private fun parse(json: String): List<LiveChannel> {
        val arr = JSONArray(json)
        val out = ArrayList<LiveChannel>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                LiveChannel(
                    name = o.optString("name"),
                    logo = o.optString("logo"),
                    url = o.optString("url"),
                ),
            )
        }
        return out
    }
}
