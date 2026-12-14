package com.dafeiyu.toolsapp.feature.system.cache

/**
 * 缓存分类与文案 —— 逐字来自屏实现 `m5d.b` 的字符串常量。
 */
enum class CacheKind(
    val key: String,
    val title: String,
    val desc: String,
) {
    APP("app_cache", "应用缓存", "应用临时文件与普通缓存（cacheDir）"),
    EXTERNAL("external_cache", "外部缓存", "外部存储中的应用缓存目录，可能为空"),
    CODE("code_cache", "代码缓存", "运行时代码与编译缓存（codeCacheDir）"),
    NO_BACKUP_TEMP("no_backup_temp", "无备份临时缓存", "仅清理 noBackup 中名称像 cache/tmp 的子目录，避免误删持久数据"),
    WEBVIEW("webview", "网页缓存", "清理 WebView 页面缓存与网页存储，不清理 Cookie/登录状态"),
    COIL("coil_image", "图片缓存", "Coil 图片内存缓存与磁盘缓存"),
    RADIO("radio_catalog", "广播目录缓存", "已下载的电台列表，清理后下次进入广播会重新拉取"),
}

object CacheCopy {
    const val CLEAR_ALL_TITLE = "清理全部缓存？"
    const val CLEAR_ALL_BODY =
        "将清理应用缓存、外部缓存、代码缓存、网页缓存与图片缓存等。" +
            "不会删除下载文件、用户文档、数据库、登录 Cookie 或业务离线数据。"
    const val CLEAR_ALL_CONFIRM = "清理全部"
    const val CANCEL = "取消"

    const val WEBVIEW_BODY =
        "将清理网页缓存与网页存储（localStorage 等），不会清理 Cookie 与账号登录状态。"
    const val CLEAR_ONE_CONFIRM = "确认清理"

    fun oneTitle(title: String): String = "清理「$title」？"
}
