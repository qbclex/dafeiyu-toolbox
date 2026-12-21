package io.legado.app.model

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Size
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import splitties.init.appCtx

/** legado ImageProvider 精简兼容层：图片加载交由上层，这里给占位实现。 */
object ImageProvider {
    private val errorBitmap: Bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
        setPixel(0, 0, Color.LTGRAY)
    }

    suspend fun cacheImage(book: Book, src: String, bookSource: BookSource?): java.io.File {
        return java.io.File(
            appCtx.cacheDir,
            "legado_img_" + src.hashCode() + ".tmp"
        )
    }

    suspend fun getImageSize(book: Book, src: String, bookSource: BookSource?): Size =
        Size(errorBitmap.width, errorBitmap.height)

    @Synchronized
    fun getImage(book: Book, src: String, width: Int, height: Int? = null): Bitmap = errorBitmap
}
