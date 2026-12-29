package com.dafeiyu.toolsapp.feature.recommend.music

import android.content.Context

/**
 * 洛雪音源脚本的本地存储与加载。
 * 用户通过「音源管理 → 导入洛雪脚本」粘贴 URL 或脚本内容，脚本持久化在 SharedPreferences。
 */
object LxSourceStore {
    private const val PREFS = "music_hub"
    private const val KEY_SCRIPT = "lx_script"
    private const val KEY_LABEL = "lx_label"

    fun hasScript(context: Context): Boolean = !loadScript(context).isNullOrBlank()

    fun loadScript(context: Context): String? =
        context.getSharedPreferences(PREFS, 0).getString(KEY_SCRIPT, null)

    fun label(context: Context): String =
        context.getSharedPreferences(PREFS, 0).getString(KEY_LABEL, null) ?: "洛雪脚本"

    fun save(context: Context, script: String, label: String) {
        context.getSharedPreferences(PREFS, 0).edit()
            .putString(KEY_SCRIPT, script)
            .putString(KEY_LABEL, label)
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, 0).edit()
            .remove(KEY_SCRIPT)
            .remove(KEY_LABEL)
            .apply()
    }

    /** 确保洛雪脚本已加载到运行时；无脚本或加载失败返回 false。 */
    fun ensureLoaded(context: Context): Boolean {
        if (LxRuntime.isLoaded()) return true
        val script = loadScript(context) ?: return false
        return LxRuntime.load(script).isNotEmpty()
    }

    /** 清空运行时（切源/清脚本时调用）。 */
    fun unload() = LxRuntime.close()
}
