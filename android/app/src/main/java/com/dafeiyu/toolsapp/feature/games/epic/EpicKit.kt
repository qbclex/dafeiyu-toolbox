package com.dafeiyu.toolsapp.feature.games.epic

import org.json.JSONArray
import org.json.JSONObject

object EpicKit {
    const val TITLE = "Epic喜加一"
    const val URL = "https://store-site-backend-static-ipv4.ak.epicgames.com/freeGamesPromotions?locale=zh-CN&country=CN&allowCountries=CN"
    const val STORE_PREFIX = "https://store.epicgames.com/zh-CN/p/"
    const val EMPTY = "本周暂未开放领取"
    const val FAIL = "接口请求失败，请稍后重试"
    const val FREE_NOW = "立即领取"
    const val FREE_SOON = "即将免费"

    data class Game(
        val title: String,
        val description: String,
        val seller: String,
        val start: String,
        val end: String,
        val url: String,
        val image: String?,
        val freeNow: Boolean,
    )

    fun parse(body: String): List<Game> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val elements = root.optJSONObject("data")
            ?.optJSONObject("Catalog")
            ?.optJSONObject("searchStore")
            ?.optJSONArray("elements") ?: return emptyList()
        val out = mutableListOf<Game>()
        for (i in 0 until elements.length()) {
            val o = elements.optJSONObject(i) ?: continue
            val title = o.optString("title").trim()
            if (title.isEmpty()) continue
            val promo = o.optJSONObject("promotions") ?: continue
            val now = firstOffer(promo.optJSONArray("promotionalOffers"))
            val soon = firstOffer(promo.optJSONArray("upcomingPromotionalOffers"))
            if (now == null && soon == null) continue
            val active = now ?: soon
            val slug = slugOf(o)
            out += Game(
                title = title,
                description = o.optString("description", ""),
                seller = o.optString("seller", ""),
                start = active?.optString("startDate", "").orEmpty(),
                end = active?.optString("endDate", "").orEmpty(),
                url = STORE_PREFIX + slug,
                image = imageOf(o),
                freeNow = now != null,
            )
        }
        return out
    }

    private fun firstOffer(array: JSONArray?): JSONObject? {
        if (array == null || array.length() == 0) return null
        val group = array.optJSONObject(0) ?: return null
        val list = group.optJSONArray("promotionalOffers") ?: return null
        return list.optJSONObject(0)
    }

    private fun slugOf(o: JSONObject): String {
        o.optJSONArray("offerMappings")?.optJSONObject(0)?.let {
            val slug = it.optString("pageSlug")
            if (slug.isNotBlank()) return slug
        }
        o.optJSONObject("catalogNs")?.optJSONArray("mappings")?.optJSONObject(0)?.let {
            val slug = it.optString("pageSlug")
            if (slug.isNotBlank()) return slug
        }
        return o.optString("productSlug").ifBlank { o.optString("urlSlug") }
    }

    private fun imageOf(o: JSONObject): String? {
        val images = o.optJSONObject("keyImages") ?: return null
        val keys = images.keys()
        while (keys.hasNext()) {
            val v = images.optJSONObject(keys.next()) ?: continue
            val url = v.optString("url")
            if (url.isNotBlank()) return url
        }
        return null
    }

    fun dateText(iso: String): String {
        if (iso.length < 10) return iso
        val date = iso.take(10)
        val time = if (iso.length >= 16) iso.substring(11, 16) else ""
        return if (time.isEmpty()) date else "$date $time"
    }

    /** 官方接口响应较慢时先展示内置示例，保证首屏立刻可用。 */
    fun offline(): List<Game> = listOf(
        Game("星海远征", "探索未知星域的科幻冒险", "Nova Studio", "2026-12-11T16:00:00.000Z", "2026-12-18T16:00:00.000Z", STORE_PREFIX + "star-voyage", null, true),
        Game("夜色旅人", "一场关于旅途与归宿的叙事游戏", "Lantern Works", "2026-12-18T16:00:00.000Z", "2026-12-25T16:00:00.000Z", STORE_PREFIX + "night-traveler", null, false),
        Game("齿轮之城", "建造你的蒸汽机械都市", "Cogwheel Games", "2026-12-18T16:00:00.000Z", "2026-12-25T16:00:00.000Z", STORE_PREFIX + "gear-city", null, false),
    )
}
