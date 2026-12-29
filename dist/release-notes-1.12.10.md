# 大肥鱼工具箱 1.12.10 更新说明

热修复：修复音乐播放后 5～10 秒整 App 闪退的问题，系统媒体胶囊（含荣耀灵动胶囊）恢复可用。

## 修复内容
- **闪退原因**：此前用手动 `startForegroundService(Intent)` 启动 media3 的 `MediaSessionService`。无 action 的 Intent 会被 `onStartCommand` 直接返回，既不 `addSession` 也不调用 `startForeground`，5 秒后系统抛出 `ForegroundServiceDidNotStartInTimeException`，整 App 闪退，通知和系统胶囊也始终不出现。
- **修复方式**：删除手动 `startForegroundService`，改用 `MediaController.Builder(ctx, SessionToken(ctx, ComponentName(ctx, MusicPlaybackService::class.java))).buildAsync()` 绑定服务，由 media3 自己完成前台服务与通知的启动。
- **服务重建保护**：`MusicPlaybackService.onDestroy()` 不再释放核心单例的播放器与 `MediaSession`，避免服务重建时误释放正在播放的实例。

## 荣耀真机实测
- 播放歌单：`dumpsys media_session` 显示 `state=PLAYING`，元数据有歌名与歌手。
- 通知：id=1001、channel=media3、`FOREGROUND_SERVICE`、`category=transport`。
- 按 Home 回到桌面：服务 `isForeground=true`、`foregroundId=1001`、`types=0x2`（mediaPlayback）。
- 顶部灵动胶囊出现（折叠态：封面 + 音频律动，切到其他 App 仍在）；展开为大卡片（封面、歌名、歌手、进度条、上一首/暂停）。
- 胶囊内暂停/继续、点卡片主体回到音乐页均正常；后台自动切到下一首，crash buffer 为空。
- 已知小现象：点胶囊卡片主体回到的是音乐首页（MusicHub），而不是全屏播放器页。

## 安装包
- 版本号：1.12.10（versionCode 62）
- 文件：`dafeiyu-toolbox-1.12.10.apk`
- 大小：27,146,351 字节（约 25.9 MB）
- SHA-256：`2a6780e5c7a5ac0c8efa1b15129b57258552e5206da6414f386ab5864d901e47`
- 签名：`Dafeiyu Toolbox`（CN=Dafeiyu Toolbox, O=Dafeiyu, L=Zhengzhou）
- 安装包由 `release` 签名构建；与旧版非同签名时需先卸载再安装，卸载前注意备份。
