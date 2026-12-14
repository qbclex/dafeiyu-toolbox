package com.dafeiyu.toolsapp.feature.life.mbti

/** MBTI 简化人格偏好测验：选项 0–3 依次计 +2/+1/−1/−2（第一极方向）。 */
object MbtiKit {
    const val TITLE = "MBTI测试"
    const val DISCLAIMER = "简化人格偏好测验，仅供自我探索。不是官方 MBTI 量表或心理诊断；倾向没有优劣，百分比不代表准确率。"
    const val DRAFT_KEPT = "返回会保留已保存的答案"
    const val NOT_FOUND = "未找到该人格类型。"
    const val BROWSE_ALL = "浏览全部16型人格"
    const val RESTART = "重新测试"
    const val SHARE_PREFIX = "本次作答："
    const val SHARE_TITLE = "分享人格偏好"

    private val weights = intArrayOf(2, 1, -1, -2)

    private val LETTERS = mapOf(
        "EI" to ("E" to "I"),
        "SN" to ("S" to "N"),
        "TF" to ("T" to "F"),
        "JP" to ("J" to "P"),
    )

    data class Result(
        val type: String,
        val scores: Map<String, Int>,
        val percents: Map<String, Int>,
        val answered: Int,
    )

    fun score(answers: IntArray): Result {
        val scores = LinkedHashMap<String, Int>()
        val counts = LinkedHashMap<String, Int>()
        for ((index, q) in MbtiBank.questions.withIndex()) {
            if (index >= answers.size || answers[index] < 0) continue
            scores[q.dim] = (scores[q.dim] ?: 0) + weights[answers[index].coerceIn(0, 3)]
            counts[q.dim] = (counts[q.dim] ?: 0) + 2
        }
        val type = buildString {
            for ((dim, _) in MbtiBank.dimensions) {
                val sum = scores[dim] ?: 0
                val (first, second) = LETTERS.getValue(dim)
                append(if (sum >= 0) first else second)
            }
        }
        val percents = LinkedHashMap<String, Int>()
        for ((dim, poles) in MbtiBank.dimensions) {
            val max = counts[dim]?.coerceAtLeast(1) ?: 1
            val sum = scores[dim] ?: 0
            percents[dim] = ((sum + max) * 100 / (2 * max)).coerceIn(0, 100)
        }
        return Result(type, scores, percents, answers.count { it >= 0 })
    }

    fun profile(type: String): MbtiBank.Profile? = MbtiBank.profiles[type]
}
