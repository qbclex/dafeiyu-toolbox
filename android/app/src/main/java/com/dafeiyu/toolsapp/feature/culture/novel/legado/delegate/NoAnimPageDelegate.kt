package com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate

import android.graphics.Canvas
import com.dafeiyu.toolsapp.feature.culture.novel.legado.LegadoReadView

class NoAnimPageDelegate(readView: LegadoReadView) : HorizontalPageDelegate(readView) {

    override fun onAnimStart(animationSpeed: Int) {
        if (!isCancel) {
            readView.fillPage(mDirection)
        }
        stopScroll()
    }

    override fun setBitmap() {
        // nothing
    }

    override fun onDraw(canvas: Canvas) {
        // nothing
    }

    override fun onAnimStop() {
        // nothing
    }


}