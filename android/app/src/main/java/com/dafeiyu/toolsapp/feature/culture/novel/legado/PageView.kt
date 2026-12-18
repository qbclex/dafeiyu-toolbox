package com.dafeiyu.toolsapp.feature.culture.novel.legado

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color

/**
 * Legado PageView 的精简兼容层。
 * 原版 PageView 是一个自定义 View，delegate 通过 screenshot() 把页面录制成 Bitmap/Picture。
 * 这里改为持有一张由外部排版回调生成的 Bitmap，screenshot 接口签名与原版一致，
 * 因此五个 delegate 的原版算法代码无需改动。
 */
class PageView {
    /** 由外部（我们的排版引擎）提供指定页的位图。 */
    var bitmapProvider: (() -> Bitmap?)? = null

    var width: Int = 0
    var height: Int = 0
    private var scrollOffset: Int = 0

    fun resetPageOffset() { scrollOffset = 0 }
    fun scroll(dy: Int) { scrollOffset += dy }

    /** 对应 View.screenshot(bitmap, canvas): Bitmap? */
    fun screenshot(bitmap: Bitmap?, canvas: Canvas?): Bitmap? {
        val src = bitmapProvider?.invoke() ?: return null
        if (src.width <= 0 || src.height <= 0) return null
        val out = if (bitmap != null && bitmap.width == src.width && bitmap.height == src.height) {
            bitmap.eraseColor(Color.TRANSPARENT)
            bitmap
        } else {
            bitmap?.recycle()
            Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        }
        val c = canvas ?: Canvas()
        c.setBitmap(out)
        c.drawBitmap(src, 0f, -scrollOffset.toFloat(), null)
        c.setBitmap(null)
        return out
    }

    /** 对应 View.screenshot(canvasRecorder) */
    fun screenshot(recorder: CanvasRecorder) {
        val src = bitmapProvider?.invoke() ?: return
        if (src.width <= 0 || src.height <= 0) return
        recorder.record(src.width, src.height) {
            drawBitmap(src, 0f, -scrollOffset.toFloat(), null)
        }
    }
}
