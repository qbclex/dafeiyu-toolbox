package com.dafeiyu.toolsapp.feature.culture.novel.legado.delegate

import android.graphics.Canvas
import android.view.MotionEvent
import android.view.VelocityTracker
import com.dafeiyu.toolsapp.feature.culture.novel.legado.LegadoReadView
import com.dafeiyu.toolsapp.feature.culture.novel.legado.PageDirection
import kotlin.math.abs

/**
 * 上下滚动翻页（移植自 legado ScrollPageDelegate 的交互骨架）。
 *
 * 与原版页面工厂不同，这里的页面是外部排版好的整页Bitmap，通过
 * [LegadoReadView.PageSource.render] 按页索引提供，因此滚动位移以"整页高度"为单位，
 * 滚动超过一屏后提交翻页，由外部切换当前页/章节。这样上下模式与左右模式共用同一套
 * 页码状态，避免旧实现里 scrollOffset 无限累加却不翻页、最终整屏空白的卡死问题。
 */
class ScrollPageDelegate(readView: LegadoReadView) : PageDelegate(readView) {

    private val velocityDuration = 1000
    private val mVelocity: VelocityTracker = VelocityTracker.obtain()
    private val slopSquare get() = readView.pageSlopSquare2

    var noAnim: Boolean = false

    override fun onAnimStart(animationSpeed: Int) {
        readView.onScrollAnimStart()
        val v = if (velocityCompute()) mVelocity.yVelocity.toInt() else 0
        // 速度太小就不做惯性，避免微小抖动后长时间空转
        if (abs(v) > 200) {
            fling(0, 0, 0, v, 0, 0, -viewHeight * 6, viewHeight * 6)
        } else {
            isRunning = false
            isStarted = false
            settleOrTurn()
        }
    }

    private fun velocityCompute(): Boolean = try {
        mVelocity.computeCurrentVelocity(velocityDuration)
        true
    } catch (e: Exception) {
        false
    }

    override fun onAnimStop() {
        readView.onScrollAnimStop()
        settleOrTurn()
    }

    /**
     * 一次滚动结束后：位移不足半屏则回弹，超过半屏则提交翻页并复位偏移。
     * 这是上下模式能真正翻页的关键（原精简版缺这一步，滚动后再也回不到首屏）。
     */
    private fun settleOrTurn() {
        val off = curPage.scrollOffset
        val threshold = viewHeight / 4
        when {
            off <= -threshold -> {
                curPage.resetPageOffset()
                if (hasNext()) readView.fillPage(PageDirection.NEXT) else readView.invalidate()
            }
            off >= threshold -> {
                curPage.resetPageOffset()
                if (hasPrev()) readView.fillPage(PageDirection.PREV) else readView.invalidate()
            }
            else -> {
                // 回弹到 0
                curPage.resetPageOffset()
                readView.invalidate()
            }
        }
        isRunning = false
        isStarted = false
    }

    override fun onTouch(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> readView.setStartPoint(
                event.getX(event.pointerCount - 1), event.getY(event.pointerCount - 1), false
            )
            MotionEvent.ACTION_POINTER_UP -> {
                readView.setStartPoint(event.x, event.y, false)
                return
            }
        }
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                abortAnim()
                mVelocity.clear()
                // 初始化触摸基准，避免第一帧增量突变导致页面瞬间跳一大截
                lastTouchY = event.y
                appliedScrollY = 0
            }
            MotionEvent.ACTION_MOVE -> {
                mVelocity.addMovement(event)
                val pointY = event.getY(event.pointerCount - 1)
                if (isMoved) {
                    readView.setTouchPoint(pointY, pointY, false)
                    curPage.scroll((pointY - lastTouchY).toInt())
                }
                lastTouchY = pointY
                if (!isMoved) {
                    val dy = (pointY - startY).toInt()
                    isMoved = dy * dy > slopSquare
                    if (isMoved) {
                        readView.markReadPositionChanged()
                        readView.setStartPoint(event.x, event.y, false)
                        lastTouchY = pointY
                    }
                }
                if (isMoved) isRunning = true
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                if (isMoved) onAnimStart(readView.defaultAnimationSpeed)
                else {
                    isRunning = false
                    isStarted = false
                }
            }
        }
    }

    private var lastTouchY = 0f

    override fun onScroll() = Unit

    override fun onDraw(canvas: Canvas) {
        // 位移由 LegadoReadView.onDraw 统一绘制（curPage.scrollOffset），无需叠加绘制
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) {
            val targetY = scroller.currY
            curPage.scroll(targetY - appliedScrollY)
            appliedScrollY = targetY
            readView.invalidate()
        } else if (isStarted) {
            onAnimStop()
            isStarted = false
            isRunning = false
            readView.invalidate()
        }
    }

    private var appliedScrollY = 0

    override fun onDestroy() {
        super.onDestroy()
        mVelocity.recycle()
    }

    override fun abortAnim() {
        readView.onScrollAnimStop()
        isStarted = false
        isMoved = false
        isRunning = false
        if (!scroller.isFinished) {
            readView.isAbortAnim = true
            scroller.abortAnimation()
        } else {
            readView.isAbortAnim = false
        }
    }

    override fun nextPageByAnim(animationSpeed: Int) {
        if (readView.isAbortAnim) {
            readView.isAbortAnim = false
            return
        }
        appliedScrollY = 0
        startScroll(0, 0, 0, -viewHeight, animationSpeed)
    }

    override fun prevPageByAnim(animationSpeed: Int) {
        if (readView.isAbortAnim) {
            readView.isAbortAnim = false
            return
        }
        appliedScrollY = 0
        startScroll(0, 0, 0, viewHeight, animationSpeed)
    }
}
