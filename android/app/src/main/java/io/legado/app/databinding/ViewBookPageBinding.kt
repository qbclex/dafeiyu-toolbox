package io.legado.app.databinding

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.constraintlayout.widget.ConstraintLayout
import io.legado.app.ui.book.read.page.ContentTextView
import io.legado.app.ui.widget.BatteryView

/**
 * ViewBookPageBinding 兼容层。
 * 原版由 dataBinding 生成；工具箱未开启 databinding，这里手工映射 view_book_page.xml 里的控件，
 * 保持与原版一致的字段名，PageView 无需改动即可编译运行。
 */
class ViewBookPageBinding private constructor(val root: View) {
    val vwRoot: ConstraintLayout = root.findViewById(com.dafeiyu.toolsapp.R.id.vw_root)
    val vwStatusBar: FrameLayout = root.findViewById(com.dafeiyu.toolsapp.R.id.vw_status_bar)
    val llHeader: ConstraintLayout = root.findViewById(com.dafeiyu.toolsapp.R.id.ll_header)
    val tvHeaderLeft: BatteryView = root.findViewById(com.dafeiyu.toolsapp.R.id.tv_header_left)
    val tvHeaderMiddle: BatteryView = root.findViewById(com.dafeiyu.toolsapp.R.id.tv_header_middle)
    val tvHeaderRight: BatteryView = root.findViewById(com.dafeiyu.toolsapp.R.id.tv_header_right)
    val vwTopDivider: View = root.findViewById(com.dafeiyu.toolsapp.R.id.vw_top_divider)
    val contentTextView: ContentTextView = root.findViewById(com.dafeiyu.toolsapp.R.id.content_text_view)
    val vwBottomDivider: View = root.findViewById(com.dafeiyu.toolsapp.R.id.vw_bottom_divider)
    val llFooter: ConstraintLayout = root.findViewById(com.dafeiyu.toolsapp.R.id.ll_footer)
    val tvFooterLeft: BatteryView = root.findViewById(com.dafeiyu.toolsapp.R.id.tv_footer_left)
    val tvFooterMiddle: BatteryView = root.findViewById(com.dafeiyu.toolsapp.R.id.tv_footer_middle)
    val tvFooterRight: BatteryView = root.findViewById(com.dafeiyu.toolsapp.R.id.tv_footer_right)
    val vwNavigationBar: FrameLayout = root.findViewById(com.dafeiyu.toolsapp.R.id.vw_navigation_bar)
    val pageBookmarkIndicator: ImageView = root.findViewById(com.dafeiyu.toolsapp.R.id.page_bookmark_indicator)

    companion object {
        fun inflate(inflater: LayoutInflater, parent: ViewGroup?, attachToRoot: Boolean): ViewBookPageBinding {
            val root = inflater.inflate(com.dafeiyu.toolsapp.R.layout.view_book_page, parent, attachToRoot)
            return ViewBookPageBinding(root)
        }
    }
}
