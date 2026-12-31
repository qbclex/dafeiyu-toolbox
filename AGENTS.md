# AGENTS.md — 大肥鱼工具箱（Android）

> 本文件对本工作区**每轮对话自动生效**（Antigravity / 其他读取 AGENTS.md 的 AI 工具通用）。
> **动手前先完整阅读根目录 `HANDOVER.md`**（本地交接文档，不入库）：里面有项目全貌、构建/实测命令、完整发版 SOP、踩坑表与红线。
> 历史细节见 `.workbuddy/memory/` 最近日志与 `dist/release-notes-*.md`。

## 项目速览

- Android 工具箱：205 个工具 / 20 个分类，**无登录、离线优先**。Kotlin + Jetpack Compose + Material3（AGP 9.2.1 / Gradle 9.8.2 / compileSdk 37 / minSdk 26 / targetSdk 36 / media3 1.11.0）。
- 应用 ID `com.dafeiyu.toolbox`，代码包 `com.dafeiyu.toolsapp`，主源码在 `android/app/src/main/java/com/dafeiyu/toolsapp/`。
- 工作目录（WSL 内）：`~/projects/dafeiyu_toolbox`（纯 ASCII 路径，**不要移动或改名**；Windows 原目录 `C:\Users\qbcle\Desktop\dafeiyu_toolbox` 只作备份，`archive/` 4.2GB 归档留在 Windows 那份，不在 WSL 里）；版本号在 `android/app/build.gradle.kts`（当前 1.12.16 / versionCode 68）。

## 硬性红线

1. **改动闭环** = 修改 → 构建 → 实测（模拟器/真机）→ git 提交推送 `main` → 打 tag → GitHub Release 草稿转正 latest → 校验 → 回填发布说明 → 记日志。**发布默认走 GitHub**，完整步骤见 `HANDOVER.md` 第 4 节。
2. `gh workflow run release-build.yml` **必须显式传 3 个 inputs**：`-f tag=`、`-f asset_name=`、`-f title=`，否则按默认值 v1.9.9 误发。
3. 永远保留 `android/app/keystore/dafeiyu-release.jks`（发布签名，不入库），不得更换签名。
4. 本地私有内容**绝不提交**进公开仓库：`work/`、`.workbuddy/`、`dist/*.apk`、`android/app/keystore/`、`音乐音源/`、`HANDOVER.md` 等（完整清单见 `HANDOVER.md` 第 5、7 节）。
5. 设备：只操控**当轮用户授权**的设备（近期为模拟器 `emulator-5554`）；对照机 `69ed8457` 永远不要动；是否动荣耀真机以用户当轮说明为准。
6. 界面以**商业软件精致感**为目标；工具内网页一律 App 内打开；整合第三方源要做成内置自动加载；系统媒体胶囊只用标准 `MediaSession + MediaStyle 通知 + 前台服务`，不伪造。
7. 地区表述一律写「中国台湾 / 中国香港 / 中国澳门」；包体敏感（新增素材先评估体积）。
8. 改动前如果方案不唯一/代价大，先给用户方案再动手。
9. **目录约定**：保持仓库根整洁，临时探测/截图放 `work/`（结构见 `work/README.md`），过时文件移入 `archive/`（清单见 `archive/README.md`，本地不入库），不要散落在根目录。`android/app/build`、`android/.gradle` 已清理，首次构建会自动重建（多花几分钟）。

## 常用命令（WSL，在 `~/projects/dafeiyu_toolbox/android` 目录）

环境已用 `work/wsl-setup.sh` 配好：JDK 21、Linux 版 Android SDK 在 `~/Android/Sdk`、`android/local.properties` 已指向它，环境变量写在 `~/.bashrc`。若 `java -version` 不是 21 或 `adb` 找不到，先 `source ~/.bashrc`（JDK 路径可用 `echo $JAVA_HOME` 查看）。

```bash
cd ~/projects/dafeiyu_toolbox/android
./gradlew --no-daemon :app:compileDebugKotlin    # 快速编译检查
./gradlew --no-daemon :app:assembleDebug         # 模拟器实测包
./gradlew --no-daemon :app:assembleRelease       # 发布包 -> app/build/outputs/apk/release/app-release.apk
```

- adb：直接敲 `adb`（`~/.local/bin/adb` 包装的是 **Windows 的 `adb.exe`**，控制的是 Windows 上的模拟器）；装包、截图、`start_route` 深链、`logcat -b crash` 用法见 `HANDOVER.md` 第 3 节。
- 模拟器仍在 Windows 上：从 WSL 用下面命令启动（后台）；等 `adb wait-for-device` + `adb -s emulator-5554 shell getprop sys.boot_completed` 返回 1；测完 `adb -s emulator-5554 emu kill`。
  ```bash
  powershell.exe -NoProfile -Command "Start-Process 'C:\Users\qbcle\AppData\Local\Android\Sdk\emulator\emulator.exe' -ArgumentList '-avd Medium_Phone_API_37.0 -no-snapshot-load -no-boot-anim -dns-server 223.5.5.5,119.29.29.29,8.8.8.8 -gpu swiftshader_indirect'"
  ```
- 界面自动化抓取脚本：`python3 work/_le/dump_ui.py work/_le/<name>`（找不到 `adb` 时会自动用 Windows 的 `adb.exe`）。
- git / gh：WSL 里已登录 `qbclex`（`repo`/`workflow` scope），并且同步了 Windows 根证书，`git push`、`gh release` 直接可用；若遇 502/超时，再 `env -u HTTP_PROXY -u HTTPS_PROXY -u http_proxy -u https_proxy -u ALL_PROXY -u all_proxy` 并给 git 加 `-c http.proxy= -c https.proxy=`。
- 发版/歌词/音乐模块的细则分别在 `.agents/rules/release.md`、`.agents/rules/music.md`（按需自动加载）。
