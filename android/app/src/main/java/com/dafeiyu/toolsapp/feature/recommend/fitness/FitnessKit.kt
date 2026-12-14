package com.dafeiyu.toolsapp.feature.recommend.fitness

/** 健身计划（仅标题有证据，动作库为本地内置推断实现）。 */
object FitnessKit {
    const val TITLE = "健身计划"
    const val START = "开始训练"
    const val STOP = "结束训练"
    const val DONE = "训练完成，干得漂亮"
    const val REST = "休息一下"

    data class Exercise(val name: String, val seconds: Int, val tip: String)
    data class Plan(val title: String, val subtitle: String, val items: List<Exercise>) {
        val minutes: Int get() = (items.sumOf { it.seconds } + 59) / 60
    }

    val PLANS = listOf(
        Plan(
            "晨间唤醒", "7 分钟 · 全身激活",
            listOf(
                Exercise("开合跳", 40, "落地轻一点，膝盖微屈"),
                Exercise("高抬腿", 40, "手臂前后摆动带动节奏"),
                Exercise("徒手深蹲", 45, "臀部向后，膝盖对齐脚尖"),
                Exercise("跪姿俯卧撑", 40, "身体呈一条直线"),
                Exercise("站姿体前屈", 30, "放松下背与腘绳肌"),
            ),
        ),
        Plan(
            "核心燃脂", "10 分钟 · 腹部与心肺",
            listOf(
                Exercise("平板支撑", 45, "收紧腹部，别塌腰"),
                Exercise("仰卧卷腹", 40, "下巴微收，肩胛离地即可"),
                Exercise("俄罗斯转体", 40, "转动躯干而不是甩手臂"),
                Exercise("登山跑", 45, "臀部别翘太高"),
                Exercise("侧平板（左右）", 60, "支撑侧髋部抬起"),
            ),
        ),
        Plan(
            "下肢塑形", "12 分钟 · 腿臀训练",
            listOf(
                Exercise("深蹲", 45, "下蹲到大腿接近平行"),
                Exercise("箭步蹲（左右）", 60, "前膝不超过脚尖"),
                Exercise("臀桥", 45, "顶点夹紧臀肌停一秒"),
                Exercise("靠墙静蹲", 45, "大腿与地面平行"),
                Exercise("提踵", 40, "慢起慢落"),
            ),
        ),
        Plan(
            "上肢紧致", "10 分钟 · 胸肩背",
            listOf(
                Exercise("标准俯卧撑", 45, "肘部约 45 度打开"),
                Exercise("派克俯卧撑", 40, "臀部抬高，压向头部方向"),
                Exercise("俯身 W 字伸展", 40, "肩胛骨向中间收"),
                Exercise("桌式臂屈伸", 45, "肘部向后弯，别外翻"),
                Exercise("肩部环绕", 30, "小幅度慢速绕环"),
            ),
        ),
        Plan(
            "办公室拉伸", "6 分钟 · 久坐放松",
            listOf(
                Exercise("颈部侧屈（左右）", 40, "耳朵靠向肩膀，别耸肩"),
                Exercise("扩胸伸展", 40, "双手背后交握向下压"),
                Exercise("坐姿转体（左右）", 40, "手扶椅背带动胸椎"),
                Exercise("手腕与前臂拉伸", 30, "手掌向下轻压"),
                Exercise("站姿小腿拉伸（左右）", 40, "后脚跟着地"),
            ),
        ),
        Plan(
            "睡前放松", "8 分钟 · 助眠呼吸",
            listOf(
                Exercise("猫牛式", 45, "配合呼吸缓慢起伏"),
                Exercise("婴儿式", 45, "臀部坐向脚跟，额头贴地"),
                Exercise("仰卧扭转（左右）", 60, "肩膀尽量贴地"),
                Exercise("靠墙抬腿", 60, "腿部血液回流放松"),
                Exercise("腹式呼吸", 60, "吸气 4 秒，呼气 6 秒"),
            ),
        ),
    )
}
