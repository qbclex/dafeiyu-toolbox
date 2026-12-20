package com.dafeiyu.toolsapp.feature.system.update

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.BuildConfig
import kotlinx.coroutines.launch

/** 更新弹窗内部状态：询问 / 下载中 / 失败。 */
private sealed interface UpdatePhase {
    data object Ask : UpdatePhase
    data class Downloading(val progress: Float) : UpdatePhase
    data class Failed(val message: String) : UpdatePhase
}

/**
 * 发现新版本时的统一提示弹窗：启动自动检查和设置页手动检查共用。
 * 点击「立即更新」后在应用内直接下载并安装，不跳转浏览器。
 */
@Composable
fun UpdateDialog(info: AppUpdate.Info, onDismiss: () -> Unit) {
    val context: Context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf<UpdatePhase>(UpdatePhase.Ask) }
    var progress by remember { mutableFloatStateOf(0f) }

    fun startDownload() {
        progress = 0f
        phase = UpdatePhase.Downloading(0f)
        scope.launch {
            when (val result = AppUpdate.downloadAndInstall(context, info) { p ->
                progress = p
                phase = UpdatePhase.Downloading(p)
            }) {
                is AppUpdate.InstallResult.InstallStarted -> onDismiss()
                is AppUpdate.InstallResult.Failed ->
                    phase = UpdatePhase.Failed(result.message)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (phase) {
                    is UpdatePhase.Failed -> "更新失败"
                    else -> "发现新版本"
                },
            )
        },
        text = {
            Column {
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
                        if (info.name.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "安装包：${info.name}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("点「立即更新」将在应用内下载最新版并自动安装，无需打开浏览器。")
                    }

                    is UpdatePhase.Downloading -> {
                        val pct = (p.progress * 100).toInt().coerceIn(0, 100)
                        Text("正在下载最新版 v${info.version}…")
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { p.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (p.progress > 0f) "$pct%" else "正在连接下载站…",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "下载完成后会自动弹出系统安装界面。",
                            style = MaterialTheme.typography.bodySmall,
                        )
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
                    }
                }
            }
        },
        confirmButton = {
            when (phase) {
                is UpdatePhase.Ask, is UpdatePhase.Failed ->
                    TextButton(onClick = { startDownload() }) { Text("立即更新") }
                is UpdatePhase.Downloading -> {
                    // 下载中不给确认按钮，避免重复触发
                }
            }
        },
        dismissButton = {
            when (phase) {
                is UpdatePhase.Downloading ->
                    TextButton(onClick = onDismiss) { Text("取消下载") }
                else ->
                    TextButton(onClick = onDismiss) { Text("稍后再说") }
            }
        },
    )
}
