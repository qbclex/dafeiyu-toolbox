package com.dafeiyu.toolsapp.feature.tools.unit

/**
 *
 * 构造签名为 `Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V`，即纯枚举，**没有附加字段**
 * （无中文名、无换算系数、无符号表）。也就是说这个枚举只做"分类标签"，
 * 具体的换算系数在别处（按单位制的表）。
 *
 * 13 个值按 ordinal 顺序：METRIC(0) … ENGINEERING(12)。
 *
 * 顺带纠正一处旧记录：上一轮曾把 `ENGINEERING` 当成计算器的"工程记数法"，
 * 实际上它是这里的**工程单位制**。全包搜索 `微积分 / 矩阵 / 求解 / 函数图像 / 导数 / 积分`
 * 零命中，说明计算器并没有"图像 / 求解 / 微积分 / 矩阵"这套页签。
 */
enum class UnitSystem {
    METRIC,        // 公制
    IMPERIAL,      // 英制
    NAUTICAL,      // 海里制
    CHINESE,       // 市制（尺/斤/两）
    JAPANESE,      // 日制（尺/贯/坪）
    TYPOGRAPHY,    // 排版（pt/pica）
    ASTRONOMY,     // 天文（秒差距/光年/太阳质量）
    ATOMIC,        // 原子物理（玻尔半径/电子质量）
    TROY,          // 金衡（金衡盎司/便士重）
    GEM,           // 宝石（克拉/分）
    RUSSIAN,       // 俄制（沙绳/普特）
    APOTHECARY,    // 药衡
    ENGINEERING,   // 工程单位制
    ;
}
