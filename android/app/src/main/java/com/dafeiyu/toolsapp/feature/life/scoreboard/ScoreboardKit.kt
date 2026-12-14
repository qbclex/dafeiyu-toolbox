package com.dafeiyu.toolsapp.feature.life.scoreboard

object ScoreboardKit {
    const val TITLE = "计分牌"
    const val EDIT_NAME = "编辑队名"
    const val NAME_LABEL = "队伍名称"
    const val INPUT_SCORE = "输入分数"
    const val SCORE_LABEL = "分数"
    const val RANGE = "范围：0–2147483647，不支持负数"
    const val RESET_TITLE = "重置计分牌？"
    const val RESET_TEXT = "将恢复为队伍 A、队伍 B，所有分数归零。"
    const val HINT = "点击队名修改名称，点击分数直接输入"
    const val MODE_TITLE = "计分方式"
    const val MODE_TEXT = "使用加减按钮快速计分；点击中间分数可直接输入。比分最低为 0，至少保留两支队伍。"
    const val MAX_TEAMS = 8
    const val MIN_TEAMS = 2

    val defaultTeams = listOf("队伍 A", "队伍 B")

    fun clamp(score: Long): Long = score.coerceIn(0L, Int.MAX_VALUE.toLong())

    fun scoreText(score: Long): String = clamp(score).toString()
}
