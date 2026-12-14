package com.dafeiyu.toolsapp.ui.shell

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * 界面反馈：只保留轻微触感，不播放任何界面音效。
 */
object Feedback {
    fun init(context: Context) = Unit

    private fun vibrate(context: Context, ms: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }

    /** 轻点：细微触感。 */
    fun tap(context: Context, view: View? = null) {
        view?.performHapticFeedback(
            HapticFeedbackConstants.KEYBOARD_TAP,
            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
        ) ?: vibrate(context, 10, 60)
    }

    /** 长按。 */
    fun longPress(context: Context, view: View? = null) {
        view?.performHapticFeedback(
            HapticFeedbackConstants.LONG_PRESS,
            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
        ) ?: vibrate(context, 24, 120)
    }

    /** 开关切换。 */
    fun toggle(context: Context, on: Boolean) {
        vibrate(context, 12, 80)
    }

    /** 操作完成（收藏成功、计算完成、任务结束）。 */
    fun done(context: Context) {
        vibrate(context, 18, 110)
    }

    fun error(context: Context) {
        vibrate(context, 30, 160)
    }

    fun question(context: Context) {
        vibrate(context, 14, 90)
    }
}
