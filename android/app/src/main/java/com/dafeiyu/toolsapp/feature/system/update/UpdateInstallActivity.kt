package com.dafeiyu.toolsapp.feature.system.update

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

/**
 * 后台下载完成通知的点击入口。
 *
 * 只有用户主动点通知才会启动这个透明 Activity，再由它把安装包交给系统安装器，
 * 因此不会在用户正使用其他工具时突然跳到安装界面。
 */
class UpdateInstallActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val info = AppUpdate.Info(
            version = intent.getStringExtra(UpdateDownloadService.EXTRA_VERSION).orEmpty(),
            name = intent.getStringExtra(UpdateDownloadService.EXTRA_NAME).orEmpty(),
            size = intent.getLongExtra(UpdateDownloadService.EXTRA_SIZE, 0L),
            publishedAt = "",
            source = "后台下载",
            downloadUrl = intent.getStringExtra(UpdateDownloadService.EXTRA_URL).orEmpty(),
            fallbackUrl = intent.getStringExtra(UpdateDownloadService.EXTRA_FALLBACK).orEmpty(),
        )
        when (val result = AppUpdate.installDownloaded(this, info)) {
            is AppUpdate.InstallResult.Failed -> {
                Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
            }
            else -> Unit
        }
        finish()
    }
}
