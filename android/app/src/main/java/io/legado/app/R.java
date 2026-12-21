package io.legado.app;

/**
 * legado 引擎 R 兼容层：把引擎引用的资源 id 指到工具箱自己的资源。
 * 用 Java 而非 Kotlin object，避免与 AGP 生成的 io.legado.app.R 冲突时更直观。
 */
public final class R {
    private R() {}

    public static final class string {
        public static final int data_loading = com.dafeiyu.toolsapp.R.string.data_loading;
        public static final int bookmark = com.dafeiyu.toolsapp.R.string.bookmark;
        public static final int no_prev_page = com.dafeiyu.toolsapp.R.string.no_prev_page;
        public static final int no_next_page = com.dafeiyu.toolsapp.R.string.no_next_page;
        public static final int keep_swipe_tip = com.dafeiyu.toolsapp.R.string.keep_swipe_tip;
        public static final int sync_book_progress_success = com.dafeiyu.toolsapp.R.string.sync_book_progress_success;
        public static final int upload_book_success = com.dafeiyu.toolsapp.R.string.upload_book_success;
    }

    public static final class color {
        public static final int divider = com.dafeiyu.toolsapp.R.color.divider;
        public static final int btn_bg_press_2 = com.dafeiyu.toolsapp.R.color.btn_bg_press_2;
    }

    public static final class drawable {
        public static final int ic_bookmark_filled = com.dafeiyu.toolsapp.R.drawable.ic_bookmark_filled;
        public static final int ic_bookmark_long = com.dafeiyu.toolsapp.R.drawable.ic_bookmark_long;
    }
}
