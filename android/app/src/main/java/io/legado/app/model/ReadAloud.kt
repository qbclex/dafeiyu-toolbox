package io.legado.app.model

import android.content.Context

/** legado ReadAloud 精简兼容层（朗读功能不在移植范围）。 */
object ReadAloud {
    fun nextParagraph(context: Context) {}
    fun prevParagraph(context: Context) {}
    fun pause(context: Context?) {}
    fun resume(context: Context?) {}
    fun upReadAloudClass() {}
}
