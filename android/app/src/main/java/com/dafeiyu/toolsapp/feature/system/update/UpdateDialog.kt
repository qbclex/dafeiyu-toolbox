package com.dafeiyu.toolsapp.feature.system.update

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dafeiyu.toolsapp.BuildConfig

/** 更新弹窗内部状态：询问 / 选择下载方式 / 观察后台下载 / 失败。 */
private sealed interface UpdatePhase {
    data object Ask : UpdatePhase
    data object Choose : UpdatePhase
    data object Watching : UpdatePhase
    data class Failed(val message: String) : UpdatePhase
}

/**
 * 发现新版本时的统一提示弹窗：启动自动检查和设置页手动检查共用。
 * 下载全部放在 [UpdateDownloadService] 里，弹窗关掉也能继续下载、继续使用工具箱。
 */
@Composable
fun UpdateDialog(info: AppUpdate.Info, onDismiss: () -> Unit) {
    val context: Context = LocalContext.current
    var phase by remember { mutableStateOf<UpdatePhase>(UpdatePhase.Ask) }
    val bgActive by AppUpdate.BackgroundDownload.active.collectAsState()
    val bgProgress by AppUpdate.BackgroundDownload.progress.collectAsState()
    val bgError by AppUpdate.BackgroundDownload.error.collectAsState()

    /** @param background true = 启动后关闭弹窗；false = 留在弹窗看进度。 */
    fun startDownload(background: Boolean) {
        AppUpdate.BackgroundDownload.error.value = null
        UpdateDownloadService.start(context, info, autoInstall = !background)
        if (background) {
            Toast.makeText(context, "已开始在后台下载，可继续使用工具箱", Toast.LENGTH_SHORT).show()
            onDismiss()
        } else {
            phase = UpdatePhase.Watching
        }
    }

    // 已经在下载了（例如从设置页再次打开），直接显示进度
    LaunchedEffect(Unit) {
        if (AppUpdate.BackgroundDownload.active.value) phase = UpdatePhase.Watching
    }

    // 服务结束后同步结果：前台模式安装器已弹出则关弹窗；后台模式留通知；失败给重试入口
    LaunchedEffect(bgActive, bgError) {
        if (phase !is UpdatePhase.Watching) return@LaunchedEffect
        if (!bgActive) {
            val error = bgError
            if (error.isNullOrBlank()) {
                onDismiss()
            } else {
                phase = UpdatePhase.Failed(error)
                AppUpdate.BackgroundDownload.error.value = null
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = when (phase) {
                        is UpdatePhase.Failed -> "更新失败"
                        is UpdatePhase.Watching -> "正在下载新版"
                        else -> "发现新版本"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(10.dp))

                when (val p = phase) {
                    is UpdatePhase.Ask -> {
                        Text("当前版本 v${BuildConfig.VERSION_NAME}，最新版本 v${info.version}。")
                        if (info.publishedAt.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "发布日期：${info.publishedAt.take(10)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "点「立即更新」选择下载方式，全程在应用内完成，无需打开浏览器。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onDismiss) { Text("稍后再说") }
                            Button(onClick = { phase = UpdatePhase.Choose }) { Text("立即更新") }
                        }
                    }

                    is UpdatePhase.Choose -> {
                        Text("当前版本 v${BuildConfig.VERSION_NAME}，最新版本 v${info.version}。")
                        Spacer(Modifier.height(12.dp))
                        Text("选择下载方式", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { startDownload(background = true) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("后台下载（推荐）") }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "下载时可继续用工具箱；完成后在应用内弹窗询问，点「立即安装」才会跳系统安装器。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { startDownload(background = false) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("留在这一页看进度") }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onDismiss) { Text("取消") }
                    }

                    is UpdatePhase.Watching -> {
                        val pct = (bgProgress * 100).toInt().coerceIn(0, 100)
                        Text("正在下载最新版 v${info.version}…")
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { bgProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (bgProgress > 0f) "$pct%" else "正在连接下载站…",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "可以关掉这一页继续用工具箱；下载完成后在应用内弹窗询问，绝不自动跳系统安装器。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = {
                                runCatching {
                                    context.stopService(Intent(context, UpdateDownloadService::class.java))
                                }
                                AppUpdate.BackgroundDownload.active.value = false
                                onDismiss()
                            }) { Text("取消下载") }
                            Button(onClick = {
                                UpdateDownloadService.toBackground(context)
                                Toast.makeText(context, "已转为后台下载，完成后会通知你", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }) { Text("转到后台") }
                        }
                    }

                    is UpdatePhase.Failed -> {
                        Text("当前版本 v${BuildConfig.VERSION_NAME}，最新版本 v${info.version}。")
                        Spacer(Modifier.height(8.dp))
                        Text(p.message, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "可重试，或稍后再说。",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onDismiss) { Text("稍后再说") }
                            Button(onClick = { startDownload(background = true) }) { Text("后台下载") }
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { startDownload(background = false) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("重试并查看进度") }
                    }
                }
            }
        }
    }
}

/**
 * 下载完成后的应用内弹窗。下载服务不会自动拉起系统安装器；
 * 只有用户在这里点「立即安装」才交给系统安装器，点「稍后安装」只关弹窗。
 */
@Composable
fun UpdateCompleteDialog(info: AppUpdate.Info, onDismiss: () -> Unit) {
    val context: Context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("新版已下载完成", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Text("v${BuildConfig.VERSION_NAME} → v${info.version} 的安装包已经准备好。")
                Spacer(Modifier.height(8.dp))
                Text(
                    "下面两个按钮由你决定何时安装；现在不会自动跳转到系统安装界面。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("稍后安装") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        AppUpdate.BackgroundDownload.completed.value = null
                        when (val result = AppUpdate.installDownloaded(context, info)) {
                            is AppUpdate.InstallResult.Failed -> Toast.makeText(
                                context, result.message, Toast.LENGTH_LONG
                            ).show()
                            else -> Unit
                        }
                        onDismiss()
                    }) { Text("立即安装") }
                }
            }
        }
    }
}
