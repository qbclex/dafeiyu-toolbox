package io.legado.app.data.entities

/** legado ReplaceRule 精简兼容层。 */
data class ReplaceRule(
    var id: Long = System.currentTimeMillis(),
    var name: String = "",
    var group: String? = null,
    var pattern: String = "",
    var replacement: String = "",
    var scope: String? = null,
    var scopeTitle: Boolean = false,
    var scopeSource: Boolean = false,
    var scopeContent: Boolean = true,
    var excludeScope: String? = null,
    var isEnabled: Boolean = true,
    var isRegex: Boolean = true,
    var timeoutMillisecond: Long = 3000L,
    var order: Int = Int.MIN_VALUE,
    var previewText: String? = null,
) {
    val regex: Regex by lazy {
        runCatching {
            if (isRegex) Regex(pattern) else Regex(Regex.escape(pattern))
        }.getOrDefault(Regex("(?!)"))
    }
}
