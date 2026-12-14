package com.dafeiyu.toolsapp.feature.collage

/** 绘画拼贴 —— 证据：`xj3` / `zx5` / `tm1` / `wha` / `tm5`。 */
object CollageKit {
    // 带壳截图调色板（wha.e）
    data class FrameColor(val name: String, val argb: Long)

    val FRAME_COLORS: List<FrameColor> = listOf(
        FrameColor("深海翠", 0xFF00B894),
        FrameColor("极光紫", 0xFF6C5CE7),
        FrameColor("深海蓝", 0xFF0984E3),
        FrameColor("落日橙", 0xFFE17055),
        FrameColor("樱花粉", 0xFFE84393),
        FrameColor("赛博青", 0xFF00CEC9),
        FrameColor("钛金灰", 0xFF636E72),
        FrameColor("暗夜黑", 0xFF1E272E),
    )

    val FRAME_THEMES: List<String> = listOf("大肥鱼画报", "沉浸毛玻璃", "极简白卡", "暗夜霓虹")

    // 自由拼贴版式（zx5.a）
    val COLLAGE_LAYOUTS: List<String> = listOf("自由版式", "两列网格", "横向并排", "纵向长条")

    // 长图拼接（tm1.l）
    const val STITCH_VERTICAL = "纵向长图"
    const val STITCH_HORIZONTAL = "横向并排"
    const val DEFAULT_GAP = 8
    const val DEFAULT_RADIUS = 12
    const val MAX_CANVAS_SIDE = 8192

    data class StitchPlan(
        val width: Int,
        val height: Int,
        val scaledWidth: Int,
        val scaledHeight: Int,
        val columns: Int,
        val gap: Int,
    )

    fun planStitch(
        count: Int,
        maxWidth: Int,
        totalHeight: Int,
        vertical: Boolean,
        gap: Int = DEFAULT_GAP,
    ): StitchPlan {
        if (count <= 0 || maxWidth <= 0) return StitchPlan(0, 0, 0, 0, 0, gap)
        return if (vertical) {
            val width = maxWidth.coerceAtMost(MAX_CANVAS_SIDE)
            val height = (totalHeight + gap * (count - 1)).coerceAtMost(MAX_CANVAS_SIDE)
            StitchPlan(width, height, width, totalHeight, 1, gap)
        } else {
            val width = (maxWidth * count + gap * (count - 1)).coerceAtMost(MAX_CANVAS_SIDE)
            val height = totalHeight.coerceAtMost(MAX_CANVAS_SIDE)
            StitchPlan(width, height, maxWidth, height, count, gap)
        }
    }

    // 拍立得（zx5.a）
    const val POLAROID_CAPTION = "写一句当时的心情"
    const val POLAROID_TITLE = "拍立得故事页"
    const val POLAROID_BORDER = 0.06f

    fun polaroidCaption(text: String): String = text.ifBlank { POLAROID_CAPTION }

    // 画板（xj3.c）
    val BRUSH_COLORS: List<Long> = listOf(
        0xFF000000, 0xFFE53935, 0xFFFB8C00, 0xFFFDD835,
        0xFF43A047, 0xFF1E88E5, 0xFF8E24AA, 0xFF6D4C41,
    )
    const val BRUSH_MIN = 2f
    const val BRUSH_MAX = 28f
    const val EXPORT_NOTICE = "导出画板图片需要写入存储，文件将保存到相册 Pictures/大肥鱼 文件夹，便于你在相册与文件管理器中查看。"
    const val FRAME_EXPORT_NOTICE = "Android 9 及以下保存到公共相册需要存储写入权限，仅用于将导出的截图保存到 Pictures/大肥鱼。"
    const val STITCH_EXPORT_NOTICE = "导出拼接长图需要存储权限，用于保存到相册/大肥鱼。"
}
