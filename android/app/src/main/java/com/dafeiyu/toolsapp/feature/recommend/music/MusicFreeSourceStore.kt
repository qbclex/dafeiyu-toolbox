package com.dafeiyu.toolsapp.feature.recommend.music

import android.content.Context

/**
 * MusicFree 音源插件的本地存储与加载。
 * MusicFree 插件是 commonjs 模块（module.exports = { search, getMediaSource, … }），
 * 与洛雪脚本是两套协议，所以单独用一套存储 key。
 */
object MusicFreeSourceStore {
    private const val PREFS = "music_hub"
    private const val KEY_SCRIPT = "mf_script"
    private const val KEY_LABEL = "mf_label"

    fun hasScript(context: Context): Boolean = !loadScript(context).isNullOrBlank()

    fun loadScript(context: Context): String? =
        context.getSharedPreferences(PREFS, 0).getString(KEY_SCRIPT, null)

    fun label(context: Context): String =
        context.getSharedPreferences(PREFS, 0).getString(KEY_LABEL, null) ?: "MusicFree 插件"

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

    /** 确保插件已加载到运行时；无脚本或加载失败返回 false。 */
    fun ensureLoaded(context: Context): Boolean {
        if (MusicFreeRuntime.isLoaded()) return true
        val script = loadScript(context) ?: return false
        return MusicFreeRuntime.load(script)
    }

    fun unload() = MusicFreeRuntime.close()
}
