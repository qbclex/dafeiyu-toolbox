package com.dafeiyu.toolsapp.feature.tools.generate.codecard

/**
 * 代码画报 —— `vv1`：Mac 窗口头 + 多色语法高亮 + 6 套极客主题。
 */
object CodeCardKit {
    enum class Kind { PLAIN, KEYWORD, STRING, NUMBER, COMMENT, TYPE }

    data class Token(val text: String, val kind: Kind)

    data class Theme(
        val name: String,
        val bg: Int,
        val fg: Int,
        val keyword: Int,
        val string: Int,
        val number: Int,
        val comment: Int,
        val type: Int,
        val accent: Int,
    )

    const val TITLE = "代码画报"
    const val CODE = "代码内容"
    const val FILE_NAME = "文件名"
    const val THEME = "主题"
    const val EXPORT = "导出代码卡片图片"

    val themes: List<Theme> = listOf(
        Theme("Dracula 暗夜", 0xFF1E1F29.toInt(), 0xFFF8F8F2.toInt(), 0xFFFF79C6.toInt(), 0xFFF1FA8C.toInt(),
            0xFFBD93F9.toInt(), 0xFF6272A4.toInt(), 0xFF8BE9FD.toInt(), 0xFF50FA7B.toInt()),
        Theme("One Dark 极客", 0xFF282C34.toInt(), 0xFFABB2BF.toInt(), 0xFFC678DD.toInt(), 0xFF98C379.toInt(),
            0xFFD19A66.toInt(), 0xFF5C6370.toInt(), 0xFF61AFEF.toInt(), 0xFFE5C07B.toInt()),
        Theme("Monokai 霓虹", 0xFF272822.toInt(), 0xFFF8F8F2.toInt(), 0xFFF92672.toInt(), 0xFFE6DB74.toInt(),
            0xFFAE81FF.toInt(), 0xFF75715E.toInt(), 0xFF66D9EF.toInt(), 0xFFA6E22E.toInt()),
        Theme("Nord 极地冰蓝", 0xFF2E3440.toInt(), 0xFFD8DEE9.toInt(), 0xFF81A1C1.toInt(), 0xFFA3BE8C.toInt(),
            0xFFB48EAD.toInt(), 0xFF616E88.toInt(), 0xFF88C0D0.toInt(), 0xFFEBCB8B.toInt()),
        Theme("赛博黑金", 0xFF141414.toInt(), 0xFFEDE3C8.toInt(), 0xFFD4AF37.toInt(), 0xFFB8A46B.toInt(),
            0xFFF5E6A8.toInt(), 0xFF6E6552.toInt(), 0xFFC9A227.toInt(), 0xFFFFD966.toInt()),
        Theme("GitHub 浅色", 0xFFFFFFFF.toInt(), 0xFF24292F.toInt(), 0xFFCF222E.toInt(), 0xFF0A3069.toInt(),
            0xFF0550AE.toInt(), 0xFF6E7781.toInt(), 0xFF8250DF.toInt(), 0xFF1A7F37.toInt()),
    )

    private val keywords = setOf(
        "fun", "val", "var", "class", "interface", "object", "data", "enum", "const", "companion",
        "if", "else", "when", "for", "while", "do", "return", "break", "continue", "in", "is", "as",
        "null", "true", "false", "this", "super", "try", "catch", "finally", "throw", "import", "package",
        "private", "public", "internal", "protected", "override", "open", "abstract", "suspend", "inline",
        "def", "elif", "lambda", "from", "async", "await", "yield", "with", "pass", "raise", "except",
        "global", "None", "True", "False", "new", "static", "final", "void", "int", "float", "double",
        "boolean", "char", "long", "short", "String", "print", "println",
    )

    private val types = setOf(
        "Int", "Long", "Float", "Double", "Boolean", "Char", "String", "List", "Map", "Set", "Pair", "Triple",
        "Array", "Unit", "Any", "Nothing", "Byte", "Short", "Optional", "Exception", "Throwable",
    )

    fun tokenizeLine(line: String): List<Token> {
        val tokens = ArrayList<Token>()
        var i = 0
        val n = line.length
        while (i < n) {
            val c = line[i]
            when {
                c == '#' && (i == 0 || line[i - 1] == ' ') && line.startsWith("#!/", i).not() -> {
                    tokens += Token(line.substring(i), Kind.COMMENT)
                    return tokens
                }
                line.startsWith("//", i) -> {
                    tokens += Token(line.substring(i), Kind.COMMENT)
                    return tokens
                }
                c == '"' || c == '\'' || c == '`' -> {
                    var j = i + 1
                    while (j < n && line[j] != c) {
                        if (line[j] == '\\') j++
                        j++
                    }
                    val end = (j + 1).coerceAtMost(n)
                    tokens += Token(line.substring(i, end), Kind.STRING)
                    i = end
                }
                c.isDigit() -> {
                    var j = i
                    while (j < n && (line[j].isLetterOrDigit() || line[j] == '.' || line[j] == '_')) j++
                    tokens += Token(line.substring(i, j), Kind.NUMBER)
                    i = j
                }
                c.isLetter() || c == '_' -> {
                    var j = i
                    while (j < n && (line[j].isLetterOrDigit() || line[j] == '_')) j++
                    val word = line.substring(i, j)
                    val kind = when {
                        word in keywords -> Kind.KEYWORD
                        word in types -> Kind.TYPE
                        j < n && line[j] == '(' -> Kind.PLAIN
                        else -> Kind.PLAIN
                    }
                    tokens += Token(word, kind)
                    i = j
                }
                else -> {
                    var j = i
                    while (j < n && !line[j].isLetterOrDigit() && line[j] != '_' && line[j] != '"' &&
                        line[j] != '\'' && line[j] != '`' && line[j] != '#' && !line.startsWith("//", j)
                    ) j++
                    tokens += Token(line.substring(i, j), Kind.PLAIN)
                    i = j
                }
            }
        }
        return tokens
    }

    fun tokenize(code: String): List<List<Token>> = code.lines().map { tokenizeLine(it) }

    fun colorFor(theme: Theme, kind: Kind): Int = when (kind) {
        Kind.KEYWORD -> theme.keyword
        Kind.STRING -> theme.string
        Kind.NUMBER -> theme.number
        Kind.COMMENT -> theme.comment
        Kind.TYPE -> theme.type
        Kind.PLAIN -> theme.fg
    }

    fun defaultCode(): String = """
        fun main() {
            val greeting = "Hello, 大肥鱼"
            val tools = listOf("image", "code", "text")
            // 离线创作，随时导出
            tools.forEach { name ->
                println("${'$'}name: ${'$'}greeting")
            }
        }
    """.trimIndent()
}
