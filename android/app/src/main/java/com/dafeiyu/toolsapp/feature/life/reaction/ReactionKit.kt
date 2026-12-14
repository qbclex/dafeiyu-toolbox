package com.dafeiyu.toolsapp.feature.life.reaction

object ReactionKit {
    const val TITLE = "反应力测试"
    const val IDLE = "点击开始测试"
    const val WAIT = "等变绿再点！"
    const val GO = "点！"
    const val EARLY = "太早了！"
    const val TAP_HINT = "变绿后尽快点击大色块"
    const val WAIT_HINT = "绿色出现前不要点"
    const val EARLY_HINT = "现在点属于抢跑"
    const val GO_HINT = "就是现在"
    const val RETRY = "点击再测一轮"
    const val SUMMARY = "统计概括"
    const val NO_TESTS = "完成测试后显示"
    const val BEST = "最佳"
    const val AVG = "平均"
    const val WORST = "最差"
    const val FAKE_START_MS = 100L

    data class Rating(val label: String, val hint: String)

    fun rating(ms: Long): Rating = when {
        ms < 200 -> Rating("非人类", "你是闪电侠吗？！")
        ms < 250 -> Rating("飞快", "超神反应速度！")
        ms < 300 -> Rating("快", "非常不错的反应")
        ms < 400 -> Rating("正常", "普通人的水平")
        ms < 500 -> Rating("慢", "需要多加练习")
        else -> Rating("较慢", "建议多做反应训练")
    }

    fun fakeStart(ms: Long): String = "反应 ${ms}ms 过快，疑似抢跑"

    fun valid(ms: Long): Boolean = ms >= FAKE_START_MS

    fun average(times: List<Long>): Long = if (times.isEmpty()) 0L else times.sum() / times.size
}
