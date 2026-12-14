package com.dafeiyu.toolsapp.feature.tools.media

/**
 *
 *   `u9d.a` 位置表（9 项，按数组下标即九宫格顺序）
 *   `u9d.b` 防盗文案表（4 项）
 *   `u9d.c` 时间印章格式表（4 项，`kc8` = Pair<String, String>）
 *
 * 所以列表实际顺序是「实名认证 → 内部资料 → 仅限办理业务 → 版权」，
 * 而不是源码里常量出现的行文顺序。这里按最终数组顺序还原。
 */
object WatermarkPresets {

    /** 与 `u9d.a` 的 9 个元素一一对应：左上、上、右上、左、中、右、左下、下、右下 */
    val positions: List<String> = listOf(
        "左上", "上", "右上",
        "左", "中", "右",
        "左下", "下", "右下",
    )

    /** 与 `u9d.b` 一致（已按最终数组顺序排列） */
    val tiledTexts: List<String> = listOf(
        "仅供实名认证使用",
        "内部资料 严禁外传",
        "仅限办理业务使用 他用无效",
        "© 大肥鱼工具箱",
    )

    /** 时间印章：格式串 -> 展示名，与 `u9d.c` 的 4 个 `Pair` 一致 */
    val timeStampFormats: List<TimeStampFormat> = listOf(
        TimeStampFormat("yyyy-MM-dd HH:mm", "标准日期时间"),
        TimeStampFormat("yyyy.MM.dd", "胶片相机日期"),
        TimeStampFormat("yyyy年MM月dd日 HH:mm", "中文日期时间"),
        TimeStampFormat("yyyy/MM/dd HH:mm:ss", "精确到秒"),
    )

    data class TimeStampFormat(val pattern: String, val label: String)
}
