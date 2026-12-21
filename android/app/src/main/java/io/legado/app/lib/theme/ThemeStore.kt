package io.legado.app.lib.theme

import android.content.Context
import androidx.core.content.ContextCompat
import com.dafeiyu.toolsapp.R

/** legado ThemeStore 精简兼容层。 */
object ThemeStore {
    val accentColor: Int get() = io.legado.app.help.config.ReadBookConfig.textAccentColor
}

/** Context.accentColor 扩展（PageView 使用）。 */
val Context.accentColor: Int
    get() = ContextCompat.getColor(this, R.color.btn_bg_press_2)
