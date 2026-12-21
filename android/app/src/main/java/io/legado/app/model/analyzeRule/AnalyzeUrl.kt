package io.legado.app.model.analyzeRule

import java.util.regex.Pattern

/** legado AnalyzeUrl 精简兼容层：图片 URL 参数正则。 */
class AnalyzeUrl {
    companion object {
        val paramPattern: Pattern = Pattern.compile("\\{([^{}]+)\\}")
    }
}
