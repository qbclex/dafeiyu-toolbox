package com.dafeiyu.toolsapp.feature.system.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.dafeiyu.toolsapp.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * 更新包后台下载服务。
 *
 * 以前更新是在弹窗协程里下载的：关掉弹窗就等于中断下载，用户只能干等。
 * 现在下载放进前台服务，弹窗关掉、切到别的工具都能继续下载；下载完成后
 * AppUpdate 会直接拉起系统安装器，不需要用户回来点任何按钮。
 */
class UpdateDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var cancelled = false
    private var version = ""

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            cancelled = true
            AppUpdate.BackgroundDownload.active.value = false
            AppUpdate.BackgroundDownload.error.value = "已取消下载"
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent == null) return START_NOT_STICKY

        cancelled = false
        version = intent.getStringExtra(EXTRA_VERSION).orEmpty()
        val info = AppUpdate.Info(
            version = version,
            name = intent.getStringExtra(EXTRA_NAME).orEmpty(),
            size = intent.getLongExtra(EXTRA_SIZE, 0L),
            publishedAt = "",
            source = "后台下载",
            downloadUrl = intent.getStringExtra(EXTRA_URL).orEmpty(),
            fallbackUrl = intent.getStringExtra(EXTRA_FALLBACK).orEmpty(),
        )

        AppUpdate.BackgroundDownload.active.value = true
        AppUpdate.BackgroundDownload.progress.value = 0f
        AppUpdate.BackgroundDownload.error.value = null
        startForeground(NOTIFY_ID, progressNotification(0))

        scope.launch {
            val result = AppUpdate.downloadAndInstall(
                context = applicationContext,
                info = info,
                onProgress = { p ->
                    AppUpdate.BackgroundDownload.progress.value = p
                    postProgress((p * 100).toInt().coerceIn(0, 100))
                },
                isCancelled = { cancelled },
            )
            AppUpdate.BackgroundDownload.active.value = false
            when (result) {
                is AppUpdate.InstallResult.InstallStarted -> {
                    // 系统安装界面已经弹出，通知可以直接撤掉
                }
                is AppUpdate.InstallResult.Failed -> {
                    AppUpdate.BackgroundDownload.error.value = result.message
                    if (result.message != "下载已取消") postFailure(result.message)
                }
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "更新下载",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "应用更新包下载进度" }
            manager.createNotificationChannel(channel)
        }
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun cancelIntent(): PendingIntent = PendingIntent.getService(
        this,
        1,
        Intent(this, UpdateDownloadService::class.java).setAction(ACTION_CANCEL),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun progressNotification(percent: Int) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("正在下载新版 v$version")
            .setContentText(if (percent > 0) "$percent% · 可继续使用工具箱" else "正在连接下载站…")
            .setProgress(100, percent, percent <= 0)
            .setOngoing(true)
            .setContentIntent(openAppIntent())
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "取消", cancelIntent())
            .build()

    private fun postProgress(percent: Int) {
        runCatching {
            getSystemService(NotificationManager::class.java).notify(NOTIFY_ID, progressNotification(percent))
        }
    }

    private fun postFailure(message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("更新下载失败")
            .setContentText(message.take(80))
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        runCatching {
            getSystemService(NotificationManager::class.java).notify(FAIL_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "update_download"
        private const val NOTIFY_ID = 2027
        private const val FAIL_ID = 2028
        private const val ACTION_CANCEL = "com.dafeiyu.toolsapp.update.CANCEL"

        const val EXTRA_VERSION = "version"
        const val EXTRA_NAME = "name"
        const val EXTRA_SIZE = "size"
        const val EXTRA_URL = "url"
        const val EXTRA_FALLBACK = "fallback"

        fun start(context: Context, info: AppUpdate.Info) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                putExtra(EXTRA_VERSION, info.version)
                putExtra(EXTRA_NAME, info.name)
                putExtra(EXTRA_SIZE, info.size)
                putExtra(EXTRA_URL, info.downloadUrl)
                putExtra(EXTRA_FALLBACK, info.fallbackUrl)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
