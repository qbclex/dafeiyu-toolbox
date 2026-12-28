package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 更多外观：界面风格（极简 / 标准 / 液态玻璃）、主题配色、自定义色相、功能图标、全局背景纹理。
 * 主题配色统一收在这里，设置首页只保留界面风格与明暗快捷设置。
 */
@Composable
fun AppearanceScreen(
    themeMode: ThemeMode,
    accent: Color,
    appStyle: AppStyle,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (Color) -> Unit,
    onAppStyleChange: (AppStyle) -> Unit,
) {
    val context = LocalContext.current
    val paletteKey = ShellPrefs.accent(context)
    var hue by remember { mutableFloatStateOf(ShellPrefs.customHue(context)) }
    var iconStyle by remember { mutableStateOf(IconStyleState.current) }
    var followIcons by remember { mutableStateOf(IconStyleState.followAppStyle) }
    var pattern by remember { mutableStateOf(BackdropPatternState.current) }
    var iconTileFollow by remember { mutableStateOf(IconTintState.followWallpaper) }

    fun applyAccent(key: String) {
        ShellPrefs.setAccent(context, AccentPalette.of(key))
        onAccentChange(resolveAccent(context))
    }

    SettingsPage(
        title = "更多外观",
        subtitle = "界面风格、配色、图标与全局背景纹理，改完立刻生效",
        onBack = onBack,
    ) {
        // ---------------------------------------------------------- 界面风格
        SettingsGroupTitle("界面风格")
        SettingsGroup {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                AppStylePicker(
                    current = appStyle,
                    onSelect = { next ->
                        if (next != appStyle) {
                            Feedback.tap(context)
                            onAppStyleChange(next)
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "${appStyle.label}：${appStyle.hint}",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ---------------------------------------------------------- 配色
        SettingsGroupTitle("配色")
        SettingsGroup {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("主题配色", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text(
                        AccentPalette.of(paletteKey).label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccentPalette.builtIn.forEach { item ->
                        val active = paletteKey == item.key
                        Box(
                            Modifier
                                .size(42.dp)
                                .then(
                                    if (active) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape).padding(3.5.dp)
                                    } else {
                                        Modifier.padding(3.dp)
                                    },
                                )
                                .clip(CircleShape)
                                .background(item.seed)
                                .clickable {
                                    if (!active) {
                                        Feedback.tap(context)
                                        ShellPrefs.setAccent(context, item)
                                        onAccentChange(resolveAccent(context))
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "当前配色",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
                if (appStyle == AppStyle.MINIMAL) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "极简风格统一用黑白灰，切到标准或液态玻璃后配色才会生效",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                    )
                }
            }
            SettingsDivider()
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsIcon(Icons.Rounded.Palette, FishColors.Blue)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("自定义色相", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "拖动色相条，整页主色跟着走",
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
            SettingsDivider()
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

        // ---------------------------------------------------------- 功能图标
        SettingsGroupTitle("功能图标")
        SettingsGroup {
            SettingsSwitchRow(
                icon = Icons.Rounded.AutoAwesome,
                tint = FishColors.Orange,
                title = "跟随界面风格",
                subtitle = "极简配极简几何 · 标准配扁平双色 · 液态玻璃配玻璃渐变",
                checked = followIcons,
                onChange = { value ->
                    followIcons = value
                    IconStyleState.setFollowAppStyle(context, value)
                    Feedback.toggle(context, value)
                },
            )
            SettingsDivider()
            if (followIcons) {
                val effective = IconStyleState.effective(appStyle)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolGlyph(
                        route = "ImageCompress",
                        group = "图片工具",
                        color = FishColors.Blue,
                        size = 44.dp,
                        title = "功能图标",
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("当前自动使用：${effective.label}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "切换界面风格时一起换；想固定一种可关闭跟随",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                IconStylePicker(
                    current = iconStyle,
                    onSelect = { style ->
                        iconStyle = style
                        IconStyleState.set(context, style)
                        Feedback.tap(context)
                    },
                )
                Text(
                    "${iconStyle.label}：${iconStyle.hint}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            SettingsDivider()
            SettingsSwitchRow(
                icon = Icons.Rounded.Layers,
                tint = FishColors.SeaDeep,
                title = "图标底色跟随主题",
                subtitle = if (iconTileFollow) "开：图标磁贴跟着配色 / 壁纸取色走"
                else "关：固定用安装包自带的奶油底色",
                checked = iconTileFollow,
                onChange = { value ->
                    iconTileFollow = value
                    IconTintState.set(context, value)
                    Feedback.toggle(context, value)
                },
            )
        }

        // ---------------------------------------------------------- 全局背景纹理
        SettingsGroupTitle("背景纹理")
        SettingsGroup {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsIcon(Icons.Rounded.GridOn, FishColors.SeaDeep)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("整个工具箱的背景", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "原「表格底线」的正确用途：纹理位于卡片和正文下面",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                BackdropPatternPicker(
                    value = pattern,
                    onSelect = { value ->
                        if (value != pattern) {
                            pattern = value
                            BackdropPatternState.set(context, value)
                            Feedback.tap(context)
                        }
                    },
                )
            }
        }
        Text(
            "参照 dsh-go：24dp 方格 / 点阵、28dp 横线，低透明度平铺到工作台、分类、设置和工具内部页面。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        )
    }
}