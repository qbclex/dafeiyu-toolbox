package com.dafeiyu.toolsapp.feature.life.kinship

/**
 * 亲戚称谓 —— 证据：`jz5` 的称谓/别名表（祖父→爷爷、外祖父→外公/姥爷、
 * 交互与反查为按行业惯例补齐（见报告推断项）。
 */
object KinshipKit {
    const val TITLE = "亲戚称谓"
    const val SELF = "自己"
    const val BACK = "退一格"
    const val CLEAR = "清空"
    const val COPY = "复制"
    const val EMPTY_CHAIN = "请先选择关系"
    const val UNKNOWN = "关系较远，暂未收录"
    const val REVERSE = "反查称谓"
    const val REVERSE_HINT = "输入称呼，查关系链"
    const val NO_MATCH = "未找到对应关系"
    const val STEP_HINT = "逐级添加关系，得到完整称呼"

    val STEPS = listOf(
        "父" to "父亲", "母" to "母亲", "夫" to "丈夫", "妻" to "妻子",
        "子" to "儿子", "女" to "女儿", "兄" to "哥哥", "弟" to "弟弟",
        "姐" to "姐姐", "妹" to "妹妹",
    )

    data class Entry(val chain: List<String>, val name: String, val aliases: List<String> = emptyList()) {
        val chainText: String get() = (listOf(SELF) + chain).joinToString(" → ")
    }

    data class Result(val name: String, val aliases: List<String>, val chainText: String)

    private val ancestors = listOf("父", "祖父", "曾祖父", "高祖父", "天祖父", "烈祖父", "太祖父", "远祖父", "鼻祖父")
    private val ancestress = listOf("母", "祖母", "曾祖母", "高祖母", "天祖母", "烈祖母", "太祖母", "远祖母", "鼻祖母")
    private val descendants = listOf("子", "孙", "曾孙", "玄孙", "来孙", "晜孙", "仍孙", "云孙", "耳孙")

    private fun e(chain: String, name: String, vararg aliases: String) =
        Entry(chain.split(">"), name, aliases.toList())

    val entries: List<Entry> = listOf(
        e("父", "父亲", "爹", "爸爸"),
        e("母", "母亲", "娘", "妈妈"),
        e("夫", "丈夫", "老公", "先生", "爱人"),
        e("妻", "妻子", "老婆", "太太", "爱人"),
        e("子", "儿子"),
        e("女", "女儿"),
        e("兄", "哥哥", "兄长"),
        e("弟", "弟弟"),
        e("姐", "姐姐"),
        e("妹", "妹妹"),
        e("父>父", "爷爷"),
        e("父>母", "奶奶"),
        e("母>父", "外公", "姥爷"),
        e("母>母", "外婆", "姥姥"),
        e("父>兄", "伯父", "伯伯", "大伯", "大爷"),
        e("父>弟", "叔父", "叔叔"),
        e("父>姐", "姑母", "姑姑", "姑妈"),
        e("父>妹", "姑母", "姑姑", "姑妈"),
        e("母>兄", "舅父", "舅舅"),
        e("母>弟", "舅父", "舅舅"),
        e("母>姐", "姨母", "姨妈", "阿姨"),
        e("母>妹", "姨母", "姨妈", "阿姨"),
        e("父>子", "兄弟"),
        e("母>子", "兄弟"),
        e("父>女", "姐妹"),
        e("母>女", "姐妹"),
        e("兄>子", "侄子", "侄儿"),
        e("弟>子", "侄子", "侄儿"),
        e("姐>子", "外甥", "甥"),
        e("妹>子", "外甥", "甥"),
        e("兄>女", "侄女"),
        e("弟>女", "侄女"),
        e("姐>女", "外甥女"),
        e("妹>女", "外甥女"),
        e("子>子", "孙子"),
        e("子>女", "孙女"),
        e("女>子", "外孙", "外孙子"),
        e("女>女", "外孙女"),
        e("兄>妻", "嫂子", "嫂嫂"),
        e("弟>妻", "弟媳", "弟妹", "弟媳妇"),
        e("姐>夫", "姐夫"),
        e("妹>夫", "妹夫"),
        e("子>妻", "儿媳", "儿媳妇"),
        e("女>夫", "女婿", "姑爷", "半子"),
        e("夫>父", "公公", "家公", "老公公"),
        e("夫>母", "婆婆", "家婆", "老婆婆"),
        e("妻>父", "岳父", "丈人", "老丈人", "岳丈"),
        e("妻>母", "岳母", "丈母娘"),
        e("夫>兄", "大伯子", "大伯哥"),
        e("夫>弟", "小叔子"),
        e("夫>姐", "大姑子", "姑姐"),
        e("夫>妹", "小姑子", "姑妹"),
        e("妻>兄", "内兄", "大舅子", "大舅哥"),
        e("妻>弟", "内弟", "小舅子", "内舅"),
        e("妻>姐", "姨姐", "大姨子"),
        e("妻>妹", "姨妹", "小姨子"),
        e("夫>兄>妻", "妯娌"),
        e("夫>弟>妻", "妯娌"),
        e("妻>姐>夫", "连襟", "襟兄弟", "一担挑"),
        e("妻>妹>夫", "连襟", "襟兄弟", "一担挑"),
        e("父>兄>子", "堂兄弟", "堂哥", "堂弟"),
        e("父>弟>子", "堂兄弟", "堂哥", "堂弟"),
        e("父>兄>女", "堂姐妹", "堂姐", "堂妹"),
        e("父>弟>女", "堂姐妹", "堂姐", "堂妹"),
        e("父>姐>子", "表兄弟", "表哥", "表弟"),
        e("父>妹>子", "表兄弟", "表哥", "表弟"),
        e("母>兄>子", "表兄弟", "表哥", "表弟"),
        e("母>弟>子", "表兄弟", "表哥", "表弟"),
        e("母>姐>子", "表兄弟", "表哥", "表弟"),
        e("母>妹>子", "表兄弟", "表哥", "表弟"),
        e("父>姐>女", "表姐妹", "表姐", "表妹"),
        e("母>姐>女", "表姐妹", "表姐", "表妹"),
        e("兄>子>子", "侄孙"),
        e("兄>子>女", "侄孙女"),
        e("姐>子>子", "甥孙"),
        e("姐>子>女", "甥孙女"),
        e("子>子>子", "曾孙"),
        e("子>子>女", "曾孙女"),
        e("女>子>子", "外曾孙"),
        e("女>子>女", "外曾孙女"),
        e("父>父>父", "曾祖父", "太爷爷", "老爷爷"),
        e("父>父>母", "曾祖母", "太奶奶", "老奶奶"),
        e("母>父>父", "外曾祖父", "太外公"),
        e("母>母>母", "外曾祖母", "太外婆"),
        e("父>兄>妻", "伯母", "大妈", "大娘"),
        e("父>弟>妻", "婶母", "婶婶", "婶子"),
        e("母>兄>妻", "舅母", "舅妈"),
        e("母>姐>夫", "姨父", "姨丈", "姨夫"),
        e("母>妹>夫", "姨父", "姨丈", "姨夫"),
        e("父>姐>夫", "姑父", "姑丈", "姑夫"),
        e("父>妹>夫", "姑父", "姑丈", "姑夫"),
    )

    private val lookup: Map<String, Entry> = entries.associateBy { it.chain.joinToString(">") }

    /** 纯直系祖先/后代的通用命名（超出词表深度时）。 */
    private fun lineal(chain: List<String>): String? {
        if (chain.all { it == "父" || it == "母" }) {
            val d = chain.size
            if (d > ancestors.size) return null
            val maternal = chain.take(d - 1).any { it == "母" }
            val name = if (d == 1) { if (chain[0] == "父") "父" else "母" }
            else {
                val base = if (chain.last() == "父") ancestors[d - 1] else ancestress[d - 1]
                if (maternal) "外$base" else base
            }
            return if (d == 1) { if (chain[0] == "父") "父亲" else "母亲" } else name
        }
        if (chain.all { it == "子" || it == "女" }) {
            val d = chain.size
            if (d > descendants.size) return null
            if (d == 1) return if (chain[0] == "子") "儿子" else "女儿"
            val maternal = chain.take(d - 1).any { it == "女" }
            val base = descendants[d - 1]
            if (chain.last() == "女") {
                if (d == 2) return if (maternal) "外孙女" else "孙女"
                return if (maternal) "外$base" + "女" else base + "女"
            }
            if (d == 2) return if (maternal) "外孙" else "孙子"
            return if (maternal) "外$base" else base
        }
        return null
    }

    fun chainLabel(chain: List<String>): String = (listOf(SELF) + chain).joinToString(" → ")

    fun resolve(chain: List<String>): Result? {
        if (chain.isEmpty()) return null
        val key = chain.joinToString(">")
        val hit = lookup[key]
        if (hit != null) return Result(hit.name, hit.aliases, chainLabel(chain))
        val name = lineal(chain) ?: return null
        return Result(name, emptyList(), chainLabel(chain))
    }

    data class Match(val chain: List<String>, val name: String)

    /** 反查：按称呼（含别名）找关系链。 */
    fun reverse(query: String): List<Match> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<Match>()
        for (en in entries) {
            if (en.name == q || en.aliases.contains(q)) out += Match(en.chain, en.name)
        }
        return out
    }
}
