package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 主题与外观（参考 设置 › 主题）：明暗、配色、功能图标、表格底色。
 * 改完立即生效，同时写进偏好。
 */
@Composable
fun AppearanceScreen(
    themeMode: ThemeMode,
    accent: Color,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (Color) -> Unit,
) {
    val context = LocalContext.current
    var paletteKey by remember { mutableStateOf(ShellPrefs.accent(context)) }
    var hue by remember { mutableFloatStateOf(ShellPrefs.customHue(context)) }
    var iconStyle by remember { mutableStateOf(IconStyleState.current) }
    var tableTint by remember { mutableStateOf(ShellPrefs.tableTint(context)) }
    var iconTileFollow by remember { mutableStateOf(IconTintState.followWallpaper) }

    fun applyAccent(key: String) {
        paletteKey = key
        ShellPrefs.setAccent(context, AccentPalette.of(key))
        onAccentChange(resolveAccent(context))
    }

    SettingsPage(
        title = "主题与外观",
        subtitle = "明暗、配色、图标样式，改完立刻生效",
        onBack = onBack,
    ) {
        SettingsGroupTitle("明暗")
        ChoiceChips(
            options = ThemeMode.entries.map { it.key to it.label },
            selectedKey = themeMode.key,
            onSelect = { key ->
                Feedback.toggle(context, key != ThemeMode.LIGHT.key)
                onThemeModeChange(ThemeMode.of(key))
            },
        )

        SettingsGroupTitle("配色")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AccentPalette.builtIn.forEach { palette ->
                val active = paletteKey == palette.key
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.seed)
                            .clickable {
                                Feedback.tap(context)
                                applyAccent(palette.key)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (active) {
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        palette.label,
                        fontSize = 11.sp,
                        color = if (active) FishColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsGroup {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsIcon(Icons.Rounded.Palette, FishColors.Blue)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("自定义", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "拖动色相条，整页配色跟着走",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.hsv(hue * 360f, 0.62f, 0.93f)),
                )
            }
            Column(Modifier.padding(horizontal = 12.dp)) {
                Slider(
                    value = hue,
                    onValueChange = { next ->
                        hue = next
                        ShellPrefs.setCustomHue(context, next)
                        if (paletteKey != AccentPalette.CUSTOM.key) applyAccent(AccentPalette.CUSTOM.key)
                        onAccentChange(Color.hsv(next * 360f, 0.62f, 0.93f))
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.hsv(hue * 360f, 0.62f, 0.93f),
                        activeTrackColor = Color.hsv(hue * 360f, 0.62f, 0.93f),
                    ),
                )
            }
            SettingsRow(
                icon = Icons.Rounded.AutoAwesome,
                tint = FishColors.Orange,
                title = "跟随壁纸",
                subtitle = "从系统壁纸取主色（Android 8.1 及以上）",
                trailingText = if (paletteKey == AccentPalette.WALLPAPER.key) "使用中" else null,
                onClick = {
                    Feedback.tap(context)
                    applyAccent(AccentPalette.WALLPAPER.key)
                },
            )
        }

        SettingsGroupTitle("图标底色")
        SettingsGroup {
            SettingsSwitchRow(
                icon = Icons.Rounded.Layers,
                tint = FishColors.SeaDeep,
                title = "图标底色跟随主题",
                subtitle = if (iconTileFollow) {
                    "开关打开：首页、分类、搜索里的图标磁贴跟着配色/壁纸取色走"
                } else {
                    "已关闭：固定用安装包图标的奶油底色，不再随壁纸变色"
                },
                checked = iconTileFollow,
                onChange = { value ->
                    iconTileFollow = value
                    IconTintState.set(context, value)
                    Feedback.toggle(context, value)
                },
            )
        }
        Text(
            "只影响应用里的功能图标磁贴。手机桌面的应用图标颜色由系统「主题图标 / 图标颜色」控制，" +
                "本开关不动桌面图标。",
            fontSize = 11.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        )

        SettingsGroupTitle("功能图标")
        Text(
            "首页推荐、我的收藏、分类和搜索结果里的图形都跟着这档走；点一下立刻换。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
        Spacer(Modifier.height(8.dp))
        IconStylePicker(
            current = iconStyle,
            onSelect = { style ->
                iconStyle = style
                IconStyleState.set(context, style)
                Feedback.tap(context)
            },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            iconStyle.hint,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        SettingsGroupTitle("表格底色")
        SettingsGroup {
            TableTintPicker(
                mode = tableTint,
                onSelect = { value ->
                    if (value != tableTint) {
                        tableTint = value
                        ShellPrefs.setTableTint(context, value)
                        Feedback.tap(context)
                    }
                },
            )
        }
        Text(
            "作用是搜索结果这类列表：表头一档浅底、隔行一档更淡，行多时眼睛不容易跑行。",
            fontSize = 11.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
        )

        SettingsGroupTitle("预览")
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.6f))),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("大肥鱼工具箱", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${themeMode.label} · ${AccentPalette.of(paletteKey).label}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(color = accent, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            "按钮",
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                // 表格底色示意：和搜索结果列表同一套 fills
                TablePreviewCard(mode = tableTint)
            }
        }

        SettingsGroupTitle("说明")
        Text(
            "配色会同时作用在首页、分类、设置与工具页的按钮、开关和强调文字上；" +
                "深色模式下会自动压低亮度，避免夜里刺眼。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        SettingsRow(
            icon = Icons.Rounded.FormatColorFill,
            tint = FishColors.Red,
            title = "当前主色",
            subtitle = "#%06X".format(accent.toArgb() and 0xFFFFFF),
            trailingText = AccentPalette.of(paletteKey).label,
        )
    }
}
