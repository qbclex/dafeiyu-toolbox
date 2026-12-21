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

        // 分页宽度 = BoxWithConstraints 正文区宽度 = view.width（外层已 padding）。
        // 这里不再额外留白，保证断行与绘制使用同一宽度，杜绝二次错位。
        val pad = 0
        val contentW = w.toFloat()
        val lineH = (textSize * lineSpacing)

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

        var y = pad + lineH
        if (idx == 0 && chapterTitle.isNotBlank()) {
            // 标题居中，按字宽断成最多 2 行
            val titleLines = wrapTitle(chapterTitle, titlePaint, contentW)
            for (tl in titleLines) {
                if (y + lineH > h) break
                val tw = titlePaint.measureText(tl)
                c.drawText(tl, pad + (contentW - tw) / 2f, y, titlePaint)
                y += lineH
            }
            y += lineH * 0.6f
        }

        // 页字符串已由 ChineseTypesetter 按 \n 断好行，这里只绘制，不再二次 wrap
        val lines = pages.getOrNull(idx).orEmpty().split("\n")
        for (lineText in lines) {
            if (lineText.isEmpty()) {
                y += lineH * 0.5f // 段间空行（半行）
                continue
            }
            if (y + lineH > h + lineH * 0.2f) break
            drawJustifiedLine(c, lineText, textPaint, pad.toFloat(), contentW, y)
            y += lineH
        }
        return bmp
    }

    /**
     * 绘制单行并做两端对齐：末行/短行保持自然，满行把剩余宽度平摊到字间距。
     * 缩进由页字符串里的全角空格提供，无需额外处理。
     */
    private fun drawJustifiedLine(
        c: Canvas,
        text: String,
        paint: TextPaint,
        startX: Float,
        contentW: Float,
        baselineY: Float,
    ) {
        val natural = paint.measureText(text)
        val residual = contentW - natural
        // 只对齐"基本写满"的行（长度达到行宽的 88%）。
        // 短行/末行/URL 若强行拉伸，字距会被撑得极开（legado 末行保持自然对齐）。
        if (residual > 2f && natural >= contentW * 0.88f && text.length > 2) {
            val gaps = (text.length - 1).coerceAtLeast(1)
            val spacingPx = residual / gaps
            // 单字额外间距不超过半个字宽，避免视觉上"字散开"
            val maxSpacing = paint.textSize * 0.5f
            val applied = minOf(spacingPx, maxSpacing)
            // 用 letterSpacing（单位 em）实现，兼容 Canvas.drawText
            val em = paint.textSize
            paint.letterSpacing = applied / em
            c.drawText(text, startX, baselineY, paint)
            paint.letterSpacing = 0f
        } else {
            c.drawText(text, startX, baselineY, paint)
        }
    }

    /** 标题断行（最多两行），仅标题使用朴素断行，正文不走这里。 */
    private fun wrapTitle(text: String, paint: TextPaint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return emptyList()
        val result = ArrayList<String>()
        var line = StringBuilder()
        for (ch in text) {
            if (paint.measureText(line.toString() + ch) > maxWidth && line.isNotEmpty()) {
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
