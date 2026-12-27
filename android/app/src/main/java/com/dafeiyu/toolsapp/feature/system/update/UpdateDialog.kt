package com.dafeiyu.toolsapp.feature.system.update

import android.content.Context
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

/** 更新弹窗内部状态：询问 / 观察下载 / 失败。 */
private sealed interface UpdatePhase {
    data object Ask : UpdatePhase
    data object Watching : UpdatePhase
    data class Failed(val message: String) : UpdatePhase
}

/**
 * 发现新版本时的统一提示弹窗：启动自动检查和设置页手动检查共用。
 * 点「立即更新」直接开始下载并留在弹窗看进度；底部「取消下载」删除未完成文件，
 * 「后台下载」隐藏进度到后台继续下。下载始终在 [UpdateDownloadService] 中进行，
 * 关掉弹窗也不中断。
 */
@Composable
fun UpdateDialog(info: AppUpdate.Info, onDismiss: () -> Unit) {
    val context: Context = LocalContext.current
    var phase by remember { mutableStateOf<UpdatePhase>(UpdatePhase.Ask) }
    val bgActive by AppUpdate.BackgroundDownload.active.collectAsState()
    val bgProgress by AppUpdate.BackgroundDownload.progress.collectAsState()
    val bgError by AppUpdate.BackgroundDownload.error.collectAsState()

    /** 已下载好的安装包直接安装，不再走网络。 */
    var apkReady by remember { mutableStateOf(AppUpdate.readyApk(context, info) != null) }

    fun installReadyApk() {
        when (val result = AppUpdate.installDownloaded(context, info)) {
            is AppUpdate.InstallResult.Failed -> Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
            else -> Unit
        }
        onDismiss()
    }

    /** @param background true = 启动后关闭弹窗、进度转到后台；false = 留在弹窗看进度。 */
    fun startDownload(background: Boolean) {
        if (AppUpdate.readyApk(context, info) != null) {
            apkReady = true
            installReadyApk()
            return
        }
        AppUpdate.BackgroundDownload.error.value = null
        UpdateDownloadService.start(context, info, autoInstall = false)
        if (background) {
            Toast.makeText(context, "已转到后台下载，可继续使用工具箱", Toast.LENGTH_SHORT).show()
            onDismiss()
        } else {
            phase = UpdatePhase.Watching
        }
    }

    /** 取消下载：停服务、清状态、删除未下载完的临时文件。 */
    fun cancelDownload() {
        UpdateDownloadService.cancel(context)
        AppUpdate.discardPartialDownloads(context)
        AppUpdate.BackgroundDownload.active.value = false
        AppUpdate.BackgroundDownload.error.value = null
        AppUpdate.BackgroundDownload.progress.value = 0f
        Toast.makeText(context, "已取消下载", Toast.LENGTH_SHORT).show()
        onDismiss()
    }

    // 已经在下载了（例如从设置页再次打开），直接显示进度
    LaunchedEffect(Unit) {
        if (AppUpdate.BackgroundDownload.active.value) phase = UpdatePhase.Watching
    }

    // 服务结束后同步结果：成功由 MainActivity 的应用内弹窗接管，这里只关弹窗；失败给重试入口
    LaunchedEffect(bgActive, bgError) {
        if (phase !is UpdatePhase.Watching) return@LaunchedEffect
        if (!bgActive) {
            val error = bgError
            if (error.isNullOrBlank() || error == "下载已取消") {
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
                            if (apkReady)
                                "v${info.version} 的安装包已下载完成，点击「立即安装」即可，无需重新下载。"
                            else
                                "点击「立即更新」开始下载，全程在应用内完成；下载时可取消或转到后台。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onDismiss) { Text("稍后再说") }
                            Button(onClick = { startDownload(background = false) }) {
                                Text(if (apkReady) "立即安装" else "立即更新")
                            }
                        }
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
                            "下载完成后在应用内弹窗询问，绝不自动跳系统安装器。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            OutlinedButton(onClick = ::cancelDownload) { Text("取消下载") }
                            Spacer(Modifier.weight(1f))
                            Button(onClick = {
                                // 复用当前下载任务，只把进度转到后台，不重复下载
                                UpdateDownloadService.toBackground(context)
                                Toast.makeText(context, "已转到后台下载，可继续使用工具箱", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }) { Text("后台下载") }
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
                            Button(onClick = { startDownload(background = false) }) { Text("重试") }
                        }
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
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "安装提示：荣耀/华为等机型若弹出“安全模式提醒 / 未验证应用”，是系统安装器对未上架应用的提示，应用本身无法绕过。" +
                            "可在「应用市场 › 我的 › 安全检测 › 右上角设置」关闭安全模式，或安装时先断网；" +
                            "详细步骤见「设置 › 支持与关于 › 帮助中心」。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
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
