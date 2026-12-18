package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@Composable
fun SettingsHomeScreen(
    themeMode: ThemeMode,
    accent: Color,
    onOpenRoute: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (Color) -> Unit,
) {
    val context = LocalContext.current
    val versionName = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    }
    var checking by remember { mutableStateOf(false) }
    var checkMessage by remember { mutableStateOf("") }
    var updateInfo by remember { mutableStateOf<AppUpdate.Info?>(null) }
    val scope = rememberCoroutineScope()
    var favorites by remember { mutableStateOf(ShellPrefs.favorites(context)) }
    var tableTint by remember { mutableStateOf(ShellPrefs.tableTint(context)) }
    var whaleNo by remember { mutableStateOf(ShellPrefs.whaleNo(context)) }
    val palette = AccentPalette.of(ShellPrefs.accent(context))
    val groupCount = remember {
        FeatureCatalog.groups.count { group -> FeatureCatalog.entries.any { it.group == group } }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("设置", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    "把大肥鱼调教成顺手的样子",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            AnimatedWhaleGirlFace(size = 56.dp, corner = 16.dp, bubbles = false)
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = FishColors.SoftBlue,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    WhaleGirlFull(size = 84.dp, modifier = Modifier.padding(3.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("大肥鱼工具箱", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "v$versionName · ${FeatureCatalog.entries.size} 个工具",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "一个贪吃但靠谱的工具箱",
                        color = FishColors.Orange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        // 肥鱼小屋入口：看板娘的家（点她会撒娇，连着点会不耐烦）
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
                            listOf(accent, accent.copy(alpha = 0.72f), Color(0xFF1D3B5C)),
                        ),
                    )
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "肥鱼小屋 · 她在等你",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (whaleNo == 0) "看板娘的家 · 给仓库点 Star 才能开门领编号"
                            else "看板娘的家 · 门牌 No.%04d".format(whaleNo),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                AnimatedWhale(
                    size = 58.dp,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 30.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(FeatureCatalog.entries.size.toString(), "全部工具", Modifier.weight(1f))
            StatTile(groupCount.toString(), "分类", Modifier.weight(1f))
            StatTile(favorites.size.toString(), "我的收藏", Modifier.weight(1f))
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader("外观")
        Spacer(Modifier.height(10.dp))
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Brush,
                tint = FishColors.Blue,
                title = "主题与外观",
                subtitle = "明暗 · 配色 · 功能图标",
                trailingText = "${themeMode.label} · ${palette.label}",
                onClick = { onOpenRoute("__appearance") },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.DarkMode,
                tint = Color(0xFF6C63D6),
                title = "深色模式",
                subtitle = when (themeMode) {
                    ThemeMode.SYSTEM -> "当前跟随系统"
                    ThemeMode.DARK -> "已固定为深色"
                    ThemeMode.LIGHT -> "已固定为浅色"
                },
                trailingText = if (themeMode == ThemeMode.DARK || (themeMode == ThemeMode.SYSTEM && ShellPrefs.dark(context))) "深色" else "浅色",
                onClick = {
                    val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                    onThemeModeChange(next)
                    Feedback.toggle(context, next == ThemeMode.DARK)
                },
            )
            SettingsDivider()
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

        Spacer(Modifier.height(22.dp))
        SectionHeader("快捷入口")
        Spacer(Modifier.height(10.dp))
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
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader("关于大肥鱼")
        Spacer(Modifier.height(10.dp))
        SettingsGroup {
            QuickRow(
                Icons.Rounded.Refresh,
                FishColors.Blue,
                "检查更新",
                if (checking) "正在检查…" else checkMessage.ifBlank { "当前 v$versionName · 查看是否有新版本" },
            ) {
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
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            color = FishColors.Ink,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedWhale(size = 52.dp, phasePeriod = 4600)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("大肥鱼工具箱", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "量大管饱 · 一站式摸鱼工具集",
                            color = Color(0xFFB7C6CF),
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        "v$versionName",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "鲸鱼娘形象：上善无形「溟月」· 二创 ZipZipPipe · 修复 QYQCAMIAO，以 CC BY-NC-SA 4.0 授权使用。",
                    color = Color(0xFFB7C6CF),
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "仅供学习与个人使用，不用于任何商业用途。工具数据来自公开接口，请遵守各平台的服务条款。",
                    color = Color(0xFFB7C6CF),
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFD166),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "主题、图标、表格底色与木屋取自开源项目 dsh-Go 的同类设置",
                        color = Color(0xFFB7C6CF),
                        fontSize = 11.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            "大肥鱼出品 · 摸鱼也要讲基本法",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
    }
    updateInfo?.let { info ->
        UpdateDialog(info = info, onDismiss = { updateInfo = null })
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(
            Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = FishColors.Blue)
            Spacer(Modifier.height(2.dp))
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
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
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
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
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    )
}
