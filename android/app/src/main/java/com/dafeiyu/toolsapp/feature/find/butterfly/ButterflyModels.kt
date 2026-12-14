package com.dafeiyu.toolsapp.feature.find.butterfly

import org.json.JSONArray
import org.json.JSONObject

/**
 * 蝴蝶图鉴 —— `o41` 登录门 + `qv` 目录页；数据接口证据：
 * `api.dafeiyu-app.vip/api/data/butterflies/manifest` 与 `/directory`，未登录返回 AUTH_REQUIRED。
 * 实体名来自字符串池：ButterflySpecies / ButterflyGenus / ButterflySummary / ButterflyPhoto /
 * ButterflyDetail / ButterflyPage / ButterflyFilter / ButterflyCategories / ButterflyCategory /
 * ButterflyQuality / ButterflyWings / ButterflyProtection / ButterflySource / ButterflyFact / ButterflyLife / ButterflyManifest。
 */

data class ButterflyCategory(val id: String, val name: String, val count: Int)

data class ButterflyItem(
    val id: String,
    val name: String,
    val scientificName: String,
    val family: String,
    val regions: List<String>,
    val imageUrl: String,
    val protection: String,
)

data class ButterflyManifest(
    val schemaVersion: Int,
    val categories: List<ButterflyCategory>,
    val total: Int,
)

object ButterflyKit {
    const val TITLE = "蝴蝶图鉴"
    const val LOGIN_TITLE = "登录后浏览蝴蝶图鉴"
    const val LOGIN_DESC = "登录后即可阅读首批收录物种的照片、识别资料与来源。图鉴资料和图片不会保存到磁盘。"
    const val SEARCH_HINT = "搜索全球蝴蝶目录"
    const val SEARCH_TITLE = "搜索蝴蝶图鉴"
    const val FIRST_BATCH = "首批收录 · 非全国完整图鉴"
    const val REGION_NOTE = "地区标签并非穷尽分布，未匹配不代表当地没有该蝶。"
    const val QUALITY_NOTE = "资料经来源审校，非专家鉴定；保护状态待核实。"
    const val GENERAL_NOTE = "以下为数据集通用建议，并非每种蝴蝶的独立研究结论。"
    const val DIRECTORY = "全球蝴蝶物种名录"
    const val LOAD_FAIL = "精选和标签仍可使用，热门分类稍后再试。"
    const val EMPTY = "没有匹配的物种"
    const val BASE = "https://api.dafeiyu-app.vip/api/data/butterflies"
    const val MANIFEST_URL = "$BASE/manifest"
    const val DIRECTORY_URL = "$BASE/directory"

    fun isAuthRequired(text: String): Boolean =
        text.contains("AUTH_REQUIRED") || (text.contains("请先登录") && text.contains("账号"))

    fun parseManifest(text: String): ButterflyManifest? = runCatching {
        val root = JSONObject(text)
        val array = root.optJSONArray("categories") ?: JSONArray()
        val categories = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    ButterflyCategory(
                        id = obj.optString("id").ifBlank { obj.optString("slug") },
                        name = obj.optString("name").ifBlank { obj.optString("title") },
                        count = obj.optInt("count"),
                    )
                )
            }
        }
        ButterflyManifest(
            schemaVersion = root.optInt("schema_version", 1),
            categories = categories,
            total = root.optInt("total", categories.sumOf { it.count }),
        )
    }.getOrNull()

    fun parseDirectory(text: String): List<ButterflyItem> = runCatching {
        val root = JSONObject(text)
        val array = root.optJSONArray("items")
            ?: root.optJSONArray("species")
            ?: root.optJSONArray("data")
            ?: JSONArray()
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    ButterflyItem(
                        id = obj.optString("id").ifBlank { obj.optString("slug") },
                        name = firstNonBlank(obj, "name", "name_cn", "common_name", "title"),
                        scientificName = firstNonBlank(obj, "scientific_name", "scientificName", "latin"),
                        family = firstNonBlank(obj, "family", "family_name"),
                        regions = stringList(obj.optJSONArray("regions") ?: obj.optJSONArray("tags")),
                        imageUrl = firstNonBlank(obj, "image", "image_url", "photo", "cover"),
                        protection = firstNonBlank(obj, "protection", "protection_status", "status"),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun filter(items: List<ButterflyItem>, query: String): List<ButterflyItem> {
        val q = query.trim()
        if (q.isEmpty()) return items
        return items.filter {
            it.name.contains(q, true) || it.scientificName.contains(q, true) ||
                it.family.contains(q, true) || it.regions.any { region -> region.contains(q, true) }
        }
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val value = obj.optString(key)
            if (value.isNotBlank()) return value
        }
        return ""
    }

    private fun stringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }
}
