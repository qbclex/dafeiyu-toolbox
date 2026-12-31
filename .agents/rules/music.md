---
trigger: glob
globs: "**/feature/recommend/music/*.kt, **/feature/music/*.kt"
description: "音乐模块（播放核心/媒体胶囊、歌词、歌手目录与简介、下载标签、悬浮窗）修改约定与已踩坑"
---

# 音乐模块规则（`feature/recommend/music/` 等）

## 架构要点（别打破）

- **播放核心** `MusicPlaybackCore`：单例 object，3 路 ExoPlayer 轮换预载（每次各自 `DefaultLoadControl`）；对外 `mainPlayer()/togglePlay/playPrev/playNext/seekTo/setSpeed/switchTo/stopPlayback/releaseAll/refreshSession`。
- **媒体胶囊**：`MusicPlaybackService : MediaSessionService`，`onGetSession` 返回核心的 `MediaSession`；`MusicPlaybackCore.ensureServiceConnected` 用 `MediaController.Builder(ctx, SessionToken(...)).buildAsync()` 绑定服务。**禁止裸 `startForegroundService`**（5 秒超时闪退且胶囊不出现）；`onDestroy` 不要 `releaseAll()`。`MusicSessionPlayer : SimpleBasePlayer` 向系统暴露完整队列（上一首/下一首/播放列表才与 App 内一致）。只用标准 MediaSession + MediaStyle 通知，不用无障碍/悬浮窗伪造。
- **歌词**：`MusicHubKit.findLyrics(song)` 每路结果经 `withWordFallback`：有网易云 `yrc` 直接用（`parseYrc`）；没有时 `WordLyricSource.fetch(song, base)` 依次取酷狗 KRC、QQ QRC 逐字源，解析后过滤署名行（`isCreditText`）与 `timeMs<=400` 的源站标题行，按字袋重合度 ≥0.72 校验选版本，再用 `alignToBase` 以网易云 LRC 行时间顺序配对取中位偏移校准（|中位数|≥200ms 且 ≥60% 配对在 ±600ms 内才整体平移）。KRC = `<start,dur>文字`（时间相对行首，XOR key + 去 4 字节头 + zlib）；QRC = `文字(start,dur)`（时间绝对，hex 魔改 DES + zlib，表在 `WordLyricSource.kt`）。QQ 候选按歌名/歌手/时长（±8s）筛选，避免翻唱/现场版串词。
- **歌词 UI**：`MusicHubUi.buildTimedLyrics` 生成逐字时间片并排除空格标点瞬时点亮；`MusicLyricsOverlay` 33ms 轮询 `mainPlayer().currentPosition` 写 `smoothPos`，只驱动当前行重组。「跟唱」= 原「卡拉 OK」：当前行放大 + 橙色逐字点亮，文案统一叫「跟唱 / 跟唱模式」。
- **歌手**：`ArtistDirectory.hot()` 的榜单顺序来自 **QQ 音乐歌手页** `v8.fcg?channel=singer&page=list&key=all_all_all&pagesize=100`（`data.list[].Fsinger_name`），再映射到网易云歌手（本地 `ALL` → 网易云 `artist/list` 池 → `search/get?type=100`）。**不要退回网易云 `artist/list` 当热榜**（它按曲库顺序，用户明确说不对）。缓存 key `list_v2` / `stamp_v2`（改榜单源时升级 key 让旧缓存失效）。简介：`ArtistBios.kt` 158 条人工完整介绍（多条 70~167 字）优先，远端折 `cleanRemoteDesc`（上限 220 字、句末截断）。地区一律写「中国台湾 / 中国香港 / 中国澳门」。
- **下载**：`MusicDownloader` 写 ID3（MP3）/ VORBIS_COMMENT+PICTURE（FLAC），并在同目录写同名 `.lrc`（`saveLrcSidecar`：MediaStore.Files + `text/plain`，失败退回 `File.writeBytes`；重复下载覆盖旧文件）。标签内容由 `MusicHubScreen.startDownload` 组装：`Tags(title, artist, album, lyrics=toLrcText(findLyrics(song)), coverUrl)`。
- **悬浮窗**：`MusicFloatingWindow` 收起态为封面球；展开卡片按钮顺序：上一首、播放/暂停、下一首、关闭。关闭叉号弹 `AlertDialog("关闭音乐？")`：「关闭音乐」→ `MusicPlaybackCore.stopPlayback()`（pause + seekTo(0) + positionMs=0 + playing=false + syncSessionPlayer）；「仅隐藏悬浮窗」→ 只设 `closedFor`，音乐继续；「取消」。阅读页（`NovelStage.Read`）通过 `MusicFloatVisibility.suppressed` 隐藏悬浮窗。
- **单常量 64KB 限制**：`ArtistDirectory.RAW` 等大类文本必须拆成 `RAW1..RAWn` 多段拼接，否则报 `UTF8 string too large`。

## 改动后的最低验证

- 至少编译 `:app:assembleDebug` 并装到 `emulator-5554` 实测对应界面：播放页/歌词页各截一张图；`logcat -b crash` 为空。
- 改播放控制：`adb shell dumpsys media_session | grep -i "state="` 确认 PLAYING/PAUSED 与当前歌名；改悬浮窗/胶囊要实测上一首/下一首、关闭弹窗两种分支。
- 改歌词：用《罗生门（Follow）》（无 yrc，KRC 路径）、《一半一半》、《海屿你》（有 yrc，直出）三首回归，看当前行逐字点亮是否跟演唱；无 yrc 歌首句不得出现「源站标题行（歌名 - 歌手）」或署名行。
- 改下载：检查 `/sdcard/Music/大肥鱼工具箱/` 下 `.mp3` 与同名 `.lrc` 同时存在且 `.lrc` 首行是真实歌词时间。
