package com.dafeiyu.toolsapp.feature.culture.novel.legado

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate.CoverPageDelegate
import com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate.NoAnimPageDelegate
import com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate.PageDelegate
import com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate.ScrollPageDelegate
import com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate.SimulationPageDelegate
import com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate.SlidePageDelegate
import kotlin.math.abs

/**
 * 承载 Legado 原版翻页算法的原生 View。
 * 页面内容由外部 [PageSource] 以 Bitmap 形式提供；翻页/点击由外部回调处理。
 */
class LegadoReadView(context: Context) : FrameLayout(context) {

    interface PageSource {
        /** 渲染相对当前页偏移的页面位图：-1 上一页，0 当前页，1 下一页。 */
        fun render(offset: Int): Bitmap?
        /** 是否还有上一页 / 下一页。 */
        fun hasPrev(): Boolean
        fun hasNext(): Boolean
        /** 翻页动画结束后提交（由外部切换当前页/章节）。 */
        fun commit(direction: PageDirection)
        /** 点击翻页热区。 */
        fun tap(zone: Int)
        /** 到达边界时的轻提示。 */
        fun boundary(direction: PageDirection)
    }

    var pageSource: PageSource? = null

    // ---- delegate 依赖的状态字段（原版算法通过 readView.xxx 访问）----
    var startX = 0f
    var startY = 0f
    var lastX = 0f
    var lastY = 0f
    var touchX = 0f
    var touchY = 0f
    var isAbortAnim = false

    val curPage = PageView()
    val prevPage = PageView()
    val nextPage = PageView()

    val pageSlopSquare2: Int
    val defaultAnimationSpeed = 260

    // 供 Scroll 翻页使用的最小上下文（替代 ReadBook/ChapterProvider）
    var visibleHeight: Int = 0
    var curLineTop: Int = 0
    var curLineBottom: Int = 0

    /** 精简 pageFactory：边界判断交给外部。 */
    inner class PageFactoryCompat {
        val isRefreshingResources: Boolean get() = false
        fun hasPrev(): Boolean = pageSource?.hasPrev() ?: false
        fun hasNext(): Boolean = pageSource?.hasNext() ?: false
    }
    val pageFactory = PageFactoryCompat()

    /** 精简 callBack。 */
    class CallBackCompat {
        fun autoPageStop() {}
    }
    val callBack = CallBackCompat()

    private var delegate: PageDelegate
    private var flipMode = 2
    private val velocity = VelocityTracker.obtain()
    private var clickStartX = 0f
    private var clickStartY = 0f

    init {
        setWillNotDraw(false)
        isClickable = true
        pageSlopSquare2 = ViewConfiguration.get(context).scaledTouchSlop * ViewConfiguration.get(context).scaledTouchSlop
        delegate = buildDelegate(2)
    }

    private fun buildDelegate(mode: Int): PageDelegate = when (mode) {
        0 -> CoverPageDelegate(this)
        1 -> SlidePageDelegate(this)
        2 -> SimulationPageDelegate(this)
        3 -> ScrollPageDelegate(this)
        4 -> NoAnimPageDelegate(this)
        else -> SimulationPageDelegate(this)
    }

    fun setFlipMode(mode: Int) {
        if (mode == flipMode) return
        flipMode = mode
        delegate = buildDelegate(mode)
        curPage.resetPageOffset()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        visibleHeight = h
        curPage.width = w; curPage.height = h
        prevPage.width = w; prevPage.height = h
        nextPage.width = w; nextPage.height = h
        delegate.setViewSize(w, h)
    }

    private fun bindBitmaps() {
        curPage.bitmapProvider = { pageSource?.render(0)?.copy(Bitmap.Config.ARGB_8888, false) }
        prevPage.bitmapProvider = { pageSource?.render(-1)?.copy(Bitmap.Config.ARGB_8888, false) }
        nextPage.bitmapProvider = { pageSource?.render(1)?.copy(Bitmap.Config.ARGB_8888, false) }
    }

    fun refresh() {
        bindBitmaps()
        invalidate()
    }

    /** 点击右热区：播放下一页动画。 */
    fun nextPageByTap() {
        delegate.nextPageByAnim(defaultAnimationSpeed)
    }

    /** 点击左热区：播放上一页动画。 */
    fun prevPageByTap() {
        delegate.prevPageByAnim(defaultAnimationSpeed)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // 静态页：直接绘制当前页。上下滚动模式下用 curPage.scrollOffset 驱动位移，
        // 否则 scroll() 累积的偏移永远不体现在画面上，表现为"上下翻页卡死"。
        val bmp = pageSource?.render(0)
        if (bmp != null && !bmp.isRecycled) {
            canvas.drawBitmap(bmp, 0f, -curPage.scrollOffset.toFloat(), null)
        } else {
            canvas.drawColor(Color.TRANSPARENT)
        }
        // 动画页：由 delegate 覆盖绘制
        delegate.onDraw(canvas)
    }

    override fun computeScroll() {
        super.computeScroll()
        delegate.computeScroll()
    }

    private var isTap = false

    override fun onTouchEvent(event: MotionEvent): Boolean {
        velocity.addMovement(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x; startY = event.y
                lastX = event.x; lastY = event.y
                touchX = event.x; touchY = event.y
                clickStartX = event.x; clickStartY = event.y
                isTap = true
                bindBitmaps()
                delegate.onTouch(event)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(event.x - clickStartX)
                val dy = abs(event.y - clickStartY)
                if (dx > 12f || dy > 12f) isTap = false
                lastX = touchX; lastY = touchY
                touchX = event.x; touchY = event.y
                if (!isTap) delegate.onTouch(event)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isTap && event.actionMasked == MotionEvent.ACTION_UP) {
                    // 点击：不触发 delegate 的惯性动画，直接按热区处理
                    val w = width
                    val zone = when {
                        event.x < w * 0.24f -> -1
                        event.x > w * 0.76f -> 1
                        else -> 0
                    }
                    pageSource?.tap(zone)
                } else {
                    delegate.onTouch(event)
                }
                isTap = false
            }
        }
        velocity.clear()
        return true
    }

    /** 供 delegate 调用：动画结束提交翻页。 */
    fun fillPage(direction: PageDirection) {
        pageSource?.commit(direction)
        curPage.resetPageOffset()
        bindBitmaps()
        invalidate()
    }

    fun scrollCurPage(dy: Int) {
        curPage.scroll(dy)
        invalidate()
    }

    fun getCurVisiblePageInfo(): Pair<Int, Int> = curLineTop to curLineBottom

    fun isLongScreenShot(): Boolean = false

    fun onScrollAnimStart() {}
    fun onScrollAnimStop() {}

    fun markReadPositionChanged() {}

    fun setStartPoint(x: Float, y: Float, resetX: Boolean = true) {
        if (resetX) startX = x
        startY = y
        lastX = x
        lastY = y
        touchX = x
        touchY = y
    }

    fun setTouchPoint(x: Float, y: Float, isTouch: Boolean = true) {
        touchX = x
        touchY = y
        invalidate()
    }

    fun postInvalidateCompat() { postInvalidate() }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        delegate.onDestroy()
        velocity.recycle()
    }
}
