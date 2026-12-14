package com.dafeiyu.toolsapp.feature.life.appmanager

data class InstalledApp(
    val label: String,
    val pkg: String,
    val system: Boolean,
    val version: String = "",
    val installedAt: Long = 0L,
)

object AppManagerKit {
    const val TITLE = "应用管理"
    const val SEARCH_HINT = "搜索应用名称或包名"
    const val USER_TAB = "用户应用"
    const val SYSTEM_TAB = "系统应用"
    const val SORT_LABEL = "排序方式"
    const val SORT_NAME = "按名称"
    const val SORT_TIME = "按安装时间"
    const val CANCEL_SEARCH = "取消搜索"
    const val CLEAR_SEARCH = "清空搜索内容"
    const val SEARCH_ACTION = "搜索应用"
    const val OPEN = "打开"
    const val APP_INFO = "应用信息"
    const val UNINSTALL = "卸载"
    const val SHARE = "分享"
    const val SYSTEM_DETAIL = "系统详情"
    const val EXPORT_APK = "提取安装包"
    const val EXPORT_ICON = "提取图标"
    const val EXPORT_PERMISSION = "导出APK或图标需要存储权限，用于将文件保存到 Download/大肥鱼 文件夹。"
    const val LIST_PERMISSION = "需要获取应用列表权限"
    const val ANDROID11_HINT =
        "Android 11 起，系统限制应用读取已安装列表。\n请前往系统设置 → 应用管理 → 大肥鱼工具箱 → 权限管理，开启「获取应用列表」权限。"
    const val APK_OK = "APK已导出"
    const val APK_FAIL = "导出APK失败"
    const val ICON_OK = "图标已导出"
    const val ICON_FAIL = "导出图标失败"
    const val NOT_FOUND = "APK文件不存在"
    const val OPEN_FAIL = "打开失败"
    const val SHARE_FAIL = "分享失败"

    fun installedText(app: InstalledApp): String =
        if (app.system) SYSTEM_TAB else USER_TAB

    fun filter(
        apps: List<InstalledApp>,
        showSystem: Boolean,
        query: String,
        sortByTime: Boolean,
    ): List<InstalledApp> {
        val q = query.trim()
        return apps
            .filter { showSystem || !it.system }
            .filter { q.isEmpty() || it.label.contains(q, true) || it.pkg.contains(q, true) }
            .sortedWith(if (sortByTime) compareByDescending { it.installedAt } else compareBy { it.label.lowercase() })
    }

    fun shareText(app: InstalledApp) =
        "应用：${app.label}\n包名：${app.pkg}${if (app.version.isBlank()) "" else "\n版本：${app.version}"}"

    fun apkFileName(app: InstalledApp) = "${app.label}_${app.version.ifBlank { "unknown" }}.apk"

    fun iconFileName(app: InstalledApp) = "${app.label}_icon.png"
}
