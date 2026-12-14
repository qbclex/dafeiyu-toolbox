package com.dafeiyu.toolsapp.feature.system.settings

import java.util.Locale

/**
 * 设置屏数据层 —— 对比 `qra.$g`、`qra.<clinit>`、`ira.b`、`x80.a`、`pt8`、`ml7`、`f7d`、
 * `vt7`、`sya`、`ldc` 的常量与默认值。选项文案逐字保留，未证实的默认值在此处标注。
 */

data class ChoiceOption<T>(val value: T, val label: String, val description: String)

sealed class SettingsRow {
    abstract val title: String
    abstract val description: String

    data class Choice(
        override val title: String,
        override val description: String,
        val value: String,
    ) : SettingsRow()

    data class Toggle(
        override val title: String,
        override val description: String,
        val checked: Boolean,
        val enabled: Boolean = true,
        val note: String? = null,
    ) : SettingsRow()

    data class ColorPicker(
        override val title: String,
        override val description: String,
        val selected: Int,
        val dynamic: Boolean,
    ) : SettingsRow()

    data class Link(
        override val title: String,
        override val description: String,
        val route: String,
        val value: String? = null,
    ) : SettingsRow()
}

data class SettingsSection(val title: String, val description: String)

object SettingsCatalog {
    val DAFEIYU_GREEN = 0xFF1A6B52.toInt()

    val presetColors: List<Pair<Int, String>> = listOf(
        0xFF4285F4.toInt() to "蓝色",
        0xFF0F9D58.toInt() to "绿色",
        0xFFDB4437.toInt() to "红色",
        0xFFF4B400.toInt() to "琥珀",
        0xFF9C27B0.toInt() to "紫色",
        0xFF00BCD4.toInt() to "青色",
        0xFFFF5722.toInt() to "橙色",
        0xFF607D8B.toInt() to "蓝灰",
        0xFFE91E63.toInt() to "粉色",
        0xFF3F51B5.toInt() to "靛蓝",
        0xFF009688.toInt() to "蓝绿",
        0xFF795548.toInt() to "棕色",
        DAFEIYU_GREEN to "大肥鱼绿",
    )

    val themeModes: List<ChoiceOption<Int>> = listOf(
        ChoiceOption(2, "跟随系统", "根据系统暗色模式自动切换"),
        ChoiceOption(0, "浅色", "始终使用浅色主题"),
        ChoiceOption(1, "深色", "始终使用深色主题"),
    )

    val paletteStyles: List<ChoiceOption<Int>> = listOf(
        ChoiceOption(0, "色调点缀", "TonalSpot · 默认，柔和协调"),
        ChoiceOption(1, "中性", "Neutral · 低饱和、偏灰"),
        ChoiceOption(2, "鲜艳", "Vibrant · 高对比、醒目"),
        ChoiceOption(3, "表现力", "Expressive · 活泼、表现力强"),
        ChoiceOption(4, "彩虹", "Rainbow · 多彩跳跃"),
        ChoiceOption(5, "果盘", "FruitSalad · 明快多彩"),
        ChoiceOption(6, "单色", "Monochrome · 近乎单色"),
        ChoiceOption(7, "保真", "Fidelity · 贴近种子色"),
        ChoiceOption(8, "内容", "Content · 由内容色推导"),
    )

    val transitions: List<ChoiceOption<Int>> = listOf(
        ChoiceOption(0, "无", "几乎无动画，瞬间切页"),
        ChoiceOption(1, "滑动", "当前页横向滑出，类系统返回"),
        ChoiceOption(2, "缩放", "当前页缩小淡出，卡片式转场"),
        ChoiceOption(3, "淡入", "前后页面交叉淡入淡出"),
        ChoiceOption(4, "竖滑", "当前页向下退出，纵向层级"),
        ChoiceOption(5, "手势跟随", "顶层缩放并右移，直接露出上一页；Android 15+ 支持系统跟手预览"),
    )

    const val TRANSITION_HINT =
        "在下方预览区左右（竖滑样式为上下）拖动查看效果。Android 15+ 默认支持系统跟手预览；" +
            "Android 14 通常需在开发者选项中开启预测性返回动画。"

    val toolPageStyles: List<ChoiceOption<String>> = listOf(
        ChoiceOption("TITLE_ONLY", "瀑布流", "分类展开后以文字胶囊排布工具"),
        ChoiceOption("ICON_WITH_TITLE", "网格", "纵向分类导航与可折叠网格，支持滚动联动"),
        ChoiceOption("LIST", "列表", "全部工具按字母顺序排列，字母索引吸顶"),
    )

    val fontScales: List<ChoiceOption<Int>> = listOf(
        ChoiceOption(0, "跟随系统", "使用系统字体大小设置"),
        ChoiceOption(1, "超小", "0.85x 缩放"),
        ChoiceOption(2, "小", "0.92x 缩放"),
        ChoiceOption(3, "正常", "1.0x 标准大小"),
        ChoiceOption(4, "大", "1.15x 放大"),
        ChoiceOption(5, "超大", "1.3x 大幅放大"),
    )

    fun fontScaleFactor(value: Int): Float = when (value) {
        1 -> 0.85f
        2 -> 0.92f
        3 -> 1.0f
        4 -> 1.15f
        5 -> 1.3f
        else -> 1.0f
    }

    val downloadEngines: List<ChoiceOption<Int>> = listOf(
        ChoiceOption(0, "系统下载", "默认。系统 DownloadManager，进度在系统下载通知中显示；不支持暂停/断点"),
        ChoiceOption(1, "内置下载", "OkHttp 实现，支持断点续传与请求头；进度在应用通知中显示（需通知权限）"),
    )

    val musicQualities: List<ChoiceOption<String>> = listOf(
        ChoiceOption("128kmp3", "标准 128K", "128kmp3"),
        ChoiceOption("192kmp3", "较高 192K", "192kmp3"),
        ChoiceOption("320kmp3", "极高 320K", "320kmp3"),
        ChoiceOption("2000kflac", "无损 FLAC", "2000kflac"),
    )

    /** 音乐源选择：选项名取自功能目录的四条搜索路由；持久化键为推断（原包未暴露开关类）。 */
    val musicSources: List<ChoiceOption<String>> = listOf(
        ChoiceOption("119", "119音乐", "实验室待定 · 在线音乐搜索播放"),
        ChoiceOption("liuyun", "流云音乐", "在线音乐搜索播放"),
        ChoiceOption("chuixue", "吹雪音乐", "在线音乐搜索播放"),
        ChoiceOption("baiji", "白姬音乐", "在线音乐搜索播放"),
    )

    val speeds: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)

    val unWallpaperQualities: List<String> = listOf(
        "小图 · 400px",
        "中图 · 1080px",
        "大图 · 2560px",
        "原图（最高画质）",
    )

    val scraftWallpaperQualities: List<String> = listOf("适配图", "方图")

    val navBarStyles: List<ChoiceOption<String>> = listOf(
        ChoiceOption("md3e", "MD3E", "MD3E 短底栏 · 基准高度 64dp"),
        ChoiceOption("traditional", "传统", "传统 MD3 底栏 · 基准高度 80dp"),
    )

    val skeletonStyles: List<ChoiceOption<String>> = listOf(
        ChoiceOption("pulse", "呼吸脉冲", "Pulse"),
        ChoiceOption("shimmer", "扫光", "Shimmer"),
        ChoiceOption("static", "静态", "Static"),
    )

    val sections: List<SettingsSection> = listOf(
        SettingsSection("主题", "外观、配色、字体、工具页与页面动画"),
        SettingsSection("应用", "下载方式与缓存管理"),
        SettingsSection("影视", "搜索源开关与资源站接口"),
        SettingsSection("音乐", "解析音源与音质"),
        SettingsSection("播放器", "默认与长按播放倍速"),
        SettingsSection("壁纸", "Un与Scraft默认预览画质"),
        SettingsSection("界面", "底栏显示样式、加载占位样式"),
    )

    fun formatSpeed(value: Float): String {
        val text = if (value * 10f == (value * 10f).toInt().toFloat()) {
            String.format(Locale.US, "%.1f", value)
        } else {
            String.format(Locale.US, "%.2f", value)
        }
        return text + "x"
    }

    fun nearestSpeed(value: Float): Float = speeds.minByOrNull { kotlin.math.abs(it - value) } ?: 1.0f

    fun labelOf(options: List<ChoiceOption<Int>>, value: Int): String =
        options.firstOrNull { it.value == value }?.label ?: options.first().label

    fun labelOfString(options: List<ChoiceOption<String>>, value: String): String =
        options.firstOrNull { it.value == value }?.label ?: options.first().label
}

data class SettingsState(
    val themeMode: Int = 2,
    val seedColor: Int = 0,
    val lastCustomSeed: Int = 0,
    val paletteStyle: Int = 0,
    val transitionStyle: Int = 0,
    val toolsPageStyle: String = "ICON_WITH_TITLE",
    val fontScale: Int = 0,
    val downloadEngine: Int = 0,
    val musicPlayQuality: String = "128kmp3",
    val musicDownloadQuality: String = "2000kflac",
    val musicSource: String = "119",
    val defaultSpeed: Float = 1.0f,
    val longPressSpeed: Float = 3.0f,
    val unWallpaperQuality: Int = 0,
    val scraftWallpaperQuality: Int = 0,
    val navBarStyle: String = "md3e",
    val skeletonStyle: String = "pulse",
) {
    val dynamicColor: Boolean get() = seedColor == 0
    val effectiveSeed: Int get() = if (seedColor == 0) SettingsCatalog.DAFEIYU_GREEN else seedColor
}

interface SettingsBackend {
    fun getInt(prefs: String, key: String, def: Int): Int
    fun putInt(prefs: String, key: String, value: Int)
    fun getString(prefs: String, key: String, def: String?): String?
    fun putString(prefs: String, key: String, value: String)
    fun getFloat(prefs: String, key: String, def: Float): Float
    fun putFloat(prefs: String, key: String, value: Float)
}

class SettingsIo(private val backend: SettingsBackend) {
    fun load(): SettingsState = SettingsState(
        themeMode = themeMode(),
        seedColor = backend.getInt(APP, "seed_color", 0),
        lastCustomSeed = backend.getInt(APP, "last_custom_seed", 0),
        paletteStyle = paletteStyle(),
        transitionStyle = transitionStyle(),
        toolsPageStyle = toolsPageStyle(),
        fontScale = fontScale(),
        downloadEngine = downloadEngine(),
        musicPlayQuality = musicPlayQuality(),
        musicDownloadQuality = musicDownloadQuality(),
        musicSource = musicSource(),
        defaultSpeed = SettingsCatalog.nearestSpeed(
            backend.getFloat("player_prefs", "default_speed", 1.0f)
        ),
        longPressSpeed = SettingsCatalog.nearestSpeed(
            backend.getFloat("player_prefs", "long_press_speed", 3.0f)
        ),
        unWallpaperQuality = wallpaper("un"),
        scraftWallpaperQuality = wallpaper("scraft"),
        navBarStyle = navBarStyle(),
        skeletonStyle = skeletonStyle(),
    )

    fun setThemeMode(state: SettingsState, value: Int): SettingsState {
        val v = value.takeIf { it in 0..2 } ?: 2
        backend.putInt(APP, "theme_mode", v)
        return state.copy(themeMode = v)
    }

    fun setDynamicColor(state: SettingsState, enabled: Boolean): SettingsState {
        val v = if (enabled) 0 else state.lastCustomSeed.takeIf { it != 0 }
            ?: SettingsCatalog.DAFEIYU_GREEN
        if (!enabled) backend.putInt(APP, "last_custom_seed", v)
        backend.putInt(APP, "seed_color", v)
        return state.copy(seedColor = v)
    }

    fun setSeedColor(state: SettingsState, color: Int): SettingsState {
        backend.putInt(APP, "seed_color", color)
        backend.putInt(APP, "last_custom_seed", color)
        return state.copy(seedColor = color, lastCustomSeed = color)
    }

    fun setPaletteStyle(state: SettingsState, value: Int): SettingsState {
        val v = value.coerceIn(0, SettingsCatalog.paletteStyles.last().value)
        backend.putInt(APP, "palette_style", v)
        return state.copy(paletteStyle = v)
    }

    fun setTransitionStyle(state: SettingsState, value: Int): SettingsState {
        val v = value.takeIf { it in 0..5 } ?: 0
        backend.putInt(NAV_ANIM, "back_anim_style", v)
        return state.copy(transitionStyle = v)
    }

    fun setToolsPageStyle(state: SettingsState, value: String): SettingsState {
        val v = if (SettingsCatalog.toolPageStyles.any { it.value == value }) {
            value
        } else {
            "ICON_WITH_TITLE"
        }
        backend.putString(TOOLS_PAGE, "style", v)
        return state.copy(toolsPageStyle = v)
    }

    fun setFontScale(state: SettingsState, value: Int): SettingsState {
        val v = value.takeIf { it in 0..5 } ?: 0
        backend.putInt(APP, "font_scale", v)
        return state.copy(fontScale = v)
    }

    fun setDownloadEngine(state: SettingsState, value: Int): SettingsState {
        val v = value.takeIf { it in 0..1 } ?: 0
        backend.putInt(DOWNLOAD, "engine_type", v)
        return state.copy(downloadEngine = v)
    }

    fun setMusicPlayQuality(state: SettingsState, value: String): SettingsState {
        val v = value.takeIf { q -> SettingsCatalog.musicQualities.any { it.value == q } } ?: "128kmp3"
        backend.putString(MUSIC, "play_quality", v)
        return state.copy(musicPlayQuality = v)
    }

    fun setMusicDownloadQuality(state: SettingsState, value: String): SettingsState {
        val v = value.takeIf { q -> SettingsCatalog.musicQualities.any { it.value == q } } ?: "2000kflac"
        backend.putString(MUSIC, "download_quality", v)
        return state.copy(musicDownloadQuality = v)
    }

    fun setMusicSource(state: SettingsState, value: String): SettingsState {
        val v = value.takeIf { q -> SettingsCatalog.musicSources.any { it.value == q } } ?: "119"
        backend.putString(MUSIC, "source", v)
        return state.copy(musicSource = v)
    }

    fun setDefaultSpeed(state: SettingsState, value: Float): SettingsState {
        val v = SettingsCatalog.nearestSpeed(value)
        backend.putFloat("player_prefs", "default_speed", v)
        return state.copy(defaultSpeed = v)
    }

    fun setLongPressSpeed(state: SettingsState, value: Float): SettingsState {
        val v = SettingsCatalog.nearestSpeed(value)
        backend.putFloat("player_prefs", "long_press_speed", v)
        return state.copy(longPressSpeed = v)
    }

    fun setWallpaperQuality(state: SettingsState, source: String, index: Int): SettingsState {
        val options = if (source == "scraft") {
            SettingsCatalog.scraftWallpaperQualities
        } else {
            SettingsCatalog.unWallpaperQualities
        }
        val v = index.coerceIn(0, options.lastIndex)
        backend.putInt(WALLPAPER, source, v)
        return if (source == "scraft") {
            state.copy(scraftWallpaperQuality = v)
        } else {
            state.copy(unWallpaperQuality = v)
        }
    }

    fun setNavBarStyle(state: SettingsState, value: String): SettingsState {
        val v = value.takeIf { q -> SettingsCatalog.navBarStyles.any { it.value == q } } ?: "md3e"
        backend.putString(APP, "navigation_bar_style", v)
        return state.copy(navBarStyle = v)
    }

    fun setSkeletonStyle(state: SettingsState, value: String): SettingsState {
        val v = value.takeIf { q -> SettingsCatalog.skeletonStyles.any { it.value == q } } ?: "pulse"
        backend.putString(LOADING, "skeleton_style", v)
        return state.copy(skeletonStyle = v)
    }

    private fun themeMode(): Int =
        backend.getInt(APP, "theme_mode", 2).takeIf { it in 0..2 } ?: 2

    private fun paletteStyle(): Int =
        backend.getInt(APP, "palette_style", 0).coerceIn(0, SettingsCatalog.paletteStyles.last().value)

    private fun transitionStyle(): Int =
        backend.getInt(NAV_ANIM, "back_anim_style", 0).takeIf { it in 0..5 } ?: 0

    private fun toolsPageStyle(): String =
        backend.getString(TOOLS_PAGE, "style", null)
            ?.takeIf { q -> SettingsCatalog.toolPageStyles.any { it.value == q } }
            ?: "ICON_WITH_TITLE"

    private fun fontScale(): Int =
        backend.getInt(APP, "font_scale", 0).takeIf { it in 0..5 } ?: 0

    private fun downloadEngine(): Int =
        backend.getInt(DOWNLOAD, "engine_type", 0).takeIf { it in 0..1 } ?: 0

    private fun musicPlayQuality(): String =
        backend.getString(MUSIC, "play_quality", null)
            ?.takeIf { q -> SettingsCatalog.musicQualities.any { it.value == q } }
            ?: "128kmp3"

    private fun musicDownloadQuality(): String =
        backend.getString(MUSIC, "download_quality", null)
            ?.takeIf { q -> SettingsCatalog.musicQualities.any { it.value == q } }
            ?: "2000kflac"

    private fun musicSource(): String =
        backend.getString(MUSIC, "source", null)
            ?.takeIf { q -> SettingsCatalog.musicSources.any { it.value == q } }
            ?: "119"

    private fun wallpaper(source: String): Int {
        val options = if (source == "scraft") {
            SettingsCatalog.scraftWallpaperQualities
        } else {
            SettingsCatalog.unWallpaperQualities
        }
        return backend.getInt(WALLPAPER, source, 0).coerceIn(0, options.lastIndex)
    }

    private fun navBarStyle(): String =
        backend.getString(APP, "navigation_bar_style", null)
            ?.takeIf { q -> SettingsCatalog.navBarStyles.any { it.value == q } }
            ?: "md3e"

    private fun skeletonStyle(): String =
        backend.getString(LOADING, "skeleton_style", null)
            ?.takeIf { q -> SettingsCatalog.skeletonStyles.any { it.value == q } }
            ?: "pulse"

    private companion object {
        const val APP = "app_theme_prefs"
        const val DOWNLOAD = "download_prefs"
        const val MUSIC = "music_prefs"
        const val NAV_ANIM = "nav_anim_prefs"
        const val WALLPAPER = "wallpaper_quality"
        const val TOOLS_PAGE = "tools_page_style"
        const val LOADING = "loading_appearance_prefs"
    }
}
