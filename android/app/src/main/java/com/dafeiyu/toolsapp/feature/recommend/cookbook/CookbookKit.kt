package com.dafeiyu.toolsapp.feature.recommend.cookbook

/** 菜谱（空态文案有证据；菜谱数据为本地内置推断实现）。 */
object CookbookKit {
    const val TITLE = "菜谱大全"
    val TABS = listOf("今日热门", "本周热门", "本月热门", "我的收藏")
    const val EMPTY_FAVORITE = "未收藏任何菜谱"
    const val EMPTY_FAVORITE_TIP = "去看看有什么喜欢的菜吧"
    const val EMPTY_LIST = "暂无菜谱"
    const val FAVORITE = "收藏"
    const val FAVORITED = "已收藏"

    data class Recipe(
        val id: Int,
        val title: String,
        val desc: String,
        val minutes: Int,
        val difficulty: String,
        val ingredients: List<String>,
        val steps: List<String>,
        val week: Boolean,
        val month: Boolean,
    )

    val RECIPES = listOf(
        Recipe(
            1, "番茄炒蛋", "酸甜下饭，十分钟搞定的国民菜", 10, "简单",
            listOf("番茄 2 个", "鸡蛋 3 个", "盐 少许", "糖 1 小勺", "葱花 适量"),
            listOf(
                "番茄切块，鸡蛋加少许盐打散。",
                "热油炒蛋至刚凝固盛出。",
                "下番茄炒出汁，加糖和盐。",
                "倒回鸡蛋翻匀，撒葱花出锅。",
            ),
            week = true, month = true,
        ),
        Recipe(
            2, "可乐鸡翅", "零失败甜咸口味，孩子最爱", 25, "简单",
            listOf("鸡翅中 8 个", "可乐 330ml", "生抽 2 勺", "姜片 3 片", "料酒 1 勺"),
            listOf(
                "鸡翅两面划刀，冷水加料酒焯水。",
                "热锅煎至两面金黄。",
                "倒入可乐与生抽，放姜片。",
                "中小火收汁至浓稠。",
            ),
            week = true, month = true,
        ),
        Recipe(
            3, "蒜蓉西兰花", "清爽少油，配饭配面都合适", 12, "简单",
            listOf("西兰花 1 颗", "蒜 4 瓣", "盐 少许", "蚝油 1 勺"),
            listOf(
                "西兰花切小朵，盐水浸泡 10 分钟。",
                "沸水加少许油焯 1 分钟捞出。",
                "爆香蒜末，下西兰花大火翻炒。",
                "加蚝油和盐调味即可。",
            ),
            week = true, month = false,
        ),
        Recipe(
            4, "红烧肉", "慢炖出胶质，入口即化", 70, "中等",
            listOf("五花肉 500g", "冰糖 20g", "生抽 2 勺", "老抽 1 勺", "八角 2 颗", "姜片 4 片"),
            listOf(
                "五花肉切块，冷水下锅焯水。",
                "小火炒糖色至枣红。",
                "下肉块裹匀糖色，加生抽老抽。",
                "加热水和香料，小火炖 50 分钟。",
                "大火收汁至油亮。",
            ),
            week = false, month = true,
        ),
        Recipe(
            5, "酸辣土豆丝", "脆爽开胃，刀工是关键", 15, "中等",
            listOf("土豆 2 个", "干辣椒 4 个", "白醋 2 勺", "花椒 10 粒", "盐 少许"),
            listOf(
                "土豆切细丝，清水冲去淀粉。",
                "热油爆香花椒和干辣椒。",
                "下土豆丝大火快炒。",
                "沿锅边淋醋，加盐出锅。",
            ),
            week = true, month = true,
        ),
        Recipe(
            6, "香菇滑鸡", "蒸出来的嫩滑，少油烟", 30, "简单",
            listOf("鸡腿肉 2 个", "干香菇 6 朵", "蚝油 1 勺", "淀粉 1 勺", "姜丝 适量"),
            listOf(
                "香菇泡发切片，鸡腿去骨切块。",
                "加蚝油、淀粉、姜丝抓匀腌 15 分钟。",
                "铺上香菇，水开上锅蒸 15 分钟。",
                "出锅撒葱花。",
            ),
            week = false, month = true,
        ),
        Recipe(
            7, "皮蛋瘦肉粥", "暖胃早餐，绵密顺滑", 45, "简单",
            listOf("大米 1 杯", "皮蛋 2 个", "瘦肉 100g", "姜丝 适量", "盐 少许"),
            listOf(
                "大米洗净冷冻 1 小时更易开花。",
                "水开下米，小火煮 30 分钟。",
                "下腌好的肉丝和皮蛋丁。",
                "再煮 8 分钟，加盐和姜丝。",
            ),
            week = false, month = true,
        ),
        Recipe(
            8, "凉拌黄瓜", "三分钟上桌的解腻小菜", 5, "简单",
            listOf("黄瓜 2 根", "蒜 3 瓣", "生抽 2 勺", "香醋 1 勺", "香油 几滴"),
            listOf(
                "黄瓜拍裂切段。",
                "加盐腌 3 分钟倒掉汁水。",
                "蒜末、生抽、香醋、香油调汁。",
                "拌匀即可。",
            ),
            week = true, month = false,
        ),
        Recipe(
            9, "糖醋排骨", "外酥里嫩，酸甜挂汁", 40, "中等",
            listOf("小排 500g", "冰糖 25g", "香醋 3 勺", "生抽 2 勺", "料酒 1 勺"),
            listOf(
                "排骨焯水沥干。",
                "煎至表面微黄。",
                "加冰糖炒化，倒醋和生抽。",
                "加水没过排骨，小火 25 分钟。",
                "大火收汁裹匀。",
            ),
            week = false, month = false,
        ),
        Recipe(
            10, "虾仁滑蛋", "嫩到颤抖，几分钟的硬菜", 12, "简单",
            listOf("虾仁 150g", "鸡蛋 4 个", "牛奶 2 勺", "盐 少许", "白胡椒 少许"),
            listOf(
                "虾仁加盐和白胡椒腌 5 分钟。",
                "鸡蛋加牛奶打散。",
                "虾仁滑炒变色盛出。",
                "小火倒蛋液，半凝固时拌入虾仁。",
            ),
            week = true, month = true,
        ),
        Recipe(
            11, "冬瓜排骨汤", "清淡鲜甜，煲一锅喝两天", 60, "简单",
            listOf("排骨 400g", "冬瓜 300g", "姜片 3 片", "枸杞 10 粒", "盐 少许"),
            listOf(
                "排骨焯水洗净。",
                "加姜片和足量水，小火炖 40 分钟。",
                "下冬瓜块再炖 15 分钟。",
                "加盐和枸杞出锅。",
            ),
            week = false, month = false,
        ),
        Recipe(
            12, "葱油拌面", "深夜一碗，葱香四溢", 20, "简单",
            listOf("面条 200g", "小葱 1 把", "生抽 2 勺", "老抽 1 勺", "糖 1 勺"),
            listOf(
                "小葱切段，冷油下锅小火熬至焦黄。",
                "捞出葱段，加生抽、老抽、糖煮开。",
                "面条煮熟捞出。",
                "淋葱油酱汁拌匀。",
            ),
            week = true, month = false,
        ),
    )

    fun listFor(tab: Int): List<Recipe> = when (tab) {
        0 -> RECIPES.take(8)
        1 -> RECIPES.filter { it.week }
        2 -> RECIPES.filter { it.month }
        else -> emptyList()
    }
}
