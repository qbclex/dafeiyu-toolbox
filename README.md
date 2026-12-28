# 大肥鱼工具箱

一款面向日常使用的 Android 工具箱，包含 205 个工具、20 个分类。绝大多数功能可离线使用。

<p>
  <img src="docs/screenshots/home.png" width="24%" />
  <img src="docs/screenshots/categories.png" width="24%" />
  <img src="docs/screenshots/settings.png" width="24%" />
  <img src="docs/screenshots/dark.png" width="24%" />
</p>

## 功能特性

- **205 个工具 / 20 个分类**：精选、视频解析、新闻资讯、阅读追番、学习成长、百科查询、文本办公、图片工具、绘画拼贴、色彩设计、创意工坊、影音工具、壁纸头像、设备工具、生活日常、时间历法、计算换算、游戏娱乐、文案灵感、关于。
- **工作台**：品牌抬头 + 问候语、最近使用（固定一排）、我的收藏、大肥鱼推荐；底部胶囊导航。
- **分类页**：左侧图标导航栏（全部 + 20 个分类），右侧分类卡片展示分类图标、说明与工具网格；「全部」按分组平铺。
- **界面风格**：极简（黑白细线）、标准（奶油底色 + 大肥鱼暖风）、液态玻璃（通透玻璃 + 流光背景），各自支持浅色 / 深色与多种主题配色；功能图标默认跟随界面风格。
- **全局背景纹理**：参照 dsh-go，可选 24dp 方格、28dp 横线、点阵或无纹理，统一作用于壳层与工具内部页面。
- **收藏**：分类页长按或点星标收藏，展示在工作台收藏卡，使用 SharedPreferences 持久化。
- **深色模式**：一键切换，状态栏与导航栏图标自动适配。
- **双形象**：鲸鱼娘（图标、问候头像、设置/关于）与胖鲸（收藏空态、分类页、波浪页脚）。
- **肥鱼小屋**：设置页横幅进入的离线 3D 鲸屋，支持拖动旋转、双指缩放、切换心境与角色互动；「图标底色跟随主题」可在设置 · 主题与外观中关闭。
- **阅读与学习**：小说阅读（热榜、热门推荐、多源搜索、书架/历史/下载/阅读器，含 11 套字体、竹子纹理、章节拖动、听书与自动阅读）；学习分类 7 个工具（专注时刻 / 作业待办 / 公式速查 / 单词 / ZZUPocket / 学习资源 / RUNSHOT）。
- **音乐**：三源自动匹配整首播放，提供标准 / 高品质 / 无损三档；首页榜单与推荐歌单带封面预加载。
- **影视**：豆瓣推荐与多线路片源搜索，使用 ExoPlayer 播放，倍速与全屏控制条集成在画面内。
- **无需登录**：本地工具直接可用，不依赖账号体系。

## 下载与安装

- **下载站**：<https://via-it-to-download.app.workbuddy.host/?sharecode=7UVTPGOSX7>（提供最新安装包下载）
- **GitHub Releases**：[Releases](https://github.com/qbclex/dafeiyu-toolbox/releases) 页面下载最新 APK 安装即可；本地构建产物位于 `dist/`。

```bash
adb install -r dist/dafeiyu-toolbox-1.9.6.apk
adb shell am start -n com.dafeiyu.toolbox/com.dafeiyu.toolsapp.MainActivity
```

应用 ID 为 `com.dafeiyu.toolbox`，代码包名为 `com.dafeiyu.toolsapp`。

## 本地构建

环境要求：JDK 21、Android SDK 37、Gradle 9.8.2（AGP 9.2.1，内置 Kotlin）。

```bash
cd android
./gradlew :app:assembleDebug
```

- `minSdk 26 / targetSdk 36 / compileSdk 37`
- 依赖版本见 `android/gradle/libs.versions.toml`，其余传递依赖以 constraints 固定。
- 2026-12-20 起工程目录由中文的桌面 `逆向3` 改名为纯 ASCII 的 `Desktop\dafeiyu_toolbox`，`android/` 可直接在本目录构建；原先为了绕开中文路径而复制出去的 `C:\tw_build2` 已移入 `tw_build2\`，jadx 反编译源码 `C:\yu94_src` 已移入 `yu94_src\`，旧的 `C:\tw_build` 已删除。`gradle.properties` 里的 `android.overridePathCheck=true` 保留（无害），如工程再被放到中文路径下时仍会遇到 AGP 资源编译问题。

构建类型：

| 类型 | 说明 |
| --- | --- |
| `debug` | 不裁剪资源与代码，便于调试 |
| `release` | 启用 R8 裁剪、混淆与资源压缩 |
| `showcase` | 演示用构建，预置肥鱼小屋门牌号，不对外发布 |

## 工程结构

```
android/app/src/main/java/com/dafeiyu/toolsapp/
├── MainActivity.kt               # 应用入口
├── navigation/                   # 路由注册表与导航宿主
├── ui/shell/                     # 主题、工作台、分类、设置与小屋外壳
├── ui/                           # 通用组件与占位页
└── feature/                      # 各工具模块
```

工具页面按分类组织在 `feature/` 下；新增工具时同步更新 `navigation/RouteRegistry.kt` 与 `navigation/AppNavHost.kt`。

## 测试说明

- 205 个工具入口均在 Android 模拟器上完成实际打开验证，无崩溃、无空白页、无无效内容。
- 发布构建已在 API 37 模拟器上完成冒烟测试。

## 素材与许可

- **代码**：MIT，见 [LICENSE](LICENSE)。
- **鲸鱼娘形象**：CC BY-NC-SA 4.0，仅限非商业使用。署名：角色形象 上善无形（原创 OC「溟月」）；DeepSeek 元素二创 ZipZipPipe；改进版修复 QYQCAMIAO。详见 [NOTICE](NOTICE.md)。
- **胖鲸形象**：由本项目基于公开形象生成并处理为透明底，仅用于本项目的非商业展示。

## 免责声明

本项目仅供技术学习与个人使用，不得用于商业用途。工具聚合的数据来自公开接口，使用时请遵守各平台服务条款与当地法律法规。
