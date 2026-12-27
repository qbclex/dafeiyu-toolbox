package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TableRows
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
 * 更多外观：界面风格（极简 / 标准 / 液态玻璃）、自定义配色、功能图标、表格底线。
 * 明暗模式与内置配色在设置首页直接可选，这里不再重复。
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
    var tableLine by remember { mutableStateOf(ShellPrefs.tableLine(context)) }
    var iconTileFollow by remember { mutableStateOf(IconTintState.followWallpaper) }

    fun applyAccent(key: String) {
        ShellPrefs.setAccent(context, AccentPalette.of(key))
        onAccentChange(resolveAccent(context))
    }

    SettingsPage(
        title = "更多外观",
        subtitle = "界面风格、配色、图标与表格底线，改完立刻生效",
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
        Spacer(Modifier.height(10.dp))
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
            "${iconStyle.label}：${iconStyle.hint}",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        // ---------------------------------------------------------- 表格底线
        SettingsGroupTitle("表格底线")
        SettingsGroup {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsIcon(Icons.Rounded.TableRows, FishColors.SeaDeep)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("表格画哪些线", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "控制表头线、行底线和列分隔线，不铺任何底色",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        tableLine.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                TableLinePicker(
                    current = tableLine,
                    onSelect = { value ->
                        if (value != tableLine) {
                            tableLine = value
                            ShellPrefs.setTableLine(context, value)
                            Feedback.tap(context)
                        }
                    },
                )
            }
        }
        Text(
            "作用在搜索结果这类表格上；表头与行都不铺底色，只按所选档位画线。",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        )
    }
}