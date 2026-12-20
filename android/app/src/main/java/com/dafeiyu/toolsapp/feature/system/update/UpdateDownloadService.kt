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
 * 现在下载放进前台服务，弹窗关掉、切到别的工具都能继续下载。
 * 后台模式下载完成后只发一条通知，用户点通知才安装，不会打断正在用的工具；
 * 留在弹窗看进度的模式仍会在完成后自动拉起系统安装器。
 */
class UpdateDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var cancelled = false
    @Volatile private var autoInstall = true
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
        if (intent?.action == ACTION_TO_BACKGROUND) {
            // 用户从「看进度」切到后台：当前下载不中断，只把完成行为改成通知提醒
            autoInstall = false
            AppUpdate.BackgroundDownload.autoInstall.value = false
            return START_NOT_STICKY
        }
        if (intent == null) return START_NOT_STICKY

        cancelled = false
        version = intent.getStringExtra(EXTRA_VERSION).orEmpty()
        autoInstall = intent.getBooleanExtra(EXTRA_AUTO_INSTALL, true)
        AppUpdate.BackgroundDownload.autoInstall.value = autoInstall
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
                autoInstall = autoInstall,
            )
            AppUpdate.BackgroundDownload.active.value = false
            when (result) {
                is AppUpdate.InstallResult.InstallStarted -> {
                    // 前台模式的系统安装界面已经弹出，通知可以直接撤掉
                }
                is AppUpdate.InstallResult.Downloaded -> {
                    // 后台模式：只提示，不跳转，把安装时机交给用户
                    postCompleted(info)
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
            manager.createNotificationChannel(
                NotificationChannel(
                    DONE_CHANNEL_ID,
                    "更新下载完成",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = "新版安装包已就绪，点通知后再安装" }
            )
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

    /** 用户主动点完成通知时才拉起安装器，绝不自动跳转。 */
    private fun installIntent(info: AppUpdate.Info): PendingIntent = PendingIntent.getActivity(
        this,
        2,
        Intent(this, UpdateInstallActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_VERSION, info.version)
            .putExtra(EXTRA_NAME, info.name)
            .putExtra(EXTRA_SIZE, info.size)
            .putExtra(EXTRA_URL, info.downloadUrl)
            .putExtra(EXTRA_FALLBACK, info.fallbackUrl),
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

    private fun postCompleted(info: AppUpdate.Info) {
        val notification = NotificationCompat.Builder(this, DONE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("新版 v${info.version} 已下载完成")
            .setContentText("点这里安装，不会打断你正在做的事")
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(installIntent(info))
            .build()
        runCatching {
            getSystemService(NotificationManager::class.java).notify(DONE_ID, notification)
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
        private const val DONE_CHANNEL_ID = "update_download_done"
        private const val NOTIFY_ID = 2027
        private const val FAIL_ID = 2028
        private const val DONE_ID = 2029
        private const val ACTION_CANCEL = "com.dafeiyu.toolsapp.update.CANCEL"
        private const val ACTION_TO_BACKGROUND = "com.dafeiyu.toolsapp.update.TO_BACKGROUND"
        private const val EXTRA_AUTO_INSTALL = "auto_install"

        const val EXTRA_VERSION = "version"
        const val EXTRA_NAME = "name"
        const val EXTRA_SIZE = "size"
        const val EXTRA_URL = "url"
        const val EXTRA_FALLBACK = "fallback"

        fun start(context: Context, info: AppUpdate.Info, autoInstall: Boolean) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                putExtra(EXTRA_VERSION, info.version)
                putExtra(EXTRA_NAME, info.name)
                putExtra(EXTRA_SIZE, info.size)
                putExtra(EXTRA_URL, info.downloadUrl)
                putExtra(EXTRA_FALLBACK, info.fallbackUrl)
                putExtra(EXTRA_AUTO_INSTALL, autoInstall)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        /** 「转到后台」：不中断当前下载，只把完成后的行为改为通知提醒。 */
        fun toBackground(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, UpdateDownloadService::class.java).setAction(ACTION_TO_BACKGROUND)
                )
            }
            AppUpdate.BackgroundDownload.autoInstall.value = false
        }
    }
}
