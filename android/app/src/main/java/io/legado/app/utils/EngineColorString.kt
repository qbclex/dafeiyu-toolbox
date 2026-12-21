package io.legado.app.utils

import android.graphics.Color
import androidx.core.graphics.ColorUtils as AndroidColorUtils
import java.text.DecimalFormat

/** legado ColorUtils / StringUtils 精简兼容层：仅引擎调用的方法。 */
object ColorUtils {
    fun isColorLight(color: Int): Boolean = AndroidColorUtils.calculateLuminance(color) >= 0.5

    private fun shiftColor(color: Int, by: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] *= by
        return Color.HSVToColor(Color.alpha(color), hsv)
    }

    fun darkenColor(color: Int): Int = shiftColor(color, 0.9f)
    fun lightenColor(color: Int): Int = shiftColor(color, 1.1f)
}

object StringUtils {
    private val formatter by lazy { DecimalFormat("#.#") }
    fun wordCountFormat(words: Int): String = when {
        words <= 0 -> "0"
        words > 10000 -> formatter.format(words / 10000.0) + "万"
        else -> words.toString()
    }
    fun wordCountFormat(wc: String?): String {
        if (wc.isNullOrBlank()) return "0"
        val n = wc.toIntOrNull() ?: return wc
        return wordCountFormat(n)
    }
}
