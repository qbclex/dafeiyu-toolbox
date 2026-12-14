package com.dafeiyu.toolsapp.feature.find.garbage

/**
 * 垃圾分类查询 —— `zl4.a` 屏。四分类标签来自 `zl4`：
 * 可回收物 / 有害垃圾 / 厨余垃圾 / 干垃圾（并兼容「可回收垃圾」旧称）。
 * 词表为离线词典，未收录时给出近义词建议。
 */

enum class GarbageCategory(val label: String) {
    RECYCLABLE("可回收物"),
    HAZARDOUS("有害垃圾"),
    KITCHEN("厨余垃圾"),
    DRY("干垃圾"),
}

data class GarbageResult(
    val query: String,
    val category: GarbageCategory,
    val matchedKey: String,
)

object GarbageKit {
    const val TITLE = "垃圾分类查询"
    const val HINT = "输入物品名称即可查询垃圾分类"
    const val EMPTY_QUERY = "请输入物品名称"
    const val NOT_FOUND = "暂未收录该物品，可换个更通用的名称"
    const val ALT_TITLE = "近义建议"
    const val SEARCH_ACTION = "查询"

    private val dictionary: Map<String, GarbageCategory> = buildMap {
        listOf(
            "报纸", "纸箱", "书本", "塑料瓶", "饮料瓶", "易拉罐", "玻璃瓶", "旧衣服", "旧鞋",
            "铁锅", "金属", "快递盒", "牛奶盒", "洗发水瓶", "广告单", "旧书包", "充电线", "键盘",
        ).forEach { put(it, GarbageCategory.RECYCLABLE) }
        listOf(
            "电池", "充电电池", "灯管", "荧光灯", "水银温度计", "过期药品", "药片", "油漆", "杀虫剂",
            "农药", "胶片", "相纸", "指甲油", "染发剂", "消毒剂", "打印机墨盒",
        ).forEach { put(it, GarbageCategory.HAZARDOUS) }
        listOf(
            "剩饭", "剩菜", "菜叶", "果皮", "果核", "香蕉皮", "苹果核", "西瓜皮", "鱼骨", "鸡蛋壳",
            "茶叶渣", "咖啡渣", "面包", "过期食品", "花卉", "绿植", "中药渣", "虾壳",
        ).forEach { put(it, GarbageCategory.KITCHEN) }
        listOf(
            "纸巾", "卫生纸", "尿不湿", "猫砂", "尘土", "烟头", "一次性餐具", "陶瓷", "贝壳",
            "大骨头", "榴莲壳", "椰子壳", "干燥剂", "毛发", "创可贴", "口罩", "保鲜膜", "胶带",
        ).forEach { put(it, GarbageCategory.DRY) }
    }

    val allKeys: List<String> get() = dictionary.keys.toList()

    fun dictionarySize(): Int = dictionary.size

    fun classify(query: String): GarbageResult? {
        val q = query.trim()
        if (q.isEmpty()) return null
        dictionary[q]?.let { return GarbageResult(q, it, q) }
        val exact = dictionary.entries.firstOrNull { it.key.contains(q) || q.contains(it.key) }
        if (exact != null) return GarbageResult(q, exact.value, exact.key)
        return null
    }

    fun suggest(query: String, limit: Int = 6): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return dictionary.keys.take(limit)
        return dictionary.keys.filter { key ->
            key.any { ch -> q.contains(ch) } || q.any { ch -> key.contains(ch) }
        }.take(limit)
    }

    fun categoryHint(category: GarbageCategory): String = when (category) {
        GarbageCategory.RECYCLABLE -> "适宜回收循环利用的废弃物，投放前尽量保持清洁干燥。"
        GarbageCategory.HAZARDOUS -> "含有对人体健康或自然环境有害的物质，需单独投放。"
        GarbageCategory.KITCHEN -> "易腐烂的生物质生活废弃物，投放前请沥干水分。"
        GarbageCategory.DRY -> "除以上三类之外的其他生活废弃物。"
    }
}
