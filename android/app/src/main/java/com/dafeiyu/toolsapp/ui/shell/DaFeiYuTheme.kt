package com.dafeiyu.toolsapp.ui.shell

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** 明暗：浅色 / 深色 / 跟随系统。 */
enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色"),
    ;

    companion object {
        fun of(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/** 配色：六套内置 + 自定义色相 + 跟随壁纸。 */
enum class AccentPalette(val key: String, val label: String, val seed: Color) {
    MIST("mist", "雾蓝", Color(0xFF4D6BFE)),
    CYAN("cyan", "黛青", Color(0xFF2E6E73)),
    PURPLE("purple", "暮紫", Color(0xFF7B5CD6)),
    TURQUOISE("turquoise", "松石", Color(0xFF2AA79B)),
    AMBER("amber", "琥珀", Color(0xFFE08A2B)),
    GRAPHITE("graphite", "石墨", Color(0xFF5B6570)),
    CUSTOM("custom", "自定义", Color(0xFF4D6BFE)),
    WALLPAPER("wallpaper", "跟随壁纸", Color(0xFF4D6BFE)),
    ;

    companion object {
        fun of(key: String?): AccentPalette = entries.firstOrNull { it.key == key } ?: MIST
        val builtIn: List<AccentPalette> = entries.filter { it != CUSTOM && it != WALLPAPER }
    }
}

/** 大肥鱼工具箱配色：主色跟随「主题 › 配色」，其余品牌色保持稳定。 */
object FishColors {
    private val accentState = mutableStateOf(AccentPalette.MIST.seed)

    fun setAccent(color: Color) {
        if (accentState.value != color) accentState.value = color
    }

    /** 当前主色（随主题配色变化）。 */
    val Accent: Color get() = accentState.value
    val Blue: Color get() = accentState.value
    val DeepBlue: Color get() = lerp(accentState.value, Color.Black, 0.24f)
    val SoftBlue: Color get() = lerp(accentState.value, Color.White, 0.84f)

    val Ink = Color(0xFF12324A)
    val Cream = Color(0xFFF7F2E8)
    val Orange = Color(0xFFF08A3C)
    val Green = Color(0xFF6BA368)
    val Red = Color(0xFFE4695E)
    val Sand = Color(0xFFEFE8DA)
    val SeaLight = Color(0xFFA8D3E3)
    val SeaDeep = Color(0xFF5E9DC0)
}

/** 读取当前应生效的主色（自定义走色相，跟随壁纸走系统取色）。 */
fun resolveAccent(context: Context): Color {
    val palette = AccentPalette.of(ShellPrefs.accent(context))
    return when (palette) {
        AccentPalette.CUSTOM -> Color.hsv(ShellPrefs.customHue(context) * 360f, 0.62f, 0.93f)
        AccentPalette.WALLPAPER -> wallpaperAccent(context) ?: AccentPalette.MIST.seed
        else -> palette.seed
    }
}

private fun wallpaperAccent(context: Context): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
    return runCatching {
        val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?: return null
        // android.app.WallpaperColors.primaryColor 是 android.graphics.Color 对象
        val argb: Int = colors.primaryColor.toArgb()
        Color(argb)
    }.getOrNull()?.let { sanitizeAccent(it) }
}

/** 壁纸取色可能过灰/过亮，压到可读范围。 */
private fun sanitizeAccent(raw: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (raw.red * 255).toInt(),
        (raw.green * 255).toInt(),
        (raw.blue * 255).toInt(),
        hsv,
    )
    return Color.hsv(hsv[0], hsv[1].coerceIn(0.35f, 0.85f), hsv[2].coerceIn(0.45f, 0.92f))
}

private fun lightScheme(seed: Color) = lightColorScheme(
    primary = seed,
    onPrimary = Color.White,
    primaryContainer = lerp(seed, Color.White, 0.80f),
    onPrimaryContainer = lerp(seed, Color.Black, 0.52f),
    secondary = FishColors.Orange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE2CB),
    onSecondaryContainer = Color(0xFF4A2400),
    tertiary = FishColors.Green,
    onTertiary = Color.White,
    background = lerp(FishColors.Cream, seed, 0.05f),
    onBackground = Color(0xFF2A2620),
    surface = lerp(Color.White, seed, 0.02f),
    onSurface = Color(0xFF2A2620),
    surfaceVariant = lerp(FishColors.Sand, seed, 0.06f),
    onSurfaceVariant = Color(0xFF6B6459),
    outline = lerp(Color(0xFFD8D0C0), seed, 0.12f),
)

private fun darkScheme(seed: Color) = darkColorScheme(
    primary = lerp(seed, Color.White, 0.34f),
    onPrimary = Color(0xFF08131F),
    primaryContainer = lerp(seed, Color.Black, 0.52f),
    onPrimaryContainer = lerp(seed, Color.White, 0.82f),
    secondary = Color(0xFFFFB077),
    onSecondary = Color(0xFF3A1E00),
    tertiary = Color(0xFF9CCFAF),
    onTertiary = Color(0xFF0C3320),
    background = lerp(Color(0xFF111318), seed, 0.07f),
    onBackground = Color(0xFFEDE9E0),
    surface = lerp(Color(0xFF1A1D22), seed, 0.09f),
    onSurface = Color(0xFFEDE9E0),
    surfaceVariant = lerp(Color(0xFF262A2F), seed, 0.10f),
    onSurfaceVariant = Color(0xFFB7B1A6),
    outline = lerp(Color(0xFF3A3F45), seed, 0.14f),
)

@Composable
fun DaFeiYuTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    accent: Color = AccentPalette.MIST.seed,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    SideEffect { FishColors.setAccent(accent) }
    MaterialTheme(
        colorScheme = if (dark) darkScheme(accent) else lightScheme(accent),
        content = content,
    )
}
