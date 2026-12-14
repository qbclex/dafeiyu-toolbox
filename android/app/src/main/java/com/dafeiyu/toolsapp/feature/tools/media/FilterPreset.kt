package com.dafeiyu.toolsapp.feature.tools.media

/**
 *
 * 构造签名为 `<init>(IJLjava/lang/String;Ljava/lang/String;)V`，即
 * `(ordinal, 主题色 long, id, 中文名)`。
 *
 * 主题色是各滤镜在标签栏/图标上的取色（`0xFFxxxxxx`，不透明 ARGB），
 * 不是滤镜效果本身 —— 效果在 [ImageFilterEngine] 里按像素做。
 */
enum class FilterPreset(
    val id: String,
    val label: String,
    val accent: Long,
) {
    NONE("NONE", "原图无滤镜", 0xFF78909C),
    SEPIA("SEPIA", "复古棕褐", 0xFF8D6E63),
    BW_FILM("BW_FILM", "黑白胶片", 0xFF424242),
    KODAK_WARM("KODAK_WARM", "柯达暖阳", 0xFFFFB300),
    CYBERPUNK("CYBERPUNK", "赛博霓虹", 0xFFD500F9),
    POLAROID("POLAROID", "宝丽来", 0xFF26A69A),
    INVERT("INVERT", "负片反色", 0xFF29B6F6),
    PIXELATE("PIXELATE", "复古像素化", 0xFF66BB6A),
    ANAGLYPH_3D("ANAGLYPH_3D", "红蓝3D故障", 0xFFFF5252),
    POSTERIZE("POSTERIZE", "波普色阶", 0xFFFF7043),
    ;

    companion object {
        fun of(id: String): FilterPreset = entries.firstOrNull { it.id == id } ?: NONE
    }
}

/**
 *
 * `<init>(Ljava/lang/String;ILjava/lang/String;)V`，即 `(id, ordinal, 中文名)`；
 * 唯一实例字段 `a` 是中文名。4 个值按声明顺序。
 */
enum class ImageCompareMode(val id: String, val label: String) {
    SLIDER("SLIDER", "滑块分割"),
    OVERLAY("OVERLAY", "半透叠印"),
    DIFF_MAP("DIFF_MAP", "差异热力图"),
    SIDE_BY_SIDE("SIDE_BY_SIDE", "并排对照"),
}
