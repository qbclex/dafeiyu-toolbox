package io.legado.app.data.entities

/** legado BookSource 精简兼容层。 */
data class BookSource(
    var bookSourceUrl: String = "",
    var bookSourceName: String = "",
    var bookSourceGroup: String = "",
    var bookSourceType: Int = 0,
    var mainJs: String? = null,
    var ruleReview: ReviewRule? = null,
) {
    fun isJsSource(): Boolean = !mainJs.isNullOrBlank()
}

data class ReviewRule(
    var summaryUrl: String? = null,
) {
    fun configuredSummaryUrl(): String? = summaryUrl?.takeIf { it.isNotBlank() }
}
