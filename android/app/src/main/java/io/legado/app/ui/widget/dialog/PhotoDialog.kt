package io.legado.app.ui.widget.dialog

import android.os.Bundle
import androidx.fragment.app.DialogFragment

/**
 * 图片预览对话框精简兼容层。
 * 工具箱内阅读器点击图片以 Toast 提示为主，暂不实现全屏图片查看。
 */
class PhotoDialog() : DialogFragment() {
    constructor(src: String, sourceOrigin: String? = null, isBook: Boolean = false) : this() {
        arguments = Bundle().apply {
            putString("src", src)
            putString("sourceOrigin", sourceOrigin)
            putBoolean("isBook", isBook)
        }
    }
}
