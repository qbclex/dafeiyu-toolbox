package io.legado.app.model.jsSource

import io.legado.app.data.entities.BookSource

/** legado JsSourceReview 精简兼容层。 */
object JsSourceReview {
    fun hasReviewCapability(source: BookSource): Boolean = false
}
