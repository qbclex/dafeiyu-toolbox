package io.legado.app.constant

import android.util.Log

/** legado AppLog 精简兼容层：错误写 logcat，便于定位排版引擎问题。 */
object AppLog {
    private const val TAG = "LegadoEngine"
    fun put(message: String?, e: Throwable? = null, toast: Boolean = false) {
        Log.e(TAG, message ?: "", e)
    }
    fun putNotSave(message: String?, e: Throwable? = null, toast: Boolean = false) {
        Log.e(TAG, message ?: "", e)
    }
    fun putDebug(message: String?, e: Throwable? = null) {
        Log.d(TAG, message ?: "", e)
    }
}
