package com.dafeiyu.toolsapp.feature.culture.study

/** 学习中心的数据：科目、免登录资源、常用公式。 */
object StudyKit {
    const val TITLE = "学习"
    const val PREFS = "study_hub"

    const val KEY_TODO = "todo"
    const val KEY_SUBJECT = "focus_subject"

    /** 专注科目（也是自习室的常见去处）。 */
    val SUBJECTS = listOf("自习", "图书馆", "课程", "阅读", "刷题")

    data class Res(val name: String, val desc: String, val url: String, val tag: String)

    /**
     * 免登录就能用的学习资源，按用途分组。
     * 都直接跳系统浏览器 / 内置浏览，不需要账号。
     */
    val RESOURCES: List<Res> = listOf(
        Res("国家智慧教育平台", "从小学到职教的国家级课程", "https://www.smartedu.cn/", "课程"),
        Res("中国大学MOOC", "国内高校慕课，可免费旁听", "https://www.icourse163.org/", "课程"),
        Res("学堂在线", "清华发起的慕课平台", "https://www.xuetangx.com/", "课程"),
        Res("网易公开课", "TED、名校公开课合集", "https://open.163.com/", "课程"),
        Res("MIT 公开课", "MIT OpenCourseWare 全课程", "https://ocw.mit.edu/", "课程"),
        Res("可汗学院", "从算术到微积分的分步讲解", "https://zh.khanacademy.org/", "课程"),
        Res("OpenStax", "开源大学教材，可在线读", "https://openstax.org/", "教材"),
        Res("国家哲社文献中心", "免费下载人文社科论文", "https://www.ncpssd.org/", "文献"),
        Res("中国国家图书馆", "馆藏检索与数字资源", "https://www.nlc.cn/", "文献"),
        Res("中国知网", "期刊论文检索（部分免费）", "https://www.cnki.net/", "文献"),
        Res("万方数据", "学位论文与期刊", "https://www.wanfangdata.com.cn/", "文献"),
        Res("GeoGebra", "函数、几何、统计可视化", "https://www.geogebra.org/", "工具"),
        Res("Desmos", "在线函数绘图计算器", "https://www.desmos.com/calculator", "工具"),
        Res("WolframAlpha", "符号计算与解题步骤", "https://www.wolframalpha.com/", "工具"),
        Res("剑桥词典", "英英释义与例句发音", "https://dictionary.cambridge.org/", "语言"),
        Res("有道词典", "中英互译与例句", "https://www.youdao.com/", "语言"),
        Res("百词斩每日一句", "每天一句英文精读", "https://learn.baicizhan.com/", "语言"),
        Res("B站学习区", "按关键词找课程与讲解", "https://search.bilibili.com/all?keyword=%E5%AD%A6%E4%B9%A0", "视频"),
        Res("北京大学公开课", "北大公开课与讲座", "https://opencourse.pku.edu.cn/", "课程"),
        Res("Wikibooks", "开源教科书，中文可读", "https://zh.wikibooks.org/", "教材"),
    )

    data class Formula(val title: String, val body: String)

    /** 高数常用公式：考前扫一眼那种。 */
    val FORMULAS: List<Formula> = listOf(
        Formula("等价无穷小", "x→0：sinx~x，tanx~x，arcsinx~x，arctanx~x，ln(1+x)~x，eˣ−1~x，1−cosx~x²/2"),
        Formula("洛必达法则", "lim f/g = lim f′/g′（0/0 或 ∞/∞ 型，且导数比的极限存在）"),
        Formula("导数定义", "f′(x) = lim[h→0] (f(x+h)−f(x))/h"),
        Formula("乘积求导", "(fg)′ = f′g + fg′"),
        Formula("商求导", "(f/g)′ = (f′g − fg′)/g²"),
        Formula("复合函数求导", "dy/dx = (dy/du)(du/dx)"),
        Formula("莱布尼茨公式", "(uv)⁽ⁿ⁾ = Σ C(n,k) u⁽ᵏ⁾ v⁽ⁿ⁻ᵏ⁾"),
        Formula("eˣ 的泰勒展开", "eˣ = 1 + x + x²/2! + … + xⁿ/n! + …"),
        Formula("sinx 的泰勒展开", "sinx = x − x³/3! + x⁵/5! − …"),
        Formula("cosx 的泰勒展开", "cosx = 1 − x²/2! + x⁴/4! − …"),
        Formula("ln(1+x) 展开", "ln(1+x) = x − x²/2 + x³/3 − …（−1<x≤1）"),
        Formula("二项式展开", "(1+x)^α = 1 + αx + α(α−1)x²/2! + …"),
        Formula("牛顿-莱布尼茨", "∫[a,b] f(x)dx = F(b) − F(a)"),
        Formula("分部积分", "∫u dv = uv − ∫v du"),
        Formula("定积分中值", "∫[a,b] f(x)dx = f(ξ)(b−a)，ξ∈[a,b]"),
        Formula("旋转体体积", "Vₓ = π∫[a,b] f²(x)dx；Vᵧ = 2π∫[a,b] x·f(x)dx"),
        Formula("平面曲线弧长", "L = ∫[a,b] √(1 + y′²) dx"),
        Formula("曲率", "κ = |y″| / (1 + y′²)^(3/2)"),
        Formula("全微分", "dz = (∂z/∂x)dx + (∂z/∂y)dy"),
        Formula("方向导数", "∂f/∂l = ∇f · e₁"),
        Formula("梯度", "grad f = ∇f = (∂f/∂x, ∂f/∂y, ∂f/∂z)"),
        Formula("散度", "div A = ∂P/∂x + ∂Q/∂y + ∂R/∂z"),
        Formula("旋度", "rot A = ∇ × A"),
        Formula("格林公式", "∮L Pdx + Qdy = ∬D (∂Q/∂x − ∂P/∂y) dxdy"),
        Formula("高斯公式", "∯Σ A·n dS = ∭Ω div A dV"),
        Formula("斯托克斯公式", "∮L A·dr = ∬Σ (∇×A)·n dS"),
    )
}
