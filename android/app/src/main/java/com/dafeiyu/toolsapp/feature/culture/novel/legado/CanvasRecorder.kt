package com.dafeiyu.toolsapp.feature.culture.novel.legado

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.withSave

/**
 * Legado CanvasRecorder 的精简实现：用一张 Bitmap 离屏缓存页面绘制结果。
 * 接口与原版 io.legado.app.utils.canvasrecorder.CanvasRecorder 保持一致，
 * 这样五个 delegate 的原版算法代码无需改动即可编译。
 */
class CanvasRecorder {
    private var bitmap: Bitmap? = null
    private var drawing: Canvas? = null
    private var dirty = true

    val width: Int get() = bitmap?.width ?: -1
    val height: Int get() = bitmap?.height ?: -1

    fun beginRecording(w: Int, h: Int): Canvas {
        if (w <= 0 || h <= 0) return Canvas()
        if (bitmap == null || bitmap!!.width != w || bitmap!!.height != h) {
            bitmap?.recycle()
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }
        bitmap!!.eraseColor(Color.TRANSPARENT)
        val c = Canvas(bitmap!!)
        drawing = c
        return c
    }

    fun endRecording() {
        bitmap?.prepareToDraw()
        drawing = null
        dirty = false
    }

    fun draw(canvas: Canvas) {
        bitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
    }

    fun invalidate() { dirty = true }
    fun isDirty(): Boolean = dirty
    fun needRecord(): Boolean = dirty

    fun recycle() {
        bitmap?.recycle()
        bitmap = null
        drawing = null
        dirty = true
    }
}

inline fun CanvasRecorder.record(w: Int, h: Int, block: Canvas.() -> Unit) {
    val c = beginRecording(w, h)
    try {
        c.withSave { block() }
    } finally {
        endRecording()
    }
}
