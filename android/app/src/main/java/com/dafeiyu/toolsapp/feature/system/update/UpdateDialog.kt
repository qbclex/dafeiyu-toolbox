package com.dafeiyu.toolsapp.feature.system.update

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.BuildConfig

/** 发现新版本时的统一提示弹窗：启动自动检查和设置页手动检查共用。 */
@Composable
fun UpdateDialog(info: AppUpdate.Info, onDismiss: () -> Unit) {
    val context: Context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("发现新版本") },
        text = {
            Column {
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
                Text("点「前往下载」打开国内下载页，获取最新版安装包。")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                AppUpdate.openDownloadPage(context)
                onDismiss()
            }) { Text("前往下载") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("稍后再说") }
        },
    )
}
