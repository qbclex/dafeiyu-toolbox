package com.dafeiyu.toolsapp.feature.inspire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 文案灵感类工具的统一屏：v101 中这些条目是点云接口弹一句文案，
 * 本工具箱把它们提升为独立工具入口，行为保持一致——进来先取一条，点「换一条」再取。
 */
@Composable
fun ApiQuoteScreen(title: String, url: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // 首屏直接给一条本地内置文案，网络结果稍后再替换，避免进来先转圈几秒
    var content by remember(url) { mutableStateOf(fallbackFor(title)) }
    var loading by remember(url) { mutableStateOf(false) }

    suspend fun fetch(showLoading: Boolean = false) {
        if (showLoading) loading = true
        // 接口 4 秒超时；不可达时用本地内置文案，避免首屏长时间加载
        val text = runCatching {
                withContext(Dispatchers.IO) {
                    NewsNet.get(url, readTimeoutMs = 4_000).getOrNull()?.let(::extractQuote)
                }
        }.getOrNull().let { remote ->
            val bad = remote == null || remote == InspireKit.FAIL || remote == InspireKit.LOADING ||
                regexFail.containsMatchIn(remote)
            if (!bad) remote!! else fallbackFor(title) // 接口失效/返回错误文本时用本地内置文案
        }
        content = text
        loading = false
    }

    androidx.compose.runtime.LaunchedEffect(url) { fetch() }

    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { inner ->
    Column(
        Modifier
            .fillMaxSize()
            .padding(inner)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("点「换一条」随机取一句，来自公开接口。", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth()) {
            Text(
                if (loading) InspireKit.LOADING else content,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(20.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                scope.launch { fetch(showLoading = true) }
            }, enabled = !loading) { Text(if (loading) "获取中…" else "换一条") }
            TextButton(onClick = {
                if (content != InspireKit.LOADING && content != InspireKit.FAIL) {
                    writeClipboardText(context, content)
                    toast(context, InspireKit.COPIED)
                }
            }) { Text(InspireKit.COPY) }
        }
    }
    }
}

/** 接口返回的错误文本（不少老接口会直接吐一句错误提示） */
private val regexFail = Regex("接口.*错误|出现错误|请求失败|服务器.*失败|error|404|接口不存在", RegexOption.IGNORE_CASE)

/** 接口失效时的本地兜底：按工具类别给几句内置文案，随机取一条。 */
private fun fallbackFor(title: String): String {
    val pool = when {
        title.contains("诗经") || title.contains("宋词") -> listOf(
            "关关雎鸠，在河之洲。窈窕淑女，君子好逑。——《诗经·周南·关雎》",
            "蒹葭苍苍，白露为霜。所谓伊人，在水一方。——《诗经·秦风·蒹葭》",
            "采菊东篱下，悠然见南山。——陶渊明《饮酒》",
            "但愿人长久，千里共婵娟。——苏轼《水调歌头》",
            "落霞与孤鹜齐飞，秋水共长天一色。——王勃《滕王阁序》",
        )
        title.contains("人设") -> listOf(
            "表面云淡风轻，背地里把待办清单列到三页；嘴上说随便，点菜时比谁都认真。",
            "早八人形咖啡机，深夜哲学鬼才；likes 独处，但群聊九十九加都不会退。",
            "看起来安静社恐，熟了以后是群里表情包产量最高的那个。",
        )
        title.contains("彩虹") -> listOf(
            "你一定要对号入座：我说的所有星光月亮、清泉小溪、蘸着糖的奶油和蜂蜜，都只是为了形容你。",
            "别人都在卷，你在发光；不是你运气好，是这个世界终于发现了你有多好。",
        )
        title.contains("舔狗") -> listOf(
            "今天也在认真喜欢你，虽然你不知道，但我还是想让你每天都开心。",
            "你说晚安我就真的去睡了，虽然其实还想再陪你聊一会儿。",
        )
        title.contains("毒鸡汤") -> listOf(
            "世上无难事，只要肯放弃——放弃之后你会发现，真的就没事了。",
            "你不是不够努力，你只是刚好生在了一个努力也不一定有结果的地方，所以更要努力。",
        )
        title.contains("笑") || title.contains("笑话") -> listOf(
            "我问医生：我总是觉得自己是一只鸟。医生说：你这是 Philippe Clay 综合症。我说：可是医生，我真的很想飞。医生：那你别看了，直接飞吧。",
            "朋友问我为什么天天带伞，我说因为我是个有规划的人。他说那怎么天天都用不上？我说：所以才说明我规划得好啊。",
        )
        title.contains("渣男") -> listOf(
            "「我在忙」的潜台词不是忙，是你暂时不在我的优先级里。",
            "他说「你值得更好的」，翻译过来是「我想把更好的留给别人」。",
        )
        title.contains("弱智") -> listOf(
            "问：什么东西越洗越脏？答：水。",
            "问：一头牛面向北，然后向左转，尾巴朝哪？答：朝下。",
        )
        title.contains("脑筋") -> listOf(
            "什么东西有头没有脚，有床没有被？——河流。",
            "小明的爸爸有三个儿子，大儿子叫大毛，二儿子叫二毛，三儿子叫什么？——小明。",
        )
        title.contains("温柔") -> listOf(
            "愿你手边有暖茶，杯中有星光，无论走多远，都有人等你回家。",
            "别急着赶路，停下来看看天边的云，它也在慢慢飘向你。",
        )
        title.contains("名言") || title.contains("每日一句") -> listOf(
            "生活不是等待暴风雨过去，而是学会在雨中跳舞。——维维安·格林",
            "我们颜色的奥秘，在于我们敢于正视自己的阴影。——荣格",
        )
        else -> listOf("暂未获取到内容，请点「换一条」重试。")
    }
    return pool[kotlin.random.Random.nextInt(pool.size)]
}

/** 从接口返回体里提取一句可读文案：优先常见字段，其次遍历所有字符串值。 */
private fun extractQuote(body: String): String {
    val trimmed = body.trim()
    if (trimmed.isEmpty()) return InspireKit.FAIL
    // 纯文本接口
    if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
        return trimmed.take(500)
    }
    val keys = listOf("content", "text", "data", "msg", "message", "word", "saying", "value", "result", "note")
    fun pick(obj: JSONObject): String? {
        for (k in keys) if (obj.has(k)) {
            val v = obj.get(k)
            if (v is String && v.isNotBlank()) return v
        }
        val data = obj.opt("data")
        if (data is JSONObject) pick(data)?.let { return it }
        if (data is JSONArray) data.optString(0).takeIf { it.isNotBlank() && it != "null" }?.let { return it }
        val it = obj.keys()
        while (it.hasNext()) {
            val v = obj.get(it.next())
            if (v is String && v.isNotBlank() && v.length > 1 && !v.startsWith("http")) return v
        }
        return null
    }
    return try {
        when {
            trimmed.startsWith("{") -> JSONObject(trimmed).let { pick(it) ?: InspireKit.FAIL }
            else -> {
                val arr = JSONArray(trimmed)
                if (arr.length() > 0 && arr[0] is JSONObject) pick(arr.getJSONObject(0)) ?: InspireKit.FAIL
                else arr.optString(0).takeIf { it.isNotBlank() } ?: InspireKit.FAIL
            }
        }
    } catch (e: Exception) {
        trimmed.take(300)
    }
}
