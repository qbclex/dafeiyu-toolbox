package com.dafeiyu.toolsapp.ui.shell

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 当前是否为深色主题（音乐、影视等自绘页面需要据此决定壳层明暗）。 */
val LocalAppDark = staticCompositionLocalOf { false }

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

private fun lightScheme(seed: Color): androidx.compose.material3.ColorScheme {
    val background = lerp(FishColors.Cream, seed, 0.05f)
    val surface = lerp(Color.White, seed, 0.02f)
    val surfaceVariant = lerp(FishColors.Sand, seed, 0.06f)
    return lightColorScheme(
        primary = seed,
        onPrimary = Color.White,
        primaryContainer = lerp(seed, Color.White, 0.80f),
        onPrimaryContainer = lerp(seed, Color.Black, 0.52f),
        inversePrimary = lerp(seed, Color.White, 0.46f),
        secondary = FishColors.Orange,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE2CB),
        onSecondaryContainer = Color(0xFF4A2400),
        tertiary = FishColors.Green,
        onTertiary = Color.White,
        tertiaryContainer = lerp(FishColors.Green, Color.White, 0.78f),
        onTertiaryContainer = lerp(FishColors.Green, Color.Black, 0.52f),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = background,
        onBackground = Color(0xFF2A2620),
        surface = surface,
        onSurface = Color(0xFF2A2620),
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = Color(0xFF6B6459),
        surfaceTint = seed,
        inverseSurface = Color(0xFF332F2A),
        inverseOnSurface = Color(0xFFF7F0E7),
        outline = lerp(Color(0xFFD8D0C0), seed, 0.12f),
        outlineVariant = lerp(Color(0xFFE8E1D3), seed, 0.08f),
        scrim = Color(0xFF000000),
        surfaceBright = lerp(surface, Color.White, 0.5f),
        surfaceDim = lerp(background, Color(0xFF7A756C), 0.12f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = lerp(surface, surfaceVariant, 0.35f),
        surfaceContainer = lerp(surface, surfaceVariant, 0.55f),
        surfaceContainerHigh = lerp(surface, surfaceVariant, 0.8f),
        surfaceContainerHighest = surfaceVariant,
    )
}

private fun darkScheme(seed: Color): androidx.compose.material3.ColorScheme {
    val primary = lerp(seed, Color.White, 0.34f)
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF08131F),
        primaryContainer = lerp(seed, Color.Black, 0.52f),
        onPrimaryContainer = lerp(seed, Color.White, 0.82f),
        inversePrimary = lerp(seed, Color.Black, 0.05f),
        secondary = Color(0xFFFFB077),
        onSecondary = Color(0xFF3A1E00),
        secondaryContainer = Color(0xFF5E2F00),
        onSecondaryContainer = Color(0xFFFFDCC4),
        tertiary = Color(0xFF9CCFAF),
        onTertiary = Color(0xFF0C3320),
        tertiaryContainer = Color(0xFF234F33),
        onTertiaryContainer = Color(0xFFB7F2C8),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = lerp(Color(0xFF111318), seed, 0.07f),
        onBackground = Color(0xFFEDE9E0),
        surface = lerp(Color(0xFF1A1D22), seed, 0.09f),
        onSurface = Color(0xFFEDE9E0),
        surfaceVariant = lerp(Color(0xFF262A2F), seed, 0.10f),
        onSurfaceVariant = Color(0xFFB7B1A6),
        surfaceTint = primary,
        inverseSurface = Color(0xFFEDE9E0),
        inverseOnSurface = Color(0xFF1F1B16),
        outline = lerp(Color(0xFF3A3F45), seed, 0.14f),
        outlineVariant = lerp(Color(0xFF2C3036), seed, 0.08f),
        scrim = Color(0xFF000000),
        surfaceBright = lerp(Color(0xFF363B43), seed, 0.10f),
        surfaceDim = lerp(Color(0xFF111318), seed, 0.07f),
        surfaceContainerLowest = lerp(Color(0xFF14171C), seed, 0.08f),
        surfaceContainerLow = lerp(Color(0xFF1C1F25), seed, 0.09f),
        surfaceContainer = lerp(Color(0xFF20242A), seed, 0.09f),
        surfaceContainerHigh = lerp(Color(0xFF262A31), seed, 0.10f),
        surfaceContainerHighest = lerp(Color(0xFF2C3038), seed, 0.10f),
    )
}

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.1).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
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
    CompositionLocalProvider(LocalAppDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) darkScheme(accent) else lightScheme(accent),
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
