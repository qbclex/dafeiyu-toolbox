package com.dafeiyu.toolsapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.dafeiyu.toolsapp.feature.recommend.music.MusicHubKit
import com.dafeiyu.toolsapp.feature.recommend.ui.preloadThumbs
import com.dafeiyu.toolsapp.feature.system.update.AppUpdate
import com.dafeiyu.toolsapp.feature.system.update.UpdateCompleteDialog
import com.dafeiyu.toolsapp.feature.system.update.UpdateDialog
import com.dafeiyu.toolsapp.navigation.AppNavHost
import com.dafeiyu.toolsapp.ui.shell.AppStyle
import com.dafeiyu.toolsapp.ui.shell.DaFeiYuTheme
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.BackdropPatternState
import com.dafeiyu.toolsapp.ui.shell.IconStyleState
import com.dafeiyu.toolsapp.ui.shell.IconTintState
import com.dafeiyu.toolsapp.ui.shell.ShellPrefs
import com.dafeiyu.toolsapp.ui.shell.ThemeMode
import com.dafeiyu.toolsapp.ui.shell.resolveAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private fun handleExternalImport(intent: Intent?) {
        val src = intent?.getStringExtra("novel_import_url")?.takeIf { it.isNotBlank() } ?: return
        // 订阅源（RSS）与书源走不同的导入面板，必须按来源透传类型
        val kind = intent.getStringExtra("novel_import_kind") ?: "book"
        com.dafeiyu.toolsapp.feature.culture.novel.NovelImportBridge.offer(src, kind)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExternalImport(intent)
        // 点系统媒体胶囊回播放页：复用任务栈，导航到音乐工具
        if (intent.action == "com.dafeiyu.toolsapp.OPEN_MUSIC") {
            com.dafeiyu.toolsapp.feature.recommend.music.MusicPlaybackCore.openPlayerRequest.intValue++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        handleExternalImport(intent)
        // 验收钩子：adb am start --es start_route Route 可直接进指定工具，平时不带就回工作台
        val deepRoute = intent?.getStringExtra("start_route").orEmpty().ifBlank { "__workbench" }
        setContent {
            val context = LocalContext.current
            val view = LocalView.current
            // 图标样式是全局状态：先读一次偏好，后面设置页一改就整机跟着换
            remember { IconStyleState.load(context) }
            remember { IconTintState.load(context) }
            remember { BackdropPatternState.load(context) }
            var mode by remember { mutableStateOf(ShellPrefs.themeMode(context)) }
            var accent by remember { mutableStateOf(resolveAccent(context)) }
            var appStyle by remember { mutableStateOf(ShellPrefs.appStyle(context)) }
            var updateInfo by remember { mutableStateOf<AppUpdate.Info?>(null) }
            val completedUpdate by AppUpdate.BackgroundDownload.completed.collectAsState()
            val systemDark = isSystemInDarkTheme()
            LaunchedEffect(Unit) {
                Feedback.init(context)
                // 预热音乐首页的榜单与封面：等用户点开音乐工具时，名次和封面已经就位
                withContext(Dispatchers.IO) {
                    runCatching {
                        if (MusicHubKit.HomeCache.needsRefresh(context)) {
                            val board = MusicHubKit.HomeCache.refresh(context, MusicHubKit.HOME_KEYWORDS)
                            if (board.isNotEmpty()) {
                                MusicHubKit.HomeCache.save(context, board)
                                preloadThumbs(context, board.values.mapNotNull { it.firstOrNull()?.pic })
                            }
                        } else {
                            preloadThumbs(
                                context,
                                MusicHubKit.HomeCache.load(context).values.mapNotNull { it.firstOrNull()?.pic },
                            )
                        }
                    }
                }
            }
            // 每次打开工具箱：后台检查一次版本；若上次已下好安装包则直接提示安装，不重复下载
            LaunchedEffect(Unit) {
                val info = withContext(Dispatchers.IO) { AppUpdate.checkIfDue(context) }
                if (info != null) {
                    if (AppUpdate.readyApk(context, info) != null) {
                        AppUpdate.BackgroundDownload.completed.value = info
                    } else {
                        updateInfo = info
                    }
                }
            }
            LaunchedEffect(mode, accent) {
                val dark = when (mode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> systemDark
                }
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            DaFeiYuTheme(mode = mode, accent = accent, style = appStyle) {
                AppNavHost(
                    startRoute = deepRoute,
                    themeMode = mode,
                    accent = accent,
                    appStyle = appStyle,
                    onThemeModeChange = { next -> mode = next },
                    onAccentChange = { color: Color -> accent = color },
                    onAppStyleChange = { next: AppStyle -> appStyle = next },
                )
                updateInfo?.let { info ->
                    UpdateDialog(info = info, onDismiss = { updateInfo = null })
                }
                completedUpdate?.let { info ->
                    UpdateCompleteDialog(
                        info = info,
                        onDismiss = { AppUpdate.BackgroundDownload.completed.value = null },
                    )
                }
            }
        }
    }
}
