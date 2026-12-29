# 大肥鱼工具箱 1.12.11 更新说明

这版修复真机回归时发现的三个问题：直播工具滚动闪退、订阅源一键导入进错面板、订阅源列表页一渲染就崩溃。

## 直播：修复滚动时闪退
- 原因：部分内置直播源列表里存在重复播放地址，`LazyColumn` 用 URL 作为 key 发生冲突，抛出 `Key "live_..." was already used` 异常导致整个 App 闪退。
- 修复：加载内置源时按 URL 去重；列表项 key 加入下标保证唯一；「我的频道」列表同样加上下标兜底。

## 小说：修复一键导入订阅源进错面板
- 原因：`NovelImportActivity` 已正确识别为订阅源，但转发给 `MainActivity` 时只传了 `src`、没传类型，`MainActivity` 一律按书源交给书源管理面板，导致 `legado://import/rssSource` 打开的是「书源管理」而不是「订阅源」。
- 修复：转发时透传 `novel_import_kind`（`rss` / `book`），`MainActivity` 按类型分发到订阅源或书源面板。

## 小说：修复订阅源列表/文章列表进入即崩溃
- 原因：订阅源页内部使用 `LazyColumn`，外层 `SettingsPage` 又套了 `verticalScroll`，形成无限高度约束，导入订阅源后一渲染列表就抛 `Vertically scrollable component was measured with an infinity maximum height constraints`；文章列表页同样存在该问题。
- 修复：订阅源列表页、文章列表页关闭 `SettingsPage` 的外层滚动，由 `LazyColumn` 占满剩余高度；文章项 key 加入下标兜底重复链接。

## 真机实测（荣耀 AAK-AN00）
- 直播：进入后自动并行加载 18 个内置源，滚动浏览内置分组（CCTV / CGTN 等频道）不再崩溃。
- 订阅源：`legado://import/rssSource?src=...` 一键导入直达「订阅源」页并自动导入，显示「更新 1 个，共 1 个订阅源」；点开测试订阅源（少数派 RSS）正确载入文章列表（6+ 篇），文章详情页正常显示无内容规则提示与「原网页」入口。
- 回归（1.12.10 基础，顺便确认）：歌单广场「收藏量 100w+ 韩语热歌合集」载入 40 首韩语歌，「古风戏腔」歌单载入 40 首古风歌，内容与标题相符。
- 全程 crash buffer 为空。

## 安装包
- 版本号：1.12.11（versionCode 63）
- 文件：`dafeiyu-toolbox-1.12.11.apk`
- 大小：27,146,351 字节（约 25.9 MB）
- SHA-256：`70f4d5408d96ee4c708936a07249990e7e310781074ff60af10d6f6f5d127af4`
- 签名：`Dafeiyu Toolbox`（CN=Dafeiyu Toolbox, O=Dafeiyu, L=Zhengzhou）
- 安装包由 `release` 签名构建；与旧版非同签名时需先卸载再安装，卸载前注意备份。
