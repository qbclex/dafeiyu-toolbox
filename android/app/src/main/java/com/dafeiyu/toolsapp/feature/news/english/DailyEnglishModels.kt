package com.dafeiyu.toolsapp.feature.news.english

import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 每日英语 —— 词霸每日一句（`open.iciba.com/dsapi`）。
 *
 * 原 v101 使用的百词斩 `learn.baicizhan.com/api/activity/sentence/list`
 * 现已在服务端强制要求 accessToken（返回 code -10086），导致工具永远空白。
 * 这里换成无需鉴权、可按日期回溯的公开每日一句接口，并内置本地兜底句库，
 * 保证无网络时工具依然有内容、加载不卡住。
 */
object DailyEnglishKit {
    data class Sentence(
        val id: Long,
        val date: Long,
        val background: String,
        val en: String,
        val cn: String,
        val source: String,
    )

    const val TITLE = "每日英语"
    const val BACKGROUND = "每日英语背景"
    const val LIST_URL = "https://open.iciba.com/dsapi/?date="
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val LOADING = "加载中..."
    const val MORE = "加载更多"
    const val NO_MORE = "没有更多了"

    /** 单批取几天；并发请求，网络好时 1 秒内返回。 */
    const val PAGE_SIZE = 5

    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    private val showFmt = SimpleDateFormat("yyyy.MM.dd", Locale.CHINA)

    /** dayOffset=0 是今天，1 是昨天，依此类推。带唯一参数避免并发请求被缓存成同一条。 */
    fun dateUrl(dayOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -dayOffset)
        return LIST_URL + dayFmt.format(cal.time) + "&_=" + dayOffset
    }

    /** 兼容旧签名：POST body 已不再需要，返回当天日期串。 */
    fun requestBody(lastId: Long?): String = dayFmt.format(Calendar.getInstance().time)

    /** 解析单日 dsapi 响应。content=英文，note=中文，caption=出处。 */
    fun parse(payload: String): Sentence? = runCatching {
        val o = JSONObject(payload)
        val en = o.optString("content", "").trim()
        if (en.isEmpty()) return null
        val dateline = o.optString("dateline", "")
        val millis = runCatching { dayFmt.parse(dateline)?.time ?: 0L }.getOrDefault(0L)
        val cn = o.optString("note", "").ifBlank { o.optString("translation", "") }
        Sentence(
            id = o.optString("sid", "0").toLongOrNull() ?: 0L,
            date = millis,
            background = o.optString("picture", ""),
            en = en,
            cn = cn.trim(),
            source = o.optString("caption", "词霸每日一句").ifBlank { "词霸每日一句" },
        )
    }.getOrNull()

    /** 并发拉取连续若干天；单日失败不影响其它天，并按英文去重。 */
    suspend fun loadDays(offset: Int, count: Int): List<Sentence> = withContext(Dispatchers.IO) {
        (offset until offset + count)
            .map { d ->
                async {
                    NewsNet.get(dateUrl(d), readTimeoutMs = 6_000)
                        .getOrNull()
                        ?.let { parse(it) }
                }
            }
            .awaitAll()
            .filterNotNull()
            .distinctBy { it.en }
    }

    /**
     * 组装一页：网络结果去重后，不足 PAGE_SIZE 的部分用内置句库补齐。
     * offline（网络不可达）时同样能返回内容，且取完句库后返回空列表触发「没有更多了」。
     */
    fun page(remote: List<Sentence>, offset: Int, exclude: Set<String> = emptySet()): List<Sentence> {
        val base = remote.distinctBy { it.en }.filter { it.en !in exclude }
        if (base.size >= PAGE_SIZE) return base.take(PAGE_SIZE)
        val used = (exclude + base.map { it.en }).toMutableSet()
        val need = PAGE_SIZE - base.size
        val extra = ArrayList<Sentence>(need)
        var i = offset
        while (extra.size < need && i < offset + FALLBACK.size * 2) {
            val (en, cn) = FALLBACK[i % FALLBACK.size]
            if (used.add(en)) {
                extra += Sentence(
                    id = 1000L + i,
                    date = 0L,
                    background = "",
                    en = en,
                    cn = cn,
                    source = "内置经典句库 · 离线可用",
                )
            }
            i++
        }
        return base + extra
    }

    fun dateText(ms: Long): String =
        if (ms <= 0L) "" else showFmt.format(Date(ms))

    /** 接口不可达时的离线兜底句库（经典名句，中英对照）。 */
    private val FALLBACK = listOf(
        "The best way to predict the future is to invent it." to "预测未来最好的方式，就是去创造它。",
        "Stay hungry, stay foolish." to "求知若饥，虚心若愚。",
        "It does not matter how slowly you go as long as you do not stop." to "只要不停下脚步，走得多慢都无妨。",
        "The only limit to our realization of tomorrow is our doubts of today." to "实现明天唯一的障碍，是今天的疑虑。",
        "Life is what happens when you're busy making other plans." to "生活就是当你忙于制定别的计划时发生的事。",
        "You miss 100% of the shots you don't take." to "你不出手，就百分之百错过。",
        "Simplicity is the ultimate sophistication." to "至简即至繁。",
        "Be the change that you wish to see in the world." to "成为你希望在这个世界上看到的改变。",
        "Do what you can, with what you have, where you are." to "在你所处的位置，用你拥有的资源，做你力所能及的事。",
        "Not everything that is faced can be changed, but nothing can be changed until it is faced." to "并非所有面对的事都能改变，但不去面对就什么也改变不了。",
        "The journey of a thousand miles begins with one step." to "千里之行，始于足下。",
        "What we know is a drop, what we don't know is an ocean." to "我们已知的不过一滴，未知的却是一片海洋。",
        "Happiness is not something ready made. It comes from your own actions." to "幸福不是现成的，它来自你自己的行动。",
        "In the middle of difficulty lies opportunity." to "困境之中，蕴藏着机会。",
        "Believe you can and you're halfway there." to "相信自己能做到，你就已经成功了一半。",
    )

}
