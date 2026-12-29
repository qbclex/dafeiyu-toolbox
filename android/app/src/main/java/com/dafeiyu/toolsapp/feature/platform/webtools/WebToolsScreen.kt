package com.dafeiyu.toolsapp.feature.platform.webtools

import androidx.compose.runtime.Composable
import com.dafeiyu.toolsapp.feature.platform.web.SiteHubScreen
import com.dafeiyu.toolsapp.feature.platform.web.WebSite

/** 网页工具聚合：华缘社工具聚合筛选出的在线实用工具站。 */
object WebToolsKit {
    const val TITLE = "网页工具"
    const val SUBTITLE = "在线工具箱 · 图床 · AI · 处理工具，应用内直接使用"
    val SITES: List<WebSite> = listOf(
        WebSite("一个木函", "小而全的在线工具箱", "https://ol.woobx.cn/", "工具箱"),
        WebSite("即时工具", "500+ 在线小工具", "https://www.67tool.com/", "工具箱"),
        WebSite("在线工具", "tool.lu 常用在线工具", "https://tool.lu/", "工具箱"),
        WebSite("菜鸟工具", "编程与通用工具", "https://www.jyshare.com/", "工具箱"),
        WebSite("刘明野工具箱", "程序员实用工具", "https://tools.liumingye.cn/", "工具箱"),
        WebSite("记磊工具箱", "在线小工具合集", "https://tools.ly522.com/", "工具箱"),
        WebSite("AI工具集", "AI 应用导航与测评", "https://ai-bot.cn/", "AI"),
        WebSite("通义千问", "阿里 AI 助手", "https://www.qianwen.com/", "AI"),
        WebSite("文心一言", "百度 AI 助手", "https://wenxin.baidu.com/", "AI"),
        WebSite("DeepSeek", "深度求索 AI 助手", "https://chat.deepseek.com/", "AI"),
        WebSite("Kimi", "月之暗面 AI 助手", "https://www.kimi.com/", "AI"),
        WebSite("腾讯混元", "腾讯 AI 助手", "https://hunyuan.tencent.com/", "AI"),
        WebSite("讯飞星火", "科大讯飞 AI 助手", "https://xinghuo.xfyun.cn/desk", "AI"),
        WebSite("知乎直答", "知乎 AI 问答", "https://zhida.zhihu.com/", "AI"),
        WebSite("椒图AI", "中文 AI 修图与设计", "https://www.jiaotuai.cn/", "AI"),
        WebSite("跟哈工具", "办公在线工具", "https://www.genha.com/", "工具箱"),
        WebSite("奇迹秀工具箱", "设计资源与工具", "https://www.qijishow.com/down/index.html", "工具箱"),
        WebSite("爱资料工具", "在线工具合集", "https://www.toolnb.com/", "工具箱"),
        WebSite("潮运营", "新媒体运营工具", "https://www.chaoyunying.com/", "运营"),
        WebSite("聚合图床", "免费图床外链", "https://www.superbed.cn/", "图床"),
        WebSite("水印宝", "在线图片加水印", "https://watermark.chiloh.cn/", "图片"),
        WebSite("马克配音", "文字转语音配音", "https://ttsmaker.cn/", "配音"),
        WebSite("临时邮箱", "一次性临时邮箱", "https://www.mohmal.com/zh", "邮箱"),
        WebSite("短视频去水印", "视频去水印接口", "https://api.spapi.cn/", "视频"),
        WebSite("电子书格式转换", "转 EPUB/MOBI/PDF", "https://toepub.com/zh/", "文档"),
        WebSite("医药信息查询", "药品与疾病查询", "https://www.dayi.org.cn/", "健康"),
        WebSite("iFixit修理手册", "数码设备拆解维修", "https://zh.ifixit.com/", "维修"),
        WebSite("空气投递", "跨设备文件传输", "https://www.airportal.cn/", "传输"),
        WebSite("易传", "局域网文件快传", "https://easychuan.cn/", "传输"),
        WebSite("刘明野剪切板", "跨设备剪切板同步", "https://paste.liumingye.cn/", "效率"),
        WebSite("Ping 工具", "多地节点延迟检测", "https://antping.com/ping", "网络"),
        WebSite("菠萝短链", "在线短链生成", "https://www.boluo.link/", "效率"),
        WebSite("病毒扫描", "Jotti 多引擎在线查毒", "https://virusscan.jotti.org/", "安全"),
    )
}

@Composable
fun WebToolsScreen(onBack: () -> Unit) {
    SiteHubScreen(
        title = WebToolsKit.TITLE,
        subtitle = WebToolsKit.SUBTITLE,
        sites = WebToolsKit.SITES,
        onBack = onBack,
    )
}
