package com.dafeiyu.toolsapp.feature.music

import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.dafeiyu.toolsapp.feature.recommend.music.MusicPlaybackCore

/**
 * 音乐前台媒体服务。
 *
 * 继承 media3 的 [MediaSessionService]：由 media3 自动接管
 *  - MediaStyle 通知（折叠态胶囊 / 展开态大卡片由各厂商系统渲染）
 *  - startForeground（mediaPlayback 类型）
 *  - AudioFocus（其他应用占用焦点时暂停 / 降低音量 / 让出）
 *  - setSessionActivity 的 PendingIntent 作为“点卡片回播放页”的 contentIntent
 *
 * 不需要无障碍或悬浮窗伪造：系统胶囊（小米焦点通知 / OPPO 流体云 / vivo 原子岛 /
 * 荣耀灵动胶囊 / 华为实况窗）会基于标准 MediaSession + MediaStyle 通知自动识别。
 */
class MusicPlaybackService : MediaSessionService() {

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        // 保证播放器与 MediaSession 已创建；首次由音乐页 ensurePlayers，这里兜底
        MusicPlaybackCore.ensurePlayers(this)
        return MusicPlaybackCore.mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // 用户从最近任务划掉 App：不在播放时才真正停止，播放中则保留前台服务
        if (!MusicPlaybackCore.playing.value) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        super.onDestroy()
        // 不在这里释放播放器 / MediaSession：它们归 MusicPlaybackCore 单例所有，
        // 由音乐页或显式停止调用 releaseAll() 释放，避免服务重建时误把正在播放的实例释放掉。
    }
}
