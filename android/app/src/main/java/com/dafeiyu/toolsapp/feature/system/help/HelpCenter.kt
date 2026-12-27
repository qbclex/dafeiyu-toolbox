package com.dafeiyu.toolsapp.feature.system.help

/**
 * 帮助中心 —— 围绕大肥鱼工具箱自身的常见问题。
 *
 * 反馈入口只保留官方交流群（@群主）与版权邮箱，不再保留仓库地址、
 * 下载收集表、评论区私信之类的旧入口。
 */
data class HelpEntry(
    val category: String,
    val question: String,
    val answer: String,
)

object HelpCenter {
    const val CATEGORY_FAQ = "常见问题"
    const val CATEGORY_INFRINGEMENT = "侵权和违规内容处理"

    /** 版权联系邮箱。 */
    const val CONTACT_EMAIL = "qbcle@outlook.com"

    val entries: List<HelpEntry> = listOf(
        HelpEntry(
            CATEGORY_FAQ,
            "为什么在大肥鱼内下载的东西找不到？",
            "打开「设置 › 通用 › 下载管理」即可统一查看各工具保存的文件：" +
                "Download/大肥鱼（文本、PDF、安装包等导出文件）、Music/大肥鱼工具箱（音乐下载）、" +
                "Pictures/大肥鱼（拼图与画板导出的图片）、Pictures/大肥鱼工具箱（鲸鱼小屋截图），" +
                "首次进入按提示授权文件夹或媒体读取权限即可。",
        ),
        HelpEntry(
            CATEGORY_FAQ,
            "安装时提示“安全模式提醒 / 未验证应用”怎么办？",
            "这是手机系统安装器（常见于荣耀、华为）对未上架应用商店的 APK 给出的提示，应用本身无法绕过，可以按下面步骤处理：\n" +
                "1. 荣耀：打开「应用市场 › 我的 › 安全检测 › 右上角设置」，关闭“安全模式”或对检测结果选择忽略，再重新安装；\n" +
                "2. 华为：打开「手机管家 › 病毒查杀」右上角设置，关闭“应用市场安全检测 / 外部来源应用检查”；\n" +
                "3. 临时办法：安装过程中先关闭网络，装好后再恢复网络。\n" +
                "安装包由作者统一构建，请只从官方渠道下载。",
        ),
        HelpEntry(
            CATEGORY_FAQ,
            "为什么大肥鱼安装时会报毒 / 提示风险 / 无法安装？",
            "大肥鱼是个人维护的第三方工具箱，功能来自公开接口与开源项目，没有上架应用市场，" +
                "部分机型的安全策略会给出风险提示。如遇无法安装，可参考上一条“安全模式提醒”的处理办法，" +
                "或在安装过程中暂时关闭网络，装好再恢复。安装包由作者统一构建，请只从官方渠道获取。",
        ),
        HelpEntry(
            CATEGORY_FAQ,
            "为什么有的功能加载失败、提示服务器连接失败？",
            "工具的数据多来自公开接口，偶尔会遇到服务维护、限流或接口失效。" +
                "多次重试仍不可用时，请加入官方交流群 @群主 反馈，会在后续版本修复或替换数据源。",
        ),
        HelpEntry(
            CATEGORY_FAQ,
            "大肥鱼是否免费使用？",
            "大肥鱼的初衷就是做一款长期免费、功能尽量全的工具箱，不设付费墙。" +
                "如果你是通过第三方付费购买的，请尽快联系退款。想要的功能可以在官方交流群 @群主 留言。",
        ),
        HelpEntry(
            CATEGORY_FAQ,
            "怎么反馈问题、催更或者要新功能？",
            "请在官方交流群 @群主，附上机型、系统版本、大肥鱼版本号与复现步骤，" +
                "我会逐条看。",
        ),
        HelpEntry(
            CATEGORY_INFRINGEMENT,
            "大肥鱼内的功能侵权或违规怎么处理？",
            "大肥鱼的功能数据多来自公开接口、开源项目与用户投稿，难免可能触及您或贵司的权益，对此深感抱歉。" +
                "请发送邮件至 $CONTACT_EMAIL 说明具体功能与权利证明，" +
                "会在收到邮件后的一个工作周内完成下架或整改。",
        ),
        HelpEntry(
            CATEGORY_INFRINGEMENT,
            "想举报某个工具的内容问题？",
            "请把工具名称、截图与问题描述发送到 $CONTACT_EMAIL，或加入官方交流群 @群主。" +
                "核实后会尽快处理，涉及违法违规内容的会直接移除。",
        ),
    )

    val categories: List<String> = listOf(CATEGORY_FAQ, CATEGORY_INFRINGEMENT)

    fun byCategory(category: String): List<HelpEntry> = entries.filter { it.category == category }
}
