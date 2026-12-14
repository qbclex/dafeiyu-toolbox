package com.dafeiyu.toolsapp.feature.tools.generate.wordsearch

import kotlin.random.Random

/**
 * 藏词游戏 —— `i69`/`f69`：自定义词表藏入方阵，横/竖/斜、可倒序，答案图可切换。
 * 校验文案与 12–20 格、1–20 词、每词 1–12 字符的规则均取自原文。
 */
object WordSearchKit {
    data class Placement(val word: String, val cells: IntArray)
    data class Puzzle(
        val n: Int,
        val grid: CharArray,
        val placements: List<Placement>,
        val unplaced: List<String>,
        val answer: BooleanArray,
    )
    data class ParseResult(val words: List<String>, val errors: List<String>)

    const val TITLE = "藏词游戏"
    const val WORDS = "词表（每行一个）"
    const val GRID = "藏词网格边长"
    const val ANSWER = "答案"
    const val SEED = "种子"
    const val EMPTY = "请每行输入一个词语"
    const val EXPORT = "导出图片"
    const val NOTE = "横向、纵向和斜向均可能出现，也可能倒序。仅“已放入”清单是本题目标；填充字母可能碰巧组成其他词。"

    private const val POOL = "的一是在不了有和人这中大为上个国我以要他时来用们到作地于出就分对成会可主发年动同工也能下过子说产种面而方后多定行学法所民得经十三之进着等部度家电力里如水化高自二理起小物现实加量都两体制机当使点从业本去把性好应开它合还因由其些然前外天政四日那社义事平形相全表间样与关各重新线内数正心反你明看原又么利比或但质气第向道命此变条只没结解问意建月公无系军很情者最立代想已通并提直题党程展五果料象员革位入常文总次品式活设及管特件长求老头基资边流路级少图山统接知较将组见计别她手角期根论运农指几九区强放决西被干做必战先回则任取据处队南给色光门即保治北造百规热领七海口东导器压志世金增争济阶油思术极交受联什认六共权收证改清己美再采转更单风切打白教速花带安场身车例真务具万每目至达走积示议声报斗完类八离华名确才科张信马节话米整空元况今集温传土许步群广石记需段研界拉林律叫且究观越织装影算低持音众书布复容儿须际商非验连断深难近矿千周委素技备半办青省列习响约支般史感劳便团往酸历市克何除消构府称太准精值号率族维划选标写存候毛亲快效斯院查江型眼王按格养易置派层片始却专状育厂京识适属圆包火住调满县局照参红细引听该铁价严龙飞ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

    private val directions = arrayOf(
        intArrayOf(1, 0), intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(1, -1),
        intArrayOf(-1, 0), intArrayOf(0, -1), intArrayOf(-1, -1), intArrayOf(-1, 1),
    )

    fun parse(text: String): ParseResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val errors = ArrayList<String>()
        if (lines.isEmpty()) errors += EMPTY
        if (lines.size > 20) errors += "最多输入 20 行词语，请删除多余行"
        val words = ArrayList<String>()
        lines.take(20).forEachIndexed { index, line ->
            val no = index + 1
            when {
                line.length > 12 -> errors += "第 $no 行超过 12 个字符，请缩短"
                !line.all { it.isLetterOrDigit() } -> errors += "第 $no 行仅支持汉字、字母和数字，不含空格或标点"
                else -> words += line
            }
        }
        if (words.isEmpty() && lines.isNotEmpty()) errors += "词语数量须为 1–20"
        return ParseResult(words, errors)
    }

    fun generate(words: List<String>, n: Int, seed: Long): Puzzle {
        val size = n.coerceIn(12, 20)
        val rnd = Random(seed)
        val grid = CharArray(size * size) { ' ' }
        val placements = ArrayList<Placement>()
        val unplaced = ArrayList<String>()
        for (word in words.take(20)) {
            if (word.length !in 1..12 || size < word.length) {
                unplaced += word
                continue
            }
            var placed = false
            repeat(600) {
                if (placed) return@repeat
                val dir = directions[rnd.nextInt(directions.size)]
                val reversed = rnd.nextBoolean()
                val chars = if (reversed) word.reversed().toCharArray() else word.toCharArray()
                val x0 = rnd.nextInt(size)
                val y0 = rnd.nextInt(size)
                val endX = x0 + dir[0] * (chars.size - 1)
                val endY = y0 + dir[1] * (chars.size - 1)
                if (endX !in 0 until size || endY !in 0 until size) return@repeat
                val cells = IntArray(chars.size)
                for (i in chars.indices) {
                    val x = x0 + dir[0] * i
                    val y = y0 + dir[1] * i
                    val index = y * size + x
                    val existing = grid[index]
                    if (existing != ' ' && existing != chars[i]) return@repeat
                    cells[i] = index
                }
                for (i in chars.indices) grid[cells[i]] = chars[i]
                placements += Placement(word, cells)
                placed = true
            }
            if (!placed) unplaced += word
        }
        for (i in grid.indices) if (grid[i] == ' ') grid[i] = POOL[rnd.nextInt(POOL.length)]
        val answer = BooleanArray(size * size)
        for (placement in placements) for (cell in placement.cells) answer[cell] = true
        return Puzzle(size, grid, placements, unplaced, answer)
    }

    fun promptText(count: Int): String = "寻找以下 $count 个词（横 / 竖 / 斜，可倒序）："

    fun placedText(puzzle: Puzzle): String = when {
        puzzle.unplaced.isEmpty() -> "所有输入词语均已放入。"
        else -> "未放入 ${puzzle.unplaced.size} 个（不计入目标）：${puzzle.unplaced.joinToString("、")}"
    }
}
