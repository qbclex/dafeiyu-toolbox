package io.legado.app.help.config

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable

/**
 * legado ReadBookConfig 精简兼容层。
 * 字段类型与原版保持一致，用独立 SharedPreferences 持久化，键名沿用 legado，
 * 便于原版排版引擎与设置面板直接读写。
 */
object ReadBookConfig {
    private val sp = io.legado.app.utils.appCtxPrefs

    var textSize: Int by sp.intPref("readTextSize", 20)
    var lineSpacingExtra: Int by sp.intPref("readLineSpacingExtra", 12)
    var paragraphSpacing: Int by sp.intPref("readParagraphSpacing", 2)
    var paragraphIndent: String by sp.strPref("readParagraphIndent", "　　")
    var titleSize: Int by sp.intPref("readTitleSize", 0)
    var paddingLeft: Int by sp.intPref("readPaddingLeft", 16)
    var paddingRight: Int by sp.intPref("readPaddingRight", 16)
    var paddingTop: Int by sp.intPref("readPaddingTop", 6)
    var paddingBottom: Int by sp.intPref("readPaddingBottom", 6)
    var letterSpacing: Float by sp.floatPref("readLetterSpacing", 0.1f)
    var textBold: Int by sp.intPref("readTextBold", 0)
    var titleBold: Int by sp.intPref("readTitleBold", -1)
    var textColor: Int by sp.intPref("readTextColor", Color.parseColor("#333333"))
    var titleTextColor: Int by sp.intPref("readTitleTextColor", Color.parseColor("#222222"))
    var titleNumberTextColor: Int by sp.intPref("readTitleNumberTextColor", Color.parseColor("#888888"))
    var textAccentColor: Int by sp.intPref("readTextAccentColor", Color.parseColor("#5A6B8C"))
    var useZhLayout: Boolean by sp.boolPref("useZhLayout", true)
    var textFullJustify: Boolean by sp.boolPref("textFullJustify", false)
    var textBottomJustify: Boolean by sp.boolPref("textBottomJustify", false)
    var hangingPunctuation: Boolean by sp.boolPref("hangingPunctuation", true)
    var punctuationCompressKey: String by sp.strPref("punctuationCompress", "adjacentLineEnd")
    val punctuationCompress: io.legado.app.constant.PunctuationCompressMode
        get() = io.legado.app.constant.PunctuationCompressMode.fromKey(punctuationCompressKey)
    var splitChapterTitle: Boolean by sp.boolPref("splitChapterTitle", false)
    var isRightTitle: Boolean by sp.boolPref("isRightTitle", false)
    var isMiddleTitle: Boolean by sp.boolPref("isMiddleTitle", false)
    var titleMode: Int by sp.intPref("titleMode", 0)
    var titleTopSpacing: Int by sp.intPref("titleTopSpacing", 0)
    var titleBottomSpacing: Int by sp.intPref("titleBottomSpacing", 0)
    var titleLineSpacingExtra: Int by sp.intPref("titleLineSpacingExtra", 0)
    var titleNumberSize: Int by sp.intPref("titleNumberSize", 0)
    var titleNumberSpacing: Int by sp.intPref("titleNumberSpacing", 0)
    var titleFont: String by sp.strPref("titleFont", "")
    var textFont: String by sp.strPref("textFont", "")
    var resolvedTitleFont: String by sp.strPref("resolvedTitleFont", "")
    var underlineBodyEnabled: Boolean by sp.boolPref("underlineBodyEnabled", true)
    var underlineTitleEnabled: Boolean by sp.boolPref("underlineTitleEnabled", true)
    var underlineColor: Int by sp.intPref("underlineColor", 0)
    var underlineColorSet: Boolean by sp.boolPref("underlineColorSet", false)
    var underlineDistance: Float by sp.floatPref("underlineDistance", 2f)
    var underlineMode: Int by sp.intPref("underlineMode", 0)
    var underlineWidth: Float by sp.floatPref("underlineWidth", 2f)
    var reviewIconColor: Int by sp.intPref("reviewIconColor", 0)
    var reviewIconScale: Int by sp.intPref("reviewIconScale", 100)
    var reviewIconSvg: String by sp.strPref("reviewIconSvg", "")
    var isNineBgImg: Boolean by sp.boolPref("isNineBgImg", false)
    var bgMeanColor: Int by sp.intPref("readBgMeanColor", Color.parseColor("#FFF6E8"))
    var bgAlpha: Int by sp.intPref("readBgAlpha", 100)
    var hideStatusBar: Boolean by sp.boolPref("hideStatusBar", false)
    var hideNavigationBar: Boolean by sp.boolPref("hideNavigationBar", false)
    var autoReadSpeed: Int by sp.intPref("autoReadSpeed", 10)
    var pageAnim: Int by sp.intPref("pageAnim", 0)
    var bgStyle: String by sp.strPref("bgStyle", "#FFF6E8")
    var headerPaddingLeft: Int by sp.intPref("headerPaddingLeft", 16)
    var headerPaddingTop: Int by sp.intPref("headerPaddingTop", 8)
    var headerPaddingRight: Int by sp.intPref("headerPaddingRight", 16)
    var headerPaddingBottom: Int by sp.intPref("headerPaddingBottom", 4)
    var footerPaddingLeft: Int by sp.intPref("footerPaddingLeft", 16)
    var footerPaddingTop: Int by sp.intPref("footerPaddingTop", 4)
    var footerPaddingRight: Int by sp.intPref("footerPaddingRight", 16)
    var footerPaddingBottom: Int by sp.intPref("footerPaddingBottom", 8)
    var showHeaderLine: Boolean by sp.boolPref("showHeaderLine", false)
    var showFooterLine: Boolean by sp.boolPref("showFooterLine", true)
    var shareLayout: Boolean by sp.boolPref("shareLayout", false)
    var styleSelect: Int by sp.intPref("styleSelect", 0)

    private var cachedBg: ColorDrawable? = null

    /** 原版类型：Drawable?，背景由纯色构建（图片九宫格背景不在精简范围）。 */
    val bg: Drawable
        get() {
            val color = bgMeanColor
            val d = cachedBg
            if (d == null) {
                val created = ColorDrawable(color)
                created.alpha = (bgAlpha / 100f * 255).toInt().coerceIn(0, 255)
                cachedBg = created
                return created
            }
            if (d.color != color) d.color = color
            d.alpha = (bgAlpha / 100f * 255).toInt().coerceIn(0, 255)
            return d
        }

    /** 原版签名：upBg(width, height) 刷新背景drawable。精简层按当前纯色刷新。 */
    fun upBg(width: Int, height: Int) {
        cachedBg?.color = bgMeanColor
    }

    fun upBgAlpha() {
        cachedBg?.alpha = (bgAlpha / 100f * 255).toInt().coerceIn(0, 255)
    }

    fun save() { sp.flush() }

    val bgColor: Int get() = bgMeanColor
}

const val UNDERLINE_MODE_OFF = 0
const val UNDERLINE_MODE_SOLID = 1
const val UNDERLINE_MODE_DASHED = 2
const val UNDERLINE_MODE_DOTTED = 3
const val UNDERLINE_MODE_DOUBLE = 4
const val UNDERLINE_MODE_WAVY = 5
const val UNDERLINE_MODE_DOUBLE_DASHED = 6
