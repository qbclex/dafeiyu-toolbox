package com.dafeiyu.toolsapp.feature.inspire

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/**
 * 文案灵感 —— 证据来自 `zh4` 功能目录与 `ndd` / `sv5` / `ey5` / `zi4` 网络分发。
 * 7 个有导航路由的屏 + 13 个目录内 ApiDialog 条目。
 */
object InspireKit {
    const val WENAN_URL = "https://wenan.nkwan.cn/index/oneword/wninfo?key="
    const val POETRY_URL = "https://v1.jinrishici.com/rensheng.txt"
    const val HITOKOTO_URL = "https://api.pearapi.ai/api/hitokoto/"
    const val SUPERPOWER_URL = "https://api.pearapi.ai/api/superpower"

    const val LOADING = "加载中…"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"
    const val REFRESH = "刷新"
    const val COPY = "复制"
    const val COPIED = "已复制"

    /** 目录里只有 ApiDialog 动作、没有导航路由的 13 项（URL 均取自 `zh4` / `zi4`）。 */
    data class DialogFeature(val title: String, val desc: String, val url: String)

    val DIALOG_FEATURES: List<DialogFeature> = listOf(
        DialogFeature("随机人设", "随机人设生成", "https://api.kuleu.com/api/suiji_renshe"),
        DialogFeature("随机彩虹屁", "随机彩虹屁生成", "https://api.pearapi.ai/api/caihongpi/"),
        DialogFeature("舔狗日记", "舔狗日记生成", "https://openapi.dwo.cc/api/dogs"),
        DialogFeature("毒鸡汤", "毒鸡汤生成", "https://api.pearapi.ai/api/dujitang"),
        DialogFeature("冷笑话", "冷笑话生成", "https://api.pearapi.ai/api/jdyl/xiaohua.php"),
        DialogFeature("渣男语录", "渣男语录生成", "https://api.pearapi.ai/api/random/zhanan?type=json"),
        DialogFeature("弱智吧", "弱智吧段子", "https://api.pearapi.ai/api/ruozhiba/"),
        DialogFeature("脑筋急转弯", "脑筋急转弯", "https://api.pearapi.ai/api/brainteasers/"),
        DialogFeature("诗经", "诗经一句", "http://api.yujn.cn/api/shijing.php?"),
        DialogFeature("宋词", "宋词一句", "http://api.yujn.cn/api/szz.php?"),
        DialogFeature("原神语录", "原神语录", "http://api.yujn.cn/api/ysyl.php?"),
        DialogFeature("温柔语录", "温柔语录", "http://api.yujn.cn/api/wenrou.php?"),
        DialogFeature("每日一句", "每日一句", "https://uapis.cn/api/v1/saying"),
    )

    val DIALOG_TITLES: List<String> = DIALOG_FEATURES.map { it.title }

    /** 从 PearAPI 一类接口里尽量取出正文字段。 */
    fun extractText(body: String): String? {
        val raw = body.trim()
        if (raw.isEmpty()) return null
        val candidates = mutableListOf<String>()
        fun walk(value: Any?) {
            when (value) {
                is JSONObject -> {
                    for (key in listOf("hitokoto", "text", "content", "sentence", "data", "msg", "message")) {
                        val v = value.opt(key)
                        if (v is String && v.isNotBlank()) candidates += v
                        else if (v is JSONObject || v is JSONArray) walk(v)
                    }
                }
                is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i))
            }
        }
        runCatching { walk(JSONObject(raw)) }
        if (candidates.isEmpty()) runCatching { walk(JSONArray(raw)) }
        return candidates.firstOrNull { it.length >= 2 && it != "success" && it != "ok" }
            ?: raw.takeIf { !it.startsWith("{") && !it.startsWith("[") }
    }

    // ---------------- 故事骰子 ----------------

    data class DiceSlot(val label: String, val faces: List<String>)

    val STORY_DICE: List<DiceSlot> = listOf(
        DiceSlot("角色", listOf("失忆的邮差", "夜班书店老板", "退役的杂技演员", "会修表的外卖员", "沉默的灯塔看守", "逃亡的调香师")),
        DiceSlot("地点", listOf("凌晨四点的旧车站", "下沉的地铁站台", "海边废弃的售票亭", "三十三层的便利店", "雨天的天台", "只在雾里出现的巷子")),
        DiceSlot("物件", listOf("一封没有地址的信", "停在 3:07 的手表", "一把生锈的钥匙", "一张重复出现的照片", "半瓶没标签的药", "录着杂音的老磁带")),
        DiceSlot("目标", listOf("找回被删掉的记忆", "把东西交到正确的人手里", "阻止一场还没发生的告别", "弄清楚谁在替自己生活", "兑现十年前的承诺", "在日出前离开这座城")),
        DiceSlot("变故", listOf("同一个人以两种身份出现", "所有时钟同时停住", "手机收到来自明天的消息", "唯一的出口被人锁上", "认识的人集体忘记了某件事", "广播开始念出你的名字")),
    )

    const val STORY_INCOMPLETE = "故事提示尚未完整，请重新掷骰。"

    fun rollSlot(slot: DiceSlot, random: Random): String = slot.faces.random(random)

    fun storyPrompt(values: List<String>): String {
        if (values.size < STORY_DICE.size) return STORY_INCOMPLETE
        return buildString {
            append("虚构故事创作提示\n\n")
            STORY_DICE.forEachIndexed { i, slot ->
                append(slot.label).append("：").append(values[i]).append("\n")
            }
            append("\n试着写下主角的第一个选择，以及这个选择必须付出的代价。\n")
            append("（离线随机灵感，不是 AI 生成的长篇故事）")
        }
    }

    // ---------------- 梗名生成器 ----------------

    val MEME_PREFIX: List<String> = listOf("电子", "赛博", "脆皮", "显眼", "社恐", "嘴硬", "躺平", "人间", "恋爱", "职场")
    val MEME_MIDDLE: List<String> = listOf("大", "小", "野生", "资深", "见习", "失业", "快乐", "悲伤")
    val MEME_SUFFIX: List<String> = listOf("榨汁机", "缝合怪", "观察员", "修补匠", "显眼包", "巡逻队长", "气氛组", "问题儿童")

    fun memeName(random: Random = Random.Default): String =
        MEME_PREFIX.random(random) + MEME_MIDDLE.random(random) + MEME_SUFFIX.random(random)

    // ---------------- 中文胡言乱语 ----------------

    private const val GIBBERISH_HEAD = "天地玄黄宇宙洪荒日月盈昃辰宿列张寒来暑往秋收冬藏闰余成岁律吕调阳云腾致雨露结为霜金生丽水玉出昆冈剑号巨阙珠称夜光"
    private const val GIBBERISH_TAIL = "之乎者也矣焉哉其而且以于乃则故若夫盖唯诚哉斯言妙不可言"

    fun gibberish(length: Int = 60, random: Random = Random.Default): String {
        if (length <= 0) return ""
        return buildString {
            repeat(length) {
                val pool = if (random.nextInt(10) < 8) GIBBERISH_HEAD else GIBBERISH_TAIL
                append(pool.random(random))
            }
        }
    }

    // ---------------- 流光笺 ----------------

    data class Note(val id: String, val title: String, val body: String, val image: String?)

    /** 接口按 key 返回图文字段；`key` 语义未在上层找到枚举，这里使用可核验的查询键。 */
    fun wenanUrl(key: String = "6"): String = WENAN_URL + key

    fun parseNotes(body: String): List<Note> {
        val root = runCatching { JSONObject(body.trim()) }.getOrNull() ?: return emptyList()
        val list = root.optJSONArray("data") ?: root.optJSONArray("list") ?: return emptyList()
        val out = mutableListOf<Note>()
        for (i in 0 until list.length()) {
            val o = list.optJSONObject(i) ?: continue
            val text = pick(o, "content", "text", "oneword", "message", "title")
            if (text.isNullOrBlank()) continue
            out += Note(
                id = pick(o, "id", "wid", "key") ?: i.toString(),
                title = pick(o, "title", "name", "author") ?: "流光笺",
                body = text,
                image = pick(o, "image", "img", "pic", "thumbnail", "cover")?.let(::httpsUrl),
            )
        }
        return out
    }

    private fun pick(o: JSONObject, vararg keys: String): String? {
        for (k in keys) {
            val v = o.optString(k, "")
            if (v.isNotBlank() && v != "null") return v
        }
        return null
    }

    fun httpsUrl(url: String): String = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("http://") -> "https://" + url.removePrefix("http://")
        else -> url
    }

    /** 离线兜底文案（接口异常时仍可浏览）。 */
    val FALLBACK_NOTES: List<Note> = listOf(
        Note("f1", "关于慢下来", "把日子过成一条缓慢的河，允许石头、落叶和偶尔的迟疑经过。", null),
        Note("f2", "关于远方", "远方不是地图上的一个点，是你终于愿意出发的那一秒。", null),
        Note("f3", "关于独处", "独处不是被世界遗漏，而是暂时把世界调成静音。", null),
        Note("f4", "关于遗憾", "遗憾像旧毛衣的线头，越扯越长，但衣服依然可以穿。", null),
        Note("f5", "关于喜欢", "喜欢是看见一朵云，第一反应是拍下来给某个人。", null),
        Note("f6", "关于勇气", "勇气不是不害怕，是害怕的时候仍然把脚往前挪了一寸。", null),
    )

    // ---------------- 诗词一言 ----------------

    fun parsePoetry(body: String): List<String> =
        body.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

    // ---------------- 本地兜底 ----------------

    val FALLBACK_POWERS: List<String> = listOf(
        "让任意一杯凉咖啡重新变热",
        "听懂猫在凌晨三点讨论的议题",
        "把没说出口的话折成纸飞机",
        "在梦里记住第二天要背的单词",
        "让地铁恰好在你到站台时进站",
        "瞬间判断出西瓜甜不甜",
    )

    val FALLBACK_HITOKOTO: List<String> = listOf(
        "愿你在被打击时，记起你的珍贵，抵抗恶意。",
        "所有的故事都会有结局，但生活不会。",
        "把今天过好，就是对明天最稳的承诺。",
        "不是所有的鱼都生活在同一片海里。",
    )
}
