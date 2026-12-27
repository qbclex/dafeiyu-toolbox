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

/** 当前界面风格（极简 / 标准 / 液态玻璃），壳层组件据此切换卡片、背景与图标画法。 */
val LocalAppStyle = staticCompositionLocalOf { AppStyle.STANDARD }

/**
 * 界面风格（不是颜色主题，而是整套壳层的画法）：
 * - 极简：黑白灰、细线平面、小圆角、零装饰，信息优先；
 * - 标准：奶油底色 + 圆角卡片 + 大肥鱼暖色点缀；
 * - 液态玻璃：流动的彩色背景光斑 + 半透明磨砂玻璃卡片 + 边缘高光与镜面反射。
 */
enum class AppStyle(val key: String, val label: String, val hint: String) {
    MINIMAL("minimal", "极简", "黑白灰 · 细线平面 · 信息优先"),
    STANDARD("standard", "标准", "圆角卡片 · 奶油底色 · 大肥鱼暖风"),
    LIQUID("liquid", "液态玻璃", "通透玻璃 · 流动高光 · 悬浮层次"),
    ;

    companion object {
        fun of(key: String?): AppStyle = entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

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

/** 极简风格（浅）：近白底、纯白面、黑主色，几乎不上色。 */
private fun minimalLightScheme(): androidx.compose.material3.ColorScheme {
    val ink = Color(0xFF16171A)
    val muted = Color(0xFF74767C)
    return lightColorScheme(
        primary = ink,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFECECEE),
        onPrimaryContainer = ink,
        inversePrimary = Color(0xFFD6D7DA),
        secondary = Color(0xFF44464B),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECECEE),
        onSecondaryContainer = ink,
        tertiary = muted,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF0F0F2),
        onTertiaryContainer = ink,
        error = Color(0xFFC62828),
        onError = Color.White,
        errorContainer = Color(0xFFFBE3E3),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFF7F7F8),
        onBackground = ink,
        surface = Color.White,
        onSurface = ink,
        surfaceVariant = Color(0xFFF0F0F2),
        onSurfaceVariant = muted,
        surfaceTint = ink,
        inverseSurface = Color(0xFF2B2C30),
        inverseOnSurface = Color(0xFFF4F4F5),
        outline = Color(0xFFBFC1C6),
        outlineVariant = Color(0xFFE4E5E8),
        scrim = Color(0xFF000000),
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFEDEDEF),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFAFAFB),
        surfaceContainer = Color(0xFFF4F4F6),
        surfaceContainerHigh = Color(0xFFEFEFF1),
        surfaceContainerHighest = Color(0xFFE9E9EC),
    )
}

/** 极简风格（深）：纯黑灰层次，不走彩。 */
private fun minimalDarkScheme(): androidx.compose.material3.ColorScheme {
    val ink = Color(0xFFF1F1F2)
    val muted = Color(0xFF9A9CA1)
    return darkColorScheme(
        primary = ink,
        onPrimary = Color(0xFF111113),
        primaryContainer = Color(0xFF2A2A2E),
        onPrimaryContainer = ink,
        inversePrimary = Color(0xFF1E1E21),
        secondary = Color(0xFFC9CACD),
        onSecondary = Color(0xFF1A1A1D),
        secondaryContainer = Color(0xFF27272B),
        onSecondaryContainer = ink,
        tertiary = muted,
        onTertiary = Color(0xFF1A1A1D),
        tertiaryContainer = Color(0xFF222226),
        onTertiaryContainer = ink,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF0C0C0D),
        onBackground = ink,
        surface = Color(0xFF161618),
        onSurface = ink,
        surfaceVariant = Color(0xFF212125),
        onSurfaceVariant = muted,
        surfaceTint = ink,
        inverseSurface = ink,
        inverseOnSurface = Color(0xFF1A1A1D),
        outline = Color(0xFF3D3E42),
        outlineVariant = Color(0xFF26262A),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF2A2A2E),
        surfaceDim = Color(0xFF0C0C0D),
        surfaceContainerLowest = Color(0xFF111113),
        surfaceContainerLow = Color(0xFF18181B),
        surfaceContainer = Color(0xFF1D1D20),
        surfaceContainerHigh = Color(0xFF232327),
        surfaceContainerHighest = Color(0xFF2A2A2E),
    )
}

/** 液态玻璃（浅）：偏冷的通透底，主色更亮，供玻璃卡片叠上去。 */
private fun liquidLightScheme(seed: Color): androidx.compose.material3.ColorScheme {
    val base = lerp(Color(0xFFEAF2FF), seed, 0.12f)
    val surface = lerp(Color(0xFFF8FBFF), seed, 0.03f)
    val variant = lerp(Color(0xFFDCE8F8), seed, 0.08f)
    return lightColorScheme(
        primary = seed,
        onPrimary = Color.White,
        primaryContainer = lerp(seed, Color.White, 0.78f),
        onPrimaryContainer = lerp(seed, Color.Black, 0.48f),
        inversePrimary = lerp(seed, Color.White, 0.46f),
        secondary = Color(0xFF2B9BB5),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD8F1F7),
        onSecondaryContainer = Color(0xFF0B3A45),
        tertiary = FishColors.Orange,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE7D2),
        onTertiaryContainer = Color(0xFF4A2400),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = base,
        onBackground = Color(0xFF14202C),
        surface = surface,
        onSurface = Color(0xFF14202C),
        surfaceVariant = variant,
        onSurfaceVariant = Color(0xFF56687A),
        surfaceTint = seed,
        inverseSurface = Color(0xFF1B2836),
        inverseOnSurface = Color(0xFFF0F5FB),
        outline = lerp(Color(0xFFAFC3D9), seed, 0.12f),
        outlineVariant = lerp(Color(0xFFD3E1F0), seed, 0.06f),
        scrim = Color(0xFF000000),
        surfaceBright = Color.White,
        surfaceDim = lerp(base, Color(0xFF4A5A70), 0.10f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = lerp(surface, variant, 0.3f),
        surfaceContainer = lerp(surface, variant, 0.5f),
        surfaceContainerHigh = lerp(surface, variant, 0.72f),
        surfaceContainerHighest = variant,
    )
}

/** 液态玻璃（深）：深海蓝底 + 主色微光。 */
private fun liquidDarkScheme(seed: Color): androidx.compose.material3.ColorScheme {
    val primary = lerp(seed, Color.White, 0.40f)
    val base = lerp(Color(0xFF0A1322), seed, 0.08f)
    val surface = lerp(Color(0xFF111C2C), seed, 0.10f)
    val variant = lerp(Color(0xFF1A2A3E), seed, 0.12f)
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF06121F),
        primaryContainer = lerp(seed, Color.Black, 0.46f),
        onPrimaryContainer = lerp(seed, Color.White, 0.86f),
        inversePrimary = lerp(seed, Color.Black, 0.05f),
        secondary = Color(0xFF8FD8EA),
        onSecondary = Color(0xFF06313B),
        secondaryContainer = Color(0xFF134450),
        onSecondaryContainer = Color(0xFFC9EEF6),
        tertiary = Color(0xFFFFB585),
        onTertiary = Color(0xFF3A1E00),
        tertiaryContainer = Color(0xFF5E2F00),
        onTertiaryContainer = Color(0xFFFFDCC4),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = base,
        onBackground = Color(0xFFE9F1FA),
        surface = surface,
        onSurface = Color(0xFFE9F1FA),
        surfaceVariant = variant,
        onSurfaceVariant = Color(0xFFA9BACE),
        surfaceTint = primary,
        inverseSurface = Color(0xFFE9F1FA),
        inverseOnSurface = Color(0xFF16212E),
        outline = Color(0xFF3E556F),
        outlineVariant = Color(0xFF273A50),
        scrim = Color(0xFF000000),
        surfaceBright = lerp(Color(0xFF243448), seed, 0.10f),
        surfaceDim = base,
        surfaceContainerLowest = Color(0xFF0D1726),
        surfaceContainerLow = Color(0xFF142033),
        surfaceContainer = Color(0xFF1A293E),
        surfaceContainerHigh = Color(0xFF203149),
        surfaceContainerHighest = Color(0xFF273B56),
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

/** 极简风格圆角更小、更硬；液态玻璃更大、更圆润。 */
private val MinimalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

private val LiquidShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun DaFeiYuTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    accent: Color = AccentPalette.MIST.seed,
    style: AppStyle = AppStyle.STANDARD,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    // 极简风格把主色压成黑白灰，其余风格跟随设置里的主题配色
    val effectiveAccent = if (style == AppStyle.MINIMAL) {
        if (dark) Color(0xFFF1F1F2) else Color(0xFF16171A)
    } else {
        accent
    }
    SideEffect { FishColors.setAccent(effectiveAccent) }
    val scheme = when (style) {
        AppStyle.MINIMAL -> if (dark) minimalDarkScheme() else minimalLightScheme()
        AppStyle.STANDARD -> if (dark) darkScheme(accent) else lightScheme(accent)
        AppStyle.LIQUID -> if (dark) liquidDarkScheme(accent) else liquidLightScheme(accent)
    }
    val shapes = when (style) {
        AppStyle.MINIMAL -> MinimalShapes
        AppStyle.STANDARD -> AppShapes
        AppStyle.LIQUID -> LiquidShapes
    }
    CompositionLocalProvider(LocalAppDark provides dark, LocalAppStyle provides style) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = shapes,
            content = content,
        )
    }
}
