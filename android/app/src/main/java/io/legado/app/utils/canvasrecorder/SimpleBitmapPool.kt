package io.legado.app.utils.canvasrecorder

import android.graphics.Bitmap
import java.util.LinkedList

/** 简易 Bitmap 池，替代 Glide.bitmapPool（工具箱无 Glide 依赖）。 */
class SimpleBitmapPool(private val maxSize: Int = 8) {
    private val pool = LinkedList<Bitmap>()

    @Synchronized
    fun get(width: Int, height: Int, config: Bitmap.Config): Bitmap {
        val it = pool.iterator()
        while (it.hasNext()) {
            val b = it.next()
            if (!b.isRecycled && b.width >= width && b.height >= height) {
                it.remove()
                b.eraseColor(0)
                return b
            }
        }
        return Bitmap.createBitmap(width, height, config)
    }

    @Synchronized
    fun put(bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        if (pool.size >= maxSize) {
            pool.removeFirst().recycle()
        }
        pool.addLast(bitmap)
    }
}
