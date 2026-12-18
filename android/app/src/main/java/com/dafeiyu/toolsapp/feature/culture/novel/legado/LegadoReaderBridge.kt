package com.dafeiyu.toolsapp.feature.culture.novel.legado

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.max

/**
 * 把 Legado 原版翻页引擎接到 Compose 阅读器：
 * 页面文本由外部以 List<String> 提供，这里用 Android Canvas 按页渲染成 Bitmap，
 * 交给引擎截图；翻页/点击回传给外部。
 */
@Composable
fun LegadoReaderBridge(
    modifier: Modifier = Modifier,
    pages: List<String>,
    currentPage: Int,
    flipMode: Int,
    chapterTitle: String,
    textSizeSp: Float,
    lineSpacing: Float,
    textColor: Int,
    bgColor: Int,
    titleColor: Int,
    typeface: Typeface?,
    hasPrevChapter: Boolean,
    hasNextChapter: Boolean,
    onPageChanged: (Int) -> Unit,
    onChapterChanged: (Int) -> Unit,
    onTapMenu: () -> Unit,
    onBoundary: (Int) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val view = remember { LegadoReadView(context) }
    val bridge = remember { LegadoBridge(view) }

    AndroidView(
        factory = { view },
        modifier = modifier,
        update = {
            bridge.pages = pages
            bridge.current = currentPage.coerceIn(0, max(0, pages.lastIndex))
            bridge.chapterTitle = chapterTitle
            bridge.textSize = textSizeSp * density
            bridge.lineSpacing = lineSpacing
            bridge.textColor = textColor
            bridge.bgColor = bgColor
            bridge.titleColor = titleColor
            bridge.typeface = typeface
            bridge.hasPrevChapter = hasPrevChapter
            bridge.hasNextChapter = hasNextChapter
            bridge.onPageChanged = onPageChanged
            bridge.onChapterChanged = onChapterChanged
            bridge.onTapMenu = onTapMenu
            bridge.onBoundary = onBoundary
            it.setFlipMode(flipMode)
            it.refresh()
        },
    )
}

/** 稳定的桥接控制器：持有可变状态，供 PageSource 回调读取。 */
class LegadoBridge(private val view: LegadoReadView) {
    var pages: List<String> = listOf("")
    var current: Int = 0
    var chapterTitle: String = ""
    var textSize: Float = 24f
    var lineSpacing: Float = 1.6f
    var textColor: Int = Color.BLACK
    var bgColor: Int = Color.WHITE
    var titleColor: Int = Color.DKGRAY
    var typeface: Typeface? = null
    var hasPrevChapter: Boolean = false
    var hasNextChapter: Boolean = true
    var onPageChanged: (Int) -> Unit = {}
    var onChapterChanged: (Int) -> Unit = {}
    var onTapMenu: () -> Unit = {}
    var onBoundary: (Int) -> Unit = {}

    init {
        view.pageSource = object : LegadoReadView.PageSource {
            override fun render(offset: Int): Bitmap? {
                val idx = current + offset
                if (idx !in pages.indices) return null
                return renderPage(idx)
            }

            override fun hasPrev(): Boolean =
                current > 0 || hasPrevChapter

            override fun hasNext(): Boolean =
                current < pages.lastIndex || hasNextChapter

            override fun commit(direction: PageDirection) {
                when (direction) {
                    PageDirection.NEXT -> {
                        if (current < pages.lastIndex) {
                            current += 1
                            onPageChanged(current)
                        } else {
                            onChapterChanged(1)
                        }
                    }
                    PageDirection.PREV -> {
                        if (current > 0) {
                            current -= 1
                            onPageChanged(current)
                        } else {
                            onChapterChanged(-1)
                        }
                    }
                    else -> Unit
                }
            }

            override fun tap(zone: Int) {
                when (zone) {
                    -1 -> view.prevPageByTap()
                    1 -> view.nextPageByTap()
                    else -> onTapMenu()
                }
            }

            override fun boundary(direction: PageDirection) {
                onBoundary(if (direction == PageDirection.PREV) -1 else 1)
            }
        }
    }

    private fun renderPage(idx: Int): Bitmap? {
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) return null
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(bgColor)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = this@LegadoBridge.textSize
            if (typeface != null) setTypeface(typeface)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = this@LegadoBridge.textSize * 1.4f
            if (typeface != null) setTypeface(typeface)
            isFakeBoldText = true
        }
        val pad = (textSize * 0.9f).toInt()
        val lineH = (textSize * lineSpacing).toInt().coerceAtLeast(1)
        var y = pad + lineH

        if (idx == 0 && chapterTitle.isNotBlank()) {
            val titleLines = wrap(chapterTitle, textPaint, (w - pad * 2).toFloat())
            for (tl in titleLines) {
                if (y + lineH > h) break
                c.drawText(tl, pad.toFloat(), y.toFloat(), titlePaint)
                y += lineH
            }
            y += (lineH * 0.6f).toInt()
        }

        val text = pages.getOrNull(idx).orEmpty()
        for (para in text.split("\n")) {
            if (para.isBlank()) {
                y += (lineH * 0.4f).toInt()
                continue
            }
            val indent = if (idx == 0 || true) "　　" else ""
            val lines = wrap(indent + para, textPaint, (w - pad * 2).toFloat())
            for (line in lines) {
                if (y + lineH > h) return bmp
                c.drawText(line, pad.toFloat(), y.toFloat(), textPaint)
                y += lineH
            }
        }
        return bmp
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return emptyList()
        val result = ArrayList<String>()
        var line = StringBuilder()
        for (ch in text) {
            val test = line.toString() + ch
            if (paint.measureText(test) > maxWidth && line.isNotEmpty()) {
                result.add(line.toString())
                line = StringBuilder(ch.toString())
            } else {
                line.append(ch)
            }
        }
        if (line.isNotEmpty()) result.add(line.toString())
        return result
    }
}
