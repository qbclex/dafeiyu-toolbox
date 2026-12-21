package io.legado.app.model.localBook

import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF
import io.legado.app.data.entities.Book

/** legado PdfFile 精简兼容层：PDF 渲染不在移植范围，返回 false 让上层走占位。 */
object PdfFile {
    fun renderRegion(book: Book, index: Int, bitmap: Bitmap, destination: RectF, clip: Rect): Boolean = false
}
