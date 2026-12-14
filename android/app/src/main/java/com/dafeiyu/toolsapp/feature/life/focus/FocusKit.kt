package com.dafeiyu.toolsapp.feature.life.focus

/** 专注力训练：先记住红色目标球，再在蓝色运动中追忆点选。 */
object FocusKit {
    const val TITLE = "专注力训练"
    const val HOW = "1. 设定总球数与目标球数，开始后目标球亮红色 2 秒，请记住它们的位置；\n" +
        "2. 随后全部变蓝并无规则运动、互相碰撞反弹；\n" +
        "3. 运动结束后凭记忆点出原来的目标球；\n" +
        "4. 选得越准，专注力越强。最佳纪录会保留在本页。"
    const val BALLS = "总球数"
    const val TARGETS = "目标球数"
    const val START = "开始训练"
    const val MEMORIZE = "记住红色目标球"
    const val MOVING = "球在移动，准备凭记忆点击"
    const val PICK = "点出刚才的红色目标球"
    const val PERFECT = "全中！专注力满分"
    const val BEST = "最佳纪录"
    const val AGAIN = "再来一次"
    const val CONFIRM = "确认选择"

    const val MIN_BALLS = 6
    const val MAX_BALLS = 24
    const val MIN_TARGETS = 2

    fun hitText(hits: Int, targets: Int): String =
        if (hits == targets) PERFECT else "命中 $hits / $targets"

    fun clampBalls(value: Int): Int = value.coerceIn(MIN_BALLS, MAX_BALLS)
    fun clampTargets(value: Int, balls: Int): Int =
        value.coerceIn(MIN_TARGETS, (balls - 1).coerceAtLeast(MIN_TARGETS))
}
