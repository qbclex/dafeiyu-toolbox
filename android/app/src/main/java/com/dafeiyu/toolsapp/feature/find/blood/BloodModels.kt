package com.dafeiyu.toolsapp.feature.find.blood

/**
 * 血型遗传查询 —— `pd7.e` 屏，筛选项「父亲血型 / 母亲血型」来自 `zv0`，
 * 说明文案「根据孟德尔遗传定律…」来自 `x72`。
 * 计算按 ABO 基因型等权枚举：A={AA,AO}、B={BB,BO}、AB={AB}、O={OO}。
 */

enum class BloodType(val label: String, val genotypes: List<String>) {
    A("A型", listOf("AA", "AO")),
    B("B型", listOf("BB", "BO")),
    AB("AB型", listOf("AB")),
    O("O型", listOf("OO")),
}

data class OffspringChance(val type: BloodType, val percent: Double)

object BloodKit {
    const val TITLE = "血型遗传查询"
    const val FATHER = "父亲血型"
    const val MOTHER = "母亲血型"
    const val RESULT_EMPTY = "选择父母血型后\n在此查看后代血型概率"
    const val EXPLAIN_TITLE = "血型遗传规律"
    const val EXPLAIN = "根据孟德尔遗传定律，通过父母的 ABO 血型可以推算出后代可能的血型及其概率。每个人的血型由从父母各继承的一个基因决定。"
    const val NOTE = "概率按基因型等权估算，仅供科普参考，不能替代医学检测。"

    fun chance(father: BloodType, mother: BloodType): List<OffspringChance> {
        val counts = mutableMapOf<BloodType, Int>()
        var total = 0
        for (fg in father.genotypes) {
            for (mg in mother.genotypes) {
                // 后代从父母各取一个等位基因
                for (f in fg) {
                    for (m in mg) {
                        val type = when {
                            f == m -> when (f) {
                                'A' -> BloodType.A
                                'B' -> BloodType.B
                                else -> BloodType.O
                            }
                            f == 'O' -> if (m == 'A') BloodType.A else BloodType.B
                            m == 'O' -> if (f == 'A') BloodType.A else BloodType.B
                            else -> BloodType.AB
                        }
                        counts[type] = (counts[type] ?: 0) + 1
                        total++
                    }
                }
            }
        }
        if (total == 0) return emptyList()
        return BloodType.entries.mapNotNull { type ->
            val count = counts[type] ?: return@mapNotNull null
            OffspringChance(type, count * 100.0 / total)
        }.sortedByDescending { it.percent }
    }

    fun percentText(percent: Double): String =
        if (percent % 1.0 == 0.0) "%.0f%%".format(percent) else "%.2f%%".format(percent)

    fun impossible(father: BloodType, mother: BloodType, child: BloodType): Boolean =
        chance(father, mother).none { it.type == child }

    fun summary(chances: List<OffspringChance>): String =
        chances.joinToString("、") { "${it.type.label} ${percentText(it.percent)}" }
}
