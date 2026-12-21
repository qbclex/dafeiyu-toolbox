package splitties.views

import android.graphics.drawable.ColorDrawable
import android.view.View

/** splitties.views.backgroundColor 兼容层：PageView 用它设置分隔线颜色。 */
var View.backgroundColor: Int
    get() = (background as? ColorDrawable)?.color ?: 0
    set(value) { background = ColorDrawable(value) }
