package com.dafeiyu.toolsapp.feature.system.settings

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 设置屏 —— 屏入口 `qra.g`。7 个分区与全部选项文案来自 `qra.<clinit>` 与字符串常量；
 * 读写键与默认值来自 `x80.a` / `ira.b` / `pt8` / `ml7` / `f7d` / `w80`。
 * 音乐源持久化键、加载占位行标题为推断，已在报告中标注。
 */
@Composable
fun SettingsScreen(onNavigate: (String) -> Unit = {}) {
    val context = LocalContext.current
    val io = remember(context) { SettingsIo(SharedPrefsBackend(context)) }
    var state by remember { mutableStateOf(io.load()) }
    var section by rememberSaveable { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf<SettingDialog?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("设置") }) },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            LazyRow(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SettingsCatalog.sections.indices.toList()) { i ->
                    FilterChip(
                        selected = section == i,
                        onClick = { section = i },
                        label = { Text(SettingsCatalog.sections[i].title) },
                    )
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                state = rememberLazyListState(),
            ) {
                item {
                    Text(
                        SettingsCatalog.sections[section].description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                val rows = rowsFor(section, state)
                items(rows.size) { index ->
                    when (val row = rows[index]) {
                        is SettingsRow.Toggle -> ToggleRow(row) { checked ->
                            state = if (section == 0 && row.title == "动态色彩") {
                                io.setDynamicColor(state, checked)
                            } else {
                                state
                            }
                        }
                        is SettingsRow.ColorPicker -> ColorRow(row) { dialog = SettingDialog.Color }
                        is SettingsRow.Choice -> ChoiceRow(
                            title = row.title,
                            description = row.description,
                            value = row.value,
                        ) { dialog = dialogFor(row, state) }
                        is SettingsRow.Link -> ChoiceRow(
                            title = row.title,
                            description = row.description,
                            value = row.value ?: "",
                        ) { onNavigate(row.route) }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }

    when (val d = dialog) {
        is SettingDialog.ChooseInt -> ChoiceDialog(
            title = d.title,
            hint = d.hint,
            options = d.options.map { it.label to it.description },
            selected = d.options.indexOfFirst { it.value == d.selected },
        ) { index ->
            if (index >= 0) state = applyIntChoice(io, state, d.group, d.options[index].value)
            dialog = null
        }
        is SettingDialog.ChooseString -> ChoiceDialog(
            title = d.title,
            hint = null,
            options = d.options.map { it.label to it.description },
            selected = d.options.indexOfFirst { it.value == d.selected },
        ) { index ->
            if (index >= 0) state = applyStringChoice(io, state, d.group, d.options[index].value)
            dialog = null
        }
        is SettingDialog.Speed -> ChoiceDialog(
            title = if (d.longPress) "长按播放倍速" else "默认播放倍速",
            hint = if (d.longPress) "长按播放画面时的临时加速" else "与影视播放器全屏底栏倍速同步",
            options = SettingsCatalog.speeds.map { SettingsCatalog.formatSpeed(it) to "" },
            selected = SettingsCatalog.speeds.indexOf(d.current),
        ) { index ->
            if (index >= 0) {
                state = if (d.longPress) {
                    io.setLongPressSpeed(state, SettingsCatalog.speeds[index])
                } else {
                    io.setDefaultSpeed(state, SettingsCatalog.speeds[index])
                }
            }
            dialog = null
        }
        is SettingDialog.Wallpaper -> ChoiceDialog(
            title = if (d.source == "scraft") "Scraft壁纸查看/下载画质" else "Un壁纸查看/下载画质",
            hint = null,
            options = d.options.map { it to "" },
            selected = d.selected,
        ) { index ->
            if (index >= 0) state = io.setWallpaperQuality(state, d.source, index)
            dialog = null
        }
        SettingDialog.Color -> ColorDialog(
            dynamic = state.dynamicColor,
            selected = state.seedColor,
        ) { color ->
            if (color >= 0) state = io.setSeedColor(state, color)
            dialog = null
        }
        null -> Unit
    }
}

private fun rowsFor(section: Int, state: SettingsState): List<SettingsRow> = when (section) {
    0 -> listOf(
        SettingsRow.Choice(
            "主题模式", "切换浅色/深色/跟随系统",
            SettingsCatalog.labelOf(SettingsCatalog.themeModes, state.themeMode),
        ),
        SettingsRow.Toggle(
            "动态色彩",
            if (state.dynamicColor) "已根据壁纸生成主题色" else "使用系统壁纸提取主题色",
            checked = state.dynamicColor,
            enabled = Build.VERSION.SDK_INT >= 31,
            note = "需要 Android 12 及以上",
        ),
        SettingsRow.ColorPicker(
            "自选主题色",
            if (state.dynamicColor) "基于壁纸取色 · Material Kolor" else "基于自选主题色 · Material Kolor",
            selected = state.seedColor,
            dynamic = state.dynamicColor,
        ),
        SettingsRow.Choice(
            "配色风格", "",
            SettingsCatalog.labelOf(SettingsCatalog.paletteStyles, state.paletteStyle),
        ),
        SettingsRow.Choice(
            "页面切换样式", "导航页面过渡动画",
            SettingsCatalog.labelOf(SettingsCatalog.transitions, state.transitionStyle),
        ),
        SettingsRow.Choice(
            "工具页样式", "瀑布流、网格或列表",
            SettingsCatalog.labelOfString(SettingsCatalog.toolPageStyles, state.toolsPageStyle),
        ),
        SettingsRow.Choice(
            "字体大小", "调整全局文字大小",
            SettingsCatalog.labelOf(SettingsCatalog.fontScales, state.fontScale),
        ),
    )
    1 -> listOf(
        SettingsRow.Choice(
            "下载方式", "选择文件下载引擎",
            SettingsCatalog.labelOf(SettingsCatalog.downloadEngines, state.downloadEngine),
        ),
        SettingsRow.Link("缓存管理", "统计并清理应用通用缓存", "CacheManagement"),
    )
    2 -> listOf(
        SettingsRow.Link("影视源管理", "搜索源开关与资源站接口", "MovieSourceSettings"),
    )
    3 -> listOf(
        SettingsRow.Choice(
            "音乐源", "切换音乐解析源与对应播放/下载音质",
            SettingsCatalog.labelOfString(SettingsCatalog.musicSources, state.musicSource),
        ),
        SettingsRow.Choice(
            "119音源播放音质", "独立音乐搜索工具默认在线播放音质",
            SettingsCatalog.labelOfString(SettingsCatalog.musicQualities, state.musicPlayQuality),
        ),
        SettingsRow.Choice(
            "119音源下载音质", "独立音乐搜索工具默认下载音质",
            SettingsCatalog.labelOfString(SettingsCatalog.musicQualities, state.musicDownloadQuality),
        ),
    )
    4 -> listOf(
        SettingsRow.Choice(
            "默认播放倍速", "进入播放时的默认倍速，与全屏底栏同步",
            SettingsCatalog.formatSpeed(state.defaultSpeed),
        ),
        SettingsRow.Choice(
            "长按播放倍速", "长按画面时的临时加速倍速",
            SettingsCatalog.formatSpeed(state.longPressSpeed),
        ),
    )
    5 -> listOf(
        SettingsRow.Choice(
            "Un壁纸查看/下载画质", "点击壁纸后的查看及下载画质，列表缩略图不变",
            SettingsCatalog.unWallpaperQualities[state.unWallpaperQuality],
        ),
        SettingsRow.Choice(
            "Scraft壁纸查看/下载画质", "点击后的查看及下载画质；列表不变，原图缺失回退适配图",
            SettingsCatalog.scraftWallpaperQualities[state.scraftWallpaperQuality],
        ),
    )
    else -> listOf(
        SettingsRow.Choice(
            "底栏样式", "底栏显示样式",
            SettingsCatalog.labelOfString(SettingsCatalog.navBarStyles, state.navBarStyle),
        ),
        SettingsRow.Choice(
            "加载占位样式", "列表与页面加载占位动画",
            SettingsCatalog.labelOfString(SettingsCatalog.skeletonStyles, state.skeletonStyle),
        ),
    )
}

private sealed interface SettingDialog {
    data class ChooseInt(
        val group: String,
        val title: String,
        val options: List<ChoiceOption<Int>>,
        val selected: Int,
        val hint: String? = null,
    ) : SettingDialog

    data class ChooseString(
        val group: String,
        val title: String,
        val options: List<ChoiceOption<String>>,
        val selected: String,
    ) : SettingDialog

    data class Speed(val longPress: Boolean, val current: Float) : SettingDialog
    data class Wallpaper(val source: String, val options: List<String>, val selected: Int) : SettingDialog
    data object Color : SettingDialog
}

private fun dialogFor(row: SettingsRow.Choice, state: SettingsState): SettingDialog =
    when (row.title) {
        "主题模式" -> SettingDialog.ChooseInt(
            "theme", "主题模式", SettingsCatalog.themeModes, state.themeMode,
        )
        "配色风格" -> SettingDialog.ChooseInt(
            "palette", "配色风格", SettingsCatalog.paletteStyles, state.paletteStyle,
        )
        "页面切换样式" -> SettingDialog.ChooseInt(
            "transition", "页面切换样式", SettingsCatalog.transitions, state.transitionStyle,
            SettingsCatalog.TRANSITION_HINT,
        )
        "工具页样式" -> SettingDialog.ChooseString(
            "toolsPage", "工具页样式", SettingsCatalog.toolPageStyles, state.toolsPageStyle,
        )
        "字体大小" -> SettingDialog.ChooseInt(
            "font", "字体大小", SettingsCatalog.fontScales, state.fontScale,
        )
        "下载方式" -> SettingDialog.ChooseInt(
            "download", "下载方式", SettingsCatalog.downloadEngines, state.downloadEngine,
        )
        "音乐源" -> SettingDialog.ChooseString(
            "musicSource", "音乐源", SettingsCatalog.musicSources, state.musicSource,
        )
        "119音源播放音质" -> SettingDialog.ChooseString(
            "musicPlay", "119音源播放音质", SettingsCatalog.musicQualities, state.musicPlayQuality,
        )
        "119音源下载音质" -> SettingDialog.ChooseString(
            "musicDownload", "119音源下载音质", SettingsCatalog.musicQualities, state.musicDownloadQuality,
        )
        "默认播放倍速" -> SettingDialog.Speed(false, state.defaultSpeed)
        "长按播放倍速" -> SettingDialog.Speed(true, state.longPressSpeed)
        "Un壁纸查看/下载画质" -> SettingDialog.Wallpaper(
            "un", SettingsCatalog.unWallpaperQualities, state.unWallpaperQuality,
        )
        "Scraft壁纸查看/下载画质" -> SettingDialog.Wallpaper(
            "scraft", SettingsCatalog.scraftWallpaperQualities, state.scraftWallpaperQuality,
        )
        "底栏样式" -> SettingDialog.ChooseString(
            "navbar", "底栏样式", SettingsCatalog.navBarStyles, state.navBarStyle,
        )
        else -> SettingDialog.ChooseString(
            "skeleton", "加载占位样式", SettingsCatalog.skeletonStyles, state.skeletonStyle,
        )
    }

private fun applyIntChoice(io: SettingsIo, state: SettingsState, group: String, value: Int) =
    when (group) {
        "theme" -> io.setThemeMode(state, value)
        "palette" -> io.setPaletteStyle(state, value)
        "transition" -> io.setTransitionStyle(state, value)
        "font" -> io.setFontScale(state, value)
        "download" -> io.setDownloadEngine(state, value)
        else -> state
    }

private fun applyStringChoice(io: SettingsIo, state: SettingsState, group: String, value: String) =
    when (group) {
        "toolsPage" -> io.setToolsPageStyle(state, value)
        "musicSource" -> io.setMusicSource(state, value)
        "musicPlay" -> io.setMusicPlayQuality(state, value)
        "musicDownload" -> io.setMusicDownloadQuality(state, value)
        "navbar" -> io.setNavBarStyle(state, value)
        "skeleton" -> io.setSkeletonStyle(state, value)
        else -> state
    }

@Composable
private fun ChoiceRow(
    title: String,
    description: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (description.isNotEmpty()) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ToggleRow(row: SettingsRow.Toggle, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = row.enabled) { onChange(!row.checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                row.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (row.note != null) {
                Text(
                    row.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
        Switch(checked = row.checked, onCheckedChange = onChange, enabled = row.enabled)
    }
}

@Composable
private fun ColorRow(row: SettingsRow.ColorPicker, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                row.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!row.dynamic) {
            Box(
                Modifier.size(20.dp).clip(CircleShape).background(Color(row.selected)),
            )
        }
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    hint: String?,
    options: List<Pair<String, String>>,
    selected: Int,
    onPick: (Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                if (hint != null) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                options.forEachIndexed { index, (label, description) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(index) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = index == selected, onClick = { onPick(index) })
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                            if (description.isNotEmpty()) {
                                Text(
                                    description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { onPick(-1) }) { Text("取消") } },
    )
}

@Composable
private fun ColorDialog(dynamic: Boolean, selected: Int, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("自选主题色") },
        text = {
            Column {
                Text(
                    if (dynamic) {
                        "当前为动态色彩：以壁纸取色为种子，再按所选风格生成方案"
                    } else {
                        "基于当前自选主题色重新生成配色方案，切换后立即生效"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                SettingsCatalog.presetColors.chunked(4).forEach { line ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        line.forEach { (color, label) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape)
                                        .background(Color(color))
                                        .clickable { onPick(color) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!dynamic && color == selected) {
                                        Text("✓", color = Color.White)
                                    }
                                }
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { onPick(-1) }) { Text("取消") } },
    )
}

private class SharedPrefsBackend(context: Context) : SettingsBackend {
    private val app = context.applicationContext

    private fun prefs(name: String) = app.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun getInt(prefs: String, key: String, def: Int): Int = prefs(prefs).getInt(key, def)

    override fun putInt(prefs: String, key: String, value: Int) {
        prefs(prefs).edit().putInt(key, value).apply()
    }

    override fun getString(prefs: String, key: String, def: String?): String? =
        prefs(prefs).getString(key, def)

    override fun putString(prefs: String, key: String, value: String) {
        prefs(prefs).edit().putString(key, value).apply()
    }

    override fun getFloat(prefs: String, key: String, def: Float): Float =
        prefs(prefs).getFloat(key, def)

    override fun putFloat(prefs: String, key: String, value: Float) {
        prefs(prefs).edit().putFloat(key, value).apply()
    }
}
