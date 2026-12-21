package io.legado.app.constant

import java.text.SimpleDateFormat
import java.util.Locale

/** legado AppConst 精简兼容层：引擎只用到 timeFormat。 */
object AppConst {
    val timeFormat: SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
}
