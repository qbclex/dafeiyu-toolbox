package com.dafeiyu.toolsapp.feature.debug

/**
 * 调试组（qj1 证据：轮播 3/4/6 秒；rm6 证据：图标导出“全部”；
 * 其余页面为 MD3E 组件与状态演示，标题取自 features 清单）。
 */
object DebugKit {
    const val COMPONENT_TITLE = "组件库"
    const val CAROUSEL_TITLE = "轮播组件"
    const val VIDEO_TITLE = "视频测试"
    const val VERTICAL_TAB_TITLE = "纵列选项卡"
    const val SNAP_TITLE = "Snap-Scaffold 演示"
    const val LOTTIE_TITLE = "状态动画实验室"
    const val ICON_TITLE = "图标导出"

    val CAROUSEL_INTERVALS = listOf(3, 4, 6)
    val ICON_NAMES = listOf(
        "Filled.Home", "Filled.Search", "Filled.Settings", "Filled.Favorite",
        "Filled.Person", "Filled.Star", "Filled.Download", "Filled.Share",
        "Outlined.Home", "Outlined.Search", "Outlined.Settings", "Outlined.Favorite",
        "AutoMirrored.Filled.Article", "Filled.Wallpaper", "Filled.MusicNote", "Filled.Photo",
    )
    val STATES = listOf("加载", "空态", "错误")

    fun intervalLabel(seconds: Int): String = "${seconds}秒"
}
