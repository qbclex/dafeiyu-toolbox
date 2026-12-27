package com.dafeiyu.toolsapp.feature.system.download

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import org.json.JSONObject

/**
 * 下载来源记录：各工具把文件保存到「大肥鱼」文件夹后调用 [record] 记一笔，
 * 下载管理列表据此显示「来自 某某工具」。只是轻量索引（URI / 文件名 → 工具名），
 * 不保存文件内容；查不到记录的历史文件统一显示为本地文件。
 */
object DownloadCenter {
    private const val PREFS = "download_center"
    private const val KEY_RECORDS = "records"
    private const val KEY_NAMES = "names"
    private const val MAX_ENTRIES = 400

    fun record(context: Context, uri: Uri?, name: String?, tool: String) {
        if (tool.isBlank() || (uri == null && name.isNullOrBlank())) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (uri != null) {
            put(prefs, KEY_RECORDS, uri.toString(), tool, now)
        }
        if (!name.isNullOrBlank()) {
            put(prefs, KEY_NAMES, name, tool, now)
        }
    }

    fun labelFor(context: Context, uri: String?, name: String): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val records = decode(prefs.getString(KEY_RECORDS, null))
        if (uri != null) records[uri]?.let { return it.first }
        val names = decode(prefs.getString(KEY_NAMES, null))
        return names[name]?.first
    }

    /** 把记录挂到扫描结果上（按 URI 或文件名匹配）。 */
    fun attachLabels(context: Context, items: List<DownloadFileItem>): List<DownloadFileItem> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val records = decode(prefs.getString(KEY_RECORDS, null))
        val names = decode(prefs.getString(KEY_NAMES, null))
        if (records.isEmpty() && names.isEmpty()) return items
        return items.map { item ->
            val label = item.uri?.let { records[it]?.first } ?: names[item.name]?.first
            if (label == null || label == item.toolLabel) item else item.copy(toolLabel = label)
        }
    }

    private fun put(prefs: SharedPreferences, key: String, mapKey: String, tool: String, at: Long) {
        val map = decode(prefs.getString(key, null)).toMutableMap()
        map[mapKey] = tool to at
        while (map.size > MAX_ENTRIES) {
            val oldest = map.entries.minByOrNull { it.value.second }?.key ?: break
            map.remove(oldest)
        }
        val json = JSONObject()
        map.forEach { (k, v) -> json.put(k, "${v.first}\u0001${v.second}") }
        prefs.edit().putString(key, json.toString()).apply()
    }

    private fun decode(raw: String?): Map<String, Pair<String, Long>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            val out = HashMap<String, Pair<String, Long>>(json.length())
            json.keys().forEach { key ->
                val value = json.optString(key, "")
                val sep = value.lastIndexOf('\u0001')
                if (sep > 0) {
                    val tool = value.substring(0, sep)
                    val at = value.substring(sep + 1).toLongOrNull() ?: 0L
                    out[key] = tool to at
                }
            }
            out
        }.getOrDefault(emptyMap())
    }
}