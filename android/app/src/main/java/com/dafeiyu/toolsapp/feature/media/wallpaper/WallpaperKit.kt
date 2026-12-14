package com.dafeiyu.toolsapp.feature.media.wallpaper

/** 壁纸提取（l7c 证据）：当前桌面/锁屏壁纸读取并保存。 */
object WallpaperKit {
    const val TITLE_HOME = "提取桌面壁纸"
    const val TITLE_LOCK = "提取锁屏壁纸"
    const val LABEL_HOME = "桌面壁纸"
    const val LABEL_LOCK = "锁屏壁纸"
    const val PERMISSION = "需要存储权限才能将壁纸保存到 Download/大肥鱼 文件夹。"
    const val EMPTY = "当前设备未提供该壁纸"
    const val SAVE = "保存壁纸"
    const val DONE = "已保存到 Download/大肥鱼"

    fun title(lock: Boolean): String = if (lock) TITLE_LOCK else TITLE_HOME

    fun label(lock: Boolean): String = if (lock) LABEL_LOCK else LABEL_HOME

    fun fileName(lock: Boolean, stamp: Long): String =
        (if (lock) "锁屏壁纸_" else "桌面壁纸_") + stamp + ".jpg"
}
