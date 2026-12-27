package com.dafeiyu.toolsapp.ui.shell

import android.content.Context

/** 列表/表格的底色档位。 */
enum class TableTint(val label: String, val hint: String) {
    FOLLOW("只有表头带底", "表头一层浅底，表身留白"),
    FILL("隔行铺底色", "表头一档、隔行一档，行多时更好扫"),
    NONE("完全不铺", "只剩分隔线和文字"),
}

/** 外壳偏好：收藏（保序）、主题外观、功能图标、表格底色。 */
object ShellPrefs {
    private const val PREFS = "dafeiyu_shell"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_DARK = "dark"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT = "accent"
    private const val KEY_ACCENT_HUE = "accent_hue"
    private const val KEY_ICON_STYLE = "icon_style"
    private const val KEY_ICON_TILE_WALLPAPER = "icon_tile_wallpaper"
    private const val KEY_TABLE_TINT = "table_tint"
    private const val KEY_TABLE_TINT_MODE = "table_tint_mode"
    private const val KEY_WHALE_NO = "whale_no"
    private const val KEY_CABIN_BOND = "cabin_bond"
    private const val KEY_CABIN_VISIT = "cabin_visit"
    private const val KEY_CABIN_MOOD = "cabin_mood"
    private const val KEY_STAR_LOGIN = "star_login"
    private const val KEY_STAR_AT = "star_at"
    private const val KEY_RECENT_TOOLS = "recent_tools"
    private const val SEARCH_PREFS = "function_search"
    private const val KEY_SEARCH_RECENT = "recent"

    /** 首页「最近使用」保留的最大个数。 */
    const val RECENT_LIMIT = 12

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favorites(context: Context): List<String> =
        prefs(context).getString(KEY_FAVORITES, "").orEmpty()
            .split('|').filter { it.isNotBlank() }

    fun isFavorite(context: Context, route: String): Boolean =
        favorites(context).contains(route)

    /** 返回 true 表示本次变为已收藏。 */
    fun toggleFavorite(context: Context, route: String): Boolean {
        val list = favorites(context).toMutableList()
        val added = if (list.contains(route)) {
            list.remove(route)
            false
        } else {
            list.add(route)
            true
        }
        prefs(context).edit().putString(KEY_FAVORITES, list.joinToString("|")).apply()
        return added
    }

    fun removeFavorite(context: Context, route: String) {
        val list = favorites(context).toMutableList()
        list.remove(route)
        prefs(context).edit().putString(KEY_FAVORITES, list.joinToString("|")).apply()
    }

    fun clearFavorites(context: Context) {
        prefs(context).edit().remove(KEY_FAVORITES).apply()
    }

    // ---------------------------------------------------------------- 最近使用 / 搜索记录

    /** 最近打开过的工具路由，新的在前。 */
    fun recentTools(context: Context): List<String> =
        prefs(context).getString(KEY_RECENT_TOOLS, "").orEmpty()
            .split('|').filter { it.isNotBlank() }

    /** 打开工具时记一笔：去重后放到最前，最多保留 [RECENT_LIMIT] 个。 */
    fun recordRecentTool(context: Context, route: String) {
        if (route.isBlank() || route.startsWith("__")) return
        val list = recentTools(context).toMutableList()
        list.remove(route)
        list.add(0, route)
        while (list.size > RECENT_LIMIT) list.removeAt(list.lastIndex)
        prefs(context).edit().putString(KEY_RECENT_TOOLS, list.joinToString("|")).apply()
    }

    fun clearRecentTools(context: Context) {
        prefs(context).edit().remove(KEY_RECENT_TOOLS).apply()
    }

    /** 工作台搜索框的历史关键词（旧的在前，新的在末尾）。 */
    fun searchHistory(context: Context): List<String> =
        context.getSharedPreferences(SEARCH_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SEARCH_RECENT, "").orEmpty()
            .split('\n').filter { it.isNotBlank() }

    fun saveSearchHistory(context: Context, keywords: List<String>) {
        context.getSharedPreferences(SEARCH_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SEARCH_RECENT, keywords.joinToString("\n")).apply()
    }

    fun clearSearchHistory(context: Context) {
        context.getSharedPreferences(SEARCH_PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_SEARCH_RECENT).apply()
    }

    // ---------------------------------------------------------------- 主题外观

    /** 兼容旧版：只存过深色开关的用户，迁移成「深色 / 浅色」。 */
    fun themeMode(context: Context): ThemeMode {
        val raw = prefs(context).getString(KEY_THEME_MODE, null)
        if (raw == null) return if (prefs(context).getBoolean(KEY_DARK, false)) ThemeMode.DARK else ThemeMode.SYSTEM
        return ThemeMode.of(raw)
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    /** 旧接口：深色开关直接映射成主题模式。 */
    fun dark(context: Context): Boolean = themeMode(context) == ThemeMode.DARK

    fun setDark(context: Context, value: Boolean) {
        setThemeMode(context, if (value) ThemeMode.DARK else ThemeMode.LIGHT)
    }

    fun accent(context: Context): String = prefs(context).getString(KEY_ACCENT, AccentPalette.MIST.key)!!

    fun setAccent(context: Context, palette: AccentPalette) {
        prefs(context).edit().putString(KEY_ACCENT, palette.key).apply()
    }

    /** 自定义色相，0..1。 */
    fun customHue(context: Context): Float = prefs(context).getFloat(KEY_ACCENT_HUE, 0.62f)

    fun setCustomHue(context: Context, hue: Float) {
        prefs(context).edit().putFloat(KEY_ACCENT_HUE, hue).apply()
    }

    /** 功能图标样式：扁平双色 / 极简几何 / 玻璃渐变。 */
    fun iconStyle(context: Context): IconStyle =
        IconStyle.of(prefs(context).getString(KEY_ICON_STYLE, null))

    fun setIconStyle(context: Context, style: IconStyle) {
        prefs(context).edit().putString(KEY_ICON_STYLE, style.key).apply()
    }

    /**
     * 功能图标的磁贴底色是否跟着主题/壁纸取色走。
     * 关掉后固定用安装包里的奶油底色（#F7F2E8），不再随壁纸变色。
     */
    fun iconTileFollowWallpaper(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ICON_TILE_WALLPAPER, true)

    fun setIconTileFollowWallpaper(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_ICON_TILE_WALLPAPER, value).apply()
    }

    /**
     * 表格底色三档：
     * FOLLOW 只有表头一浅底、FILL 表头 + 隔行、NONE 全不铺只剩线。
     */
    fun tableTint(context: Context): TableTint {
        val p = prefs(context)
        p.getString(KEY_TABLE_TINT_MODE, null)?.let { stored ->
            return runCatching { TableTint.valueOf(stored) }.getOrDefault(TableTint.FILL)
        }
        // 旧版是布尔开关，按旧值搬一次
        return if (p.getBoolean(KEY_TABLE_TINT, true)) TableTint.FILL else TableTint.NONE
    }

    fun setTableTint(context: Context, value: TableTint) {
        prefs(context).edit().putString(KEY_TABLE_TINT_MODE, value.name).apply()
    }

    // ------------------------------------------------------------------ 肥鱼小屋

    /** 门牌号，0 表示还没领取。 */
    fun whaleNo(context: Context): Int = prefs(context).getInt(KEY_WHALE_NO, 0)

    fun setWhaleNo(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_WHALE_NO, value).apply()
    }

    /** 默契值：她记住你多少次。 */
    fun cabinBond(context: Context): Int = prefs(context).getInt(KEY_CABIN_BOND, 0)

    fun setCabinBond(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_CABIN_BOND, value).apply()
    }

    /** 上次进屋的时间（毫秒），0 表示第一次。 */
    fun cabinLastVisit(context: Context): Long = prefs(context).getLong(KEY_CABIN_VISIT, 0L)

    fun setCabinLastVisit(context: Context, value: Long) {
        prefs(context).edit().putLong(KEY_CABIN_VISIT, value).apply()
    }

    /** 已通过 Star 验证的 GitHub 用户名，空表示还没验证。 */
    fun starLogin(context: Context): String = prefs(context).getString(KEY_STAR_LOGIN, "").orEmpty()

    fun setStarLogin(context: Context, login: String) {
        prefs(context).edit().putString(KEY_STAR_LOGIN, login).apply()
    }

    /** 验证通过的时间（毫秒），0 表示没验过。 */
    fun starAt(context: Context): Long = prefs(context).getLong(KEY_STAR_AT, 0L)

    fun setStarAt(context: Context, value: Long) {
        prefs(context).edit().putLong(KEY_STAR_AT, value).apply()
    }

    /** 心境偏好：清晨 / 午后 / 黄昏 / 夜航。 */
    fun cabinMood(context: Context): String = prefs(context).getString(KEY_CABIN_MOOD, "DUSK")!!

    fun setCabinMood(context: Context, value: String) {
        prefs(context).edit().putString(KEY_CABIN_MOOD, value).apply()
    }
}
