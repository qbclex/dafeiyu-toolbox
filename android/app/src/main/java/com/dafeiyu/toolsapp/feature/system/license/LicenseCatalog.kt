package com.dafeiyu.toolsapp.feature.system.license

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 许可证目录 —— 数据源是包内资产 `assets/open_source/catalog.json`
 * （Release 运行时解析快照）与 `open_source/notices/` 下的许可正文。
 * 屏入口 `s49.B`；三类分组与"待核验"标记来自该屏文案。
 */
enum class LicenseCategory(val title: String) {
    DIRECT("直接开源依赖"),
    TRANSITIVE("传递开源依赖"),
    ASSET("随包开源资源"),
}

data class LicenseEntry(
    val id: String,
    val name: String,
    val group: String,
    val version: String,
    val license: String,
    val kind: String,
    val direct: Boolean,
    val projectUrl: String,
    val licenseUrls: List<String>,
    val evidenceUrls: List<String>,
    val noticePaths: List<String>,
    val notes: String,
) {
    val pending: Boolean get() = kind == "pending"

    val category: LicenseCategory
        get() = when (kind) {
            "asset", "pending" -> LicenseCategory.ASSET
            "transitive" -> LicenseCategory.TRANSITIVE
            else -> if (direct) LicenseCategory.DIRECT else LicenseCategory.TRANSITIVE
        }
}

object LicenseCatalog {

    fun parse(json: String): List<LicenseEntry> {
        val root = Json.parseToJsonElement(json).jsonObject
        val arr = root["entries"]?.jsonArray ?: return emptyList()
        return arr.map { it.jsonObject.toEntry() }
    }

    private fun JsonObject.toEntry(): LicenseEntry = LicenseEntry(
        id = str("id"),
        name = str("name"),
        group = str("group"),
        version = str("version"),
        license = str("license"),
        kind = str("kind"),
        direct = this["direct"]?.jsonPrimitive?.contentOrNull == "true",
        projectUrl = str("url"),
        licenseUrls = strings("licenseUrls"),
        evidenceUrls = strings("evidenceUrls"),
        noticePaths = strings("noticePaths"),
        notes = str("notes"),
    )

    private fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull ?: ""

    private fun JsonObject.strings(key: String): List<String> =
        this[key]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()

    fun counts(entries: List<LicenseEntry>): Map<LicenseCategory, Int> =
        entries.groupingBy { it.category }.eachCount()
}
