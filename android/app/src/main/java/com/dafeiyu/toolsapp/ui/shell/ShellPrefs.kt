package com.dafeiyu.toolsapp.ui.shell

import android.content.Context

/** 整个工具箱页面的背景纹理；纹理画在内容下面，不再控制搜索结果表格。 */
enum class BackdropPattern { GRID, LINES, DOTS, NONE }

/** 外壳偏好：收藏（保序）、主题外观、功能图标、背景纹理。 */
object ShellPrefs {
    private const val PREFS = "dafeiyu_shell"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_DARK = "dark"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT = "accent"
    private const val KEY_ACCENT_HUE = "accent_hue"
    private const val KEY_ICON_STYLE = "icon_style"
    private const val KEY_ICON_STYLE_FOLLOW_APP = "icon_style_follow_app"
    private const val KEY_ICON_TILE_WALLPAPER = "icon_tile_wallpaper"
    private const val KEY_BACKGROUND_PATTERN = "background_pattern"
    private const val KEY_TABLE_TINT = "table_tint"
    // 以下两个旧键仅用于迁移到全局背景纹理
    private const val KEY_TABLE_TINT_MODE = "table_tint_mode"
    private const val KEY_TABLE_LINE_MODE = "table_line_mode"
    private const val KEY_APP_STYLE = "app_style"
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

    /** 界面风格：极简 / 标准 / 液态玻璃。 */
    fun appStyle(context: Context): AppStyle =
        AppStyle.of(prefs(context).getString(KEY_APP_STYLE, null))

    fun setAppStyle(context: Context, value: AppStyle) {
        prefs(context).edit().putString(KEY_APP_STYLE, value.key).apply()
    }

    fun iconStyleFollowApp(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ICON_STYLE_FOLLOW_APP, true)

    fun setIconStyleFollowApp(context: Context, follow: Boolean) {
        prefs(context).edit().putBoolean(KEY_ICON_STYLE_FOLLOW_APP, follow).apply()
    }

    /** 全局背景纹理；旧版表格底线仅作为迁移来源。 */
    fun backdropPattern(context: Context): BackdropPattern {
        val p = prefs(context)
        p.getString(KEY_BACKGROUND_PATTERN, null)?.let { stored ->
            BackdropPattern.entries.firstOrNull { it.name == stored }?.let { return it }
        }
        when (p.getString(KEY_TABLE_LINE_MODE, null)) {
            "GRID" -> return BackdropPattern.GRID
            "ROWS", "HEADER" -> return BackdropPattern.LINES
            "NONE" -> return BackdropPattern.NONE
        }
        p.getString(KEY_TABLE_TINT_MODE, null)?.let { legacy ->
            return if (legacy == "NONE") BackdropPattern.NONE else BackdropPattern.GRID
        }
        return if (p.getBoolean(KEY_TABLE_TINT, true)) BackdropPattern.GRID else BackdropPattern.NONE
    }

    fun setBackdropPattern(context: Context, value: BackdropPattern) {
        prefs(context).edit()
            .putString(KEY_BACKGROUND_PATTERN, value.name)
            .remove(KEY_TABLE_LINE_MODE)
            .remove(KEY_TABLE_TINT_MODE)
            .apply()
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
