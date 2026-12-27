package com.dafeiyu.toolsapp.ui.shell

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush as GraphicsBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.system.update.AppUpdate
import com.dafeiyu.toolsapp.feature.system.update.UpdateDialog
import com.dafeiyu.toolsapp.navigation.FeatureCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 设置首页：最上面是肥鱼小屋，下面依次是外观（界面风格 / 明暗 / 配色 / 更多外观）、
 * 通用（下载管理 / 清理记录 / 检查更新）、支持与关于。
 */
@Composable
fun SettingsHomeScreen(
    themeMode: ThemeMode,
    accent: Color,
    appStyle: AppStyle,
    onOpenRoute: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (Color) -> Unit,
    onAppStyleChange: (AppStyle) -> Unit,
) {
    val context = LocalContext.current
    val versionName = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    }
    var checking by remember { mutableStateOf(false) }
    var checkMessage by remember { mutableStateOf("") }
    var updateInfo by remember { mutableStateOf<AppUpdate.Info?>(null) }
    val scope = rememberCoroutineScope()
    var whaleNo by remember { mutableStateOf(ShellPrefs.whaleNo(context)) }
    var tick by remember { mutableIntStateOf(0) }
    val paletteKey = ShellPrefs.accent(context)
    val palette = AccentPalette.of(paletteKey)
    val groupCount = remember {
        FeatureCatalog.groups.count { group -> FeatureCatalog.entries.any { it.group == group } }
    }
    val recentCount = remember(tick) { ShellPrefs.recentTools(context).size }
    val searchCount = remember(tick) { ShellPrefs.searchHistory(context).size }
    var askClear by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WhaleBadge(28.dp, corner = 8.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("设置", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "大肥鱼工具箱 v$versionName · ${FeatureCatalog.entries.size} 个工具 · $groupCount 个分类",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.width(10.dp))
            WhaleGirlFace(size = 44.dp, corner = 14.dp)
        }

        // ------------------------------------------------------------ 肥鱼小屋（置顶）
        Spacer(Modifier.height(12.dp))
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .clickable {
                    Feedback.tap(context)
                    onOpenRoute("__cabin")
                },
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        GraphicsBrush.linearGradient(
                            listOf(accent, accent.copy(alpha = 0.80f), Color(0xFF1D3B5C)),
                        ),
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                // 右侧两团淡气泡，给置顶的肥鱼小屋一点海里的氛围
                androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = size.height * 0.9f,
                        center = Offset(size.width * 0.82f, size.height * 0.2f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        radius = size.height * 0.26f,
                        center = Offset(size.width * 0.62f, size.height * 0.86f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("肥鱼小屋", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (whaleNo == 0) "看板娘的家 · 给仓库点 Star 才能开门领编号"
                            else "看板娘的家 · 门牌 No.%04d".format(whaleNo),
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                        )
                    }
                    WhaleBadge(size = 54.dp, corner = 16.dp)
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // ------------------------------------------------------------ 外观
        SettingsGroupTitle("外观")
        SettingsGroup {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("界面风格", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "整套界面与卡片的画法，和明暗、配色互相独立",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        appStyle.label,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(12.dp))
                AppStylePicker(
                    current = appStyle,
                    onSelect = { next ->
                        if (next != appStyle) {
                            Feedback.tap(context)
                            onAppStyleChange(next)
                        }
                    },
                )
            }
            SettingsDivider()
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("明暗模式", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(
                    when (themeMode) {
                        ThemeMode.SYSTEM -> "跟随系统的深色 / 浅色设置"
                        ThemeMode.LIGHT -> "已固定为浅色"
                        ThemeMode.DARK -> "已固定为深色"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(10.dp))
                SegmentedPicker(
                    options = ThemeMode.entries.map { it.key to it.label },
                    selectedKey = themeMode.key,
                    onSelect = { key ->
                        val next = ThemeMode.of(key)
                        if (next != themeMode) {
                            Feedback.toggle(context, next != ThemeMode.LIGHT)
                            onThemeModeChange(next)
                        }
                    },
                )
            }
            SettingsDivider()
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("主题配色", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text(
                        palette.label,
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
            SettingsRow(
                icon = Icons.Rounded.Brush,
                tint = FishColors.Blue,
                title = "更多外观",
                subtitle = "界面风格 · 自定义配色 · 功能图标 · 表格底线",
                onClick = { onOpenRoute("__appearance") },
            )
        }

        // ------------------------------------------------------------ 通用
        SettingsGroupTitle("通用")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Download,
                tint = FishColors.SeaDeep,
                title = "下载管理",
                subtitle = "各工具保存的文件 · 下载 / 音乐 / 图片",
                onClick = { onOpenRoute("DownloadManager") },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.CleaningServices,
                tint = FishColors.Orange,
                title = "清理使用记录",
                subtitle = "最近使用 $recentCount 个工具 · 搜索记录 $searchCount 条",
                trailingText = if (recentCount + searchCount == 0) "暂无记录" else "清理",
                onClick = { if (recentCount + searchCount > 0) askClear = true },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Refresh,
                tint = FishColors.Blue,
                title = "检查更新",
                subtitle = if (checking) "正在检查…" else checkMessage.ifBlank { "当前 v$versionName · 查看是否有新版本" },
                trailingText = if (!checking && checkMessage.isBlank()) "检查" else null,
                onClick = {
                    if (!checking) {
                        scope.launch {
                            checking = true
                            checkMessage = ""
                            val result = withContext(Dispatchers.IO) { AppUpdate.check(context) }
                            checking = false
                            when (result) {
                                is AppUpdate.Result.Available -> updateInfo = result.info
                                is AppUpdate.Result.UpToDate -> checkMessage = "已是最新版本 v$versionName"
                                is AppUpdate.Result.Failed -> checkMessage = "检查失败：${result.message}"
                            }
                        }
                    }
                },
            )
        }

        // ------------------------------------------------------------ 支持与关于
        SettingsGroupTitle("支持与关于")
        SettingsGroup {
            QuickRow(Icons.Rounded.HelpOutline, FishColors.Orange, "帮助中心", "使用说明与常见问题") {
                onOpenRoute("Help")
            }
            QuickDivider()
            QuickRow(Icons.Rounded.Article, FishColors.Green, "开源许可", "依赖库与素材的许可证") {
                onOpenRoute("License")
            }
            QuickDivider()
            QuickRow(Icons.Rounded.Groups, FishColors.Red, "加入官群", "反馈问题、催更、一起摸鱼") {
                onOpenRoute("OfficialGroups")
            }
            QuickDivider()
            QuickRow(Icons.Rounded.Info, FishColors.SeaDeep, "关于大肥鱼工具箱", "v$versionName · 形象署名与使用声明") {
                onOpenRoute("__about")
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "大肥鱼出品 · 摸鱼也要讲基本法",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
    }

    if (askClear) {
        AlertDialog(
            onDismissRequest = { askClear = false },
            title = { Text("清理使用记录？") },
            text = {
                Text("会清空最近使用的 $recentCount 个工具和 $searchCount 条搜索记录，收藏和设置不受影响。")
            },
            confirmButton = {
                TextButton(onClick = {
                    ShellPrefs.clearRecentTools(context)
                    ShellPrefs.clearSearchHistory(context)
                    askClear = false
                    tick += 1
                    Feedback.done(context)
                    Toast.makeText(context, "已清理使用记录", Toast.LENGTH_SHORT).show()
                }) { Text("清理") }
            },
            dismissButton = {
                TextButton(onClick = { askClear = false }) { Text("取消") }
            },
        )
    }

    updateInfo?.let { info ->
        UpdateDialog(info = info, onDismiss = { updateInfo = null })
    }
}

/** 三选一的分段胶囊（跟随系统 / 浅色 / 深色）。 */
@Composable
private fun SegmentedPicker(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.surfaceVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { (key, label) ->
            val active = key == selectedKey
            val bg by animateColorAsState(
                if (active) scheme.primary else Color.Transparent,
                label = "segmentBg",
            )
            val fg by animateColorAsState(
                if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                label = "segmentFg",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = fg,
                )
            }
        }
    }
}

@Composable
private fun QuickRow(icon: ImageVector, color: Color, title: String, subtitle: String, onClick: () -> Unit) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                Feedback.tap(context)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun QuickDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    )
}