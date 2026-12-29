package com.dafeiyu.toolsapp.feature.recommend.movie

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import java.util.Locale

/**
 * 直播频道通用 UI 与排序工具：直播频道页与播放器换台面板共用，
 * 保证两处的分类、排序、台标配色和频道卡样式一致。
 */

internal val LIVE_CATEGORIES = listOf("全部", "央视", "卫视", "港澳台", "体育", "影视", "少儿", "地方", "我的")

/** 全部频道分组展示时的分类顺序。 */
internal val LIVE_SECTION_ORDER = listOf("央视", "卫视", "港澳台", "体育", "影视", "少儿", "地方")

/** 按频道名关键字归类（央视 / 卫视 / 港澳台 / 体育 / 影视 / 少儿 / 地方）。 */
internal fun liveCategoryOf(name: String): String {
    val n = name.uppercase(Locale.ROOT)
    return when {
        "CCTV" in n || "央视" in name || "中央" in name || n.startsWith("CGTN") -> "央视"
        "凤凰" in name || "翡翠" in name || "TVB" in n || "澳视" in name || "澳门" in name ||
            "香港" in name || "台湾" in name || "中国台湾" in name || "中视" in name || "华视" in name ||
            "民视" in name || "东森" in name || "三立" in name || "TVBS" in n || "纬来" in name ||
            "明珠" in name || "无线" in name || "亚洲电视" in name -> "港澳台"
        "体育" in name || "SPORT" in n || "劲爆" in name || "足球" in name || "篮球" in name ||
            "NBA" in n || "英超" in name || "F1" in n -> "体育"
        "电影" in name || "影视" in name || "影院" in name || "剧场" in name || "CINEMA" in n ||
            "MOVIE" in n || "HBO" in n || "电视剧" in name -> "影视"
        "少儿" in name || "卡通" in name || "动画" in name || "儿童" in name || "动漫" in name ||
            "炫动" in name || "卡酷" in name || "宝贝" in name -> "少儿"
        "卫视" in name -> "卫视"
        else -> "地方"
    }
}

private val CCTV_NUM = Regex("CCTV[\\s-]?(\\d+)(\\+)?", RegexOption.IGNORE_CASE)

/** 央视排序：CCTV1 → CCTV2 → … → CCTV5 → CCTV5+ → 数字频道 → CGTN。 */
internal fun cctvOrder(name: String): Int {
    val m = CCTV_NUM.find(name)
    if (m != null) {
        val n = m.groupValues[1].toIntOrNull() ?: return 990
        return n * 10 + if (m.groupValues[2].isNotEmpty()) 1 else 0
    }
    return if (name.uppercase(Locale.ROOT).contains("CGTN")) 900 else 990
}

private val CCTV_CANON_REGEX = Regex("^CCTV[\\s-]?(\\d+)?(\\+)?(.*)$", RegexOption.IGNORE_CASE)
private val CCTV_QUALITY_WORDS = listOf("超高清", "高清", "超清", "蓝光", "标清", "频道", "HD", "SD")
private val CCTV_DEFAULT_LABEL = mapOf(
    1 to "综合", 2 to "财经", 3 to "综艺", 4 to "中文国际", 5 to "体育", 6 to "电影", 7 to "军事",
    8 to "电视剧", 9 to "纪录", 10 to "科教", 11 to "戏曲", 12 to "社会与法", 13 to "新闻",
    14 to "少儿", 15 to "音乐", 16 to "奥林匹克", 17 to "农业农村",
)

/** 频道名里常见的繁体字 → 简体字，避免「CCTV1綜合」和「CCTV1综合」被当成两个台。 */
private val CHANNEL_TRAD_TO_SIMP = mapOf(
    '綜' to '综', '財' to '财', '經' to '经', '濟' to '济', '聞' to '闻', '訊' to '讯', '兒' to '儿',
    '軍' to '军', '紀' to '纪', '錄' to '录', '記' to '记', '視' to '视', '電' to '电', '劇' to '剧',
    '藝' to '艺', '樂' to '乐', '農' to '农', '業' to '业', '會' to '会', '學' to '学', '園' to '园',
    '環' to '环', '際' to '际', '動' to '动', '畫' to '画', '聲' to '声', '華' to '华', '語' to '语',
    '東' to '东', '衛' to '卫', '鳳' to '凤', '灣' to '湾', '門' to '门', '體' to '体', '賽' to '赛',
    '購' to '购', '時' to '时', '數' to '数', '碼' to '码', '導' to '导', '臺' to '台', '廣' to '广',
    '點' to '点', '線' to '线', '紅' to '红', '場' to '场', '運' to '运', '節' to '节', '報' to '报',
    '書' to '书', '車' to '车', '銀' to '银', '寶' to '宝', '貝' to '贝', '網' to '网', '絡' to '络',
    '黃' to '黄', '點' to '点', '頻' to '频',
)

private fun simpChannel(text: String): String = buildString(text.length) {
    for (c in text) append(CHANNEL_TRAD_TO_SIMP[c] ?: c)
}

/** CGTN 各语言台归一：CGTN-法 / CGTN法语 → CGTN 法语，CGTN纪录 / CGTN外语纪录 → CGTN 纪录。 */
private fun canonicalCgtn(up: String): Pair<String, String> {
    val rest = simpChannel(up.removePrefix("CGTN")).replace(Regex("[\\s\\-_·()（）]+"), "")
    val lang = when {
        "纪录" in rest || "记录" in rest || "DOC" in rest -> "纪录"
        "法" in rest -> "法语"
        "西" in rest || "西班牙" in rest -> "西班牙语"
        "阿" in rest || "阿拉伯" in rest -> "阿拉伯语"
        "俄" in rest -> "俄语"
        else -> "英语"
    }
    return "CGTN|$lang" to "CGTN $lang"
}

/**
 * 央视同名频道归一：把各源的 CCTV-01 / CCTV1高清 / CCTV1综合 / CCTV1綜合 / cctv1 收敛成同一个频道，
 * 线路合并后频道列表不再出现大量重复的央视台；CCTV4 欧洲/美洲、港澳版、CCTV5+、CCTV4K 等仍保持独立。
 * 返回 (归一 key, 展示名)；非央视频道返回 null。
 */
internal fun canonicalCctv(rawName: String): Pair<String, String>? {
    val name = simpChannel(rawName.trim())
    val up = name.uppercase(Locale.ROOT)
    if (up.startsWith("CGTN")) return canonicalCgtn(up)
    if (!up.startsWith("CCTV")) return null
    if (up.startsWith("CCTV-8K") || up.startsWith("CCTV8K")) return "CCTV8K|" to "CCTV8K"
    if (up.startsWith("CCTV-4K") || up.startsWith("CCTV4K")) return "CCTV4K|" to "CCTV4K"
    val m = CCTV_CANON_REGEX.find(up) ?: return null
    val n = m.groupValues[1].toIntOrNull() ?: return null
    val plus = m.groupValues[2].isNotEmpty()
    var rest = m.groupValues[3]
    for (q in CCTV_QUALITY_WORDS) rest = rest.replace(q, "")
    rest = rest.replace(Regex("[\\s\\-_·()（）]+"), "")
    if (rest.startsWith("中国")) rest = rest.removePrefix("中国")
    // 只有 CCTV4 有欧洲 / 美洲 / 港澳等版本；其它频道的「港澳版」「海外版」多为源标注，剥掉后归回主频道
    val region = if (n == 4) listOf("港澳", "香港", "澳门", "欧洲", "美洲", "北美", "海外").firstOrNull { rest.contains(it) } else null
    if (n != 4) {
        for (w in listOf("港澳版", "港澳", "香港版", "香港", "澳门版", "澳门", "海外版", "海外", "国际版")) {
            rest = rest.replace(w, "")
        }
    }
    val label = when {
        plus -> "体育赛事"
        region != null -> region
        else -> {
            val def = CCTV_DEFAULT_LABEL[n].orEmpty()
            when {
                rest.isEmpty() -> def
                def.isNotEmpty() && (rest == def || rest.startsWith(def) || def.startsWith(rest) ||
                    rest.contains(def) || (rest.length >= 2 && def.length >= 2 && rest.contains(def.take(2)))) -> def
                else -> rest.take(4)
            }
        }
    }
    val base = "CCTV$n" + if (plus) "+" else ""
    return "$base|$label" to (base + label)
}

/** 卫视常见热度顺序（与主流电视直播软件一致）。 */
private val SATELLITE_ORDER = listOf(
    "湖南", "浙江", "东方", "江苏", "北京", "安徽", "广东", "深圳", "山东", "湖北",
    "河南", "四川", "江西", "福建", "上海", "天津", "重庆", "辽宁", "黑龙江", "吉林",
    "河北", "山西", "陕西", "云南", "贵州", "广西", "海南", "甘肃", "青海", "宁夏",
    "新疆", "西藏", "内蒙古", "东南", "延边", "兵团", "农林",
)

private fun satelliteOrder(name: String): Int {
    val idx = SATELLITE_ORDER.indexOfFirst { name.contains(it) }
    return if (idx >= 0) idx else 1000
}

/** 港澳台常见频道顺序。 */
private val HMT_ORDER = listOf(
    "凤凰中文", "凤凰资讯", "凤凰香港", "翡翠", "明珠", "无线新闻", "澳视澳门", "澳门莲花",
    "CCTV", "中天", "东森", "TVBS", "三立", "民视", "中视", "华视", "纬来",
)

private fun hmtOrder(name: String): Int {
    val idx = HMT_ORDER.indexOfFirst { name.contains(it) }
    return if (idx >= 0) idx else 1000
}

/** 按分类排序频道：央视按序号、卫视/港澳台按常见顺序、其余按名称。 */
internal fun <T> sortLiveByCategory(list: List<T>, category: String, nameOf: (T) -> String): List<T> = when (category) {
    "央视" -> list.sortedWith(compareBy({ cctvOrder(nameOf(it)) }, { nameOf(it) }))
    "卫视" -> list.sortedWith(compareBy({ satelliteOrder(nameOf(it)) }, { nameOf(it) }))
    "港澳台" -> list.sortedWith(compareBy({ hmtOrder(nameOf(it)) }, { nameOf(it) }))
    else -> list.sortedBy { nameOf(it) }
}

// ---------------------------------------------------------------- 台标

internal data class LiveLogoStyle(val start: Color, val end: Color, val label: String)

/** 台标风格：按频道分类配品牌色渐变 + 短台名（无台标图时作为兜底，和播放器面板一致）。 */
internal fun liveLogoStyle(name: String): LiveLogoStyle {
    val cat = liveCategoryOf(name)
    val (start, end) = when (cat) {
        "央视" -> Color(0xFFE5534B) to Color(0xFFB3261E)
        "卫视" -> Color(0xFF4C8DF6) to Color(0xFF1E4FC2)
        "港澳台" -> Color(0xFF9B6BF3) to Color(0xFF5B32C4)
        "体育" -> Color(0xFF34B36B) to Color(0xFF15803D)
        "影视" -> Color(0xFFF0A020) to Color(0xFFB45309)
        "少儿" -> Color(0xFFF06292) to Color(0xFFBE185D)
        else -> Color(0xFF2FB6A8) to Color(0xFF0F766E)
    }
    val upper = name.uppercase(Locale.ROOT)
    val label = when {
        upper.startsWith("CGTN") -> "CGTN"
        cat == "央视" -> {
            val m = CCTV_NUM.find(name)
            if (m != null) {
                "CCTV" + m.groupValues[1] + if (m.groupValues[2].isNotEmpty()) "+" else ""
            } else "央视"
        }
        else -> {
            val base = name.trim()
                .removeSuffix("频道").removeSuffix("直播").removeSuffix("卫视").removeSuffix("台").trim()
            base.take(3).ifBlank { name.trim().take(3) }
        }
    }
    return LiveLogoStyle(start, end, label)
}

/** 频道台标：优先显示直播源自带 logo，加载失败/缺失时显示渐变底 + 短台名。 */
@Composable
internal fun LiveLogo(
    name: String,
    logo: String = "",
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    val style = remember(name) { liveLogoStyle(name) }
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(listOf(style.start, style.end))),
        contentAlignment = Alignment.Center,
    ) {
        if (logo.isNotBlank() && logo.startsWith("http", ignoreCase = true)) {
            RemoteThumb(logo, Modifier.fillMaxSize())
        } else {
            val fs = (size.value * (if (style.label.length >= 5) 0.20f else 0.26f)).sp
            Text(
                style.label, color = Color.White, fontSize = fs, fontWeight = FontWeight.ExtraBold,
                maxLines = 1, textAlign = TextAlign.Center, letterSpacing = (-0.2).sp,
            )
        }
    }
}

// ---------------------------------------------------------------- 频道卡

/** 频道宫格卡：台标 + 频道名 + 线路数，右上角可收藏；播放中高亮描边。 */
@Composable
internal fun LiveChannelTile(
    name: String,
    lineCount: Int,
    playing: Boolean = false,
    favorite: Boolean = false,
    logo: String = "",
    showFavorite: Boolean = true,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.aspectRatio(1.08f).clip(RoundedCornerShape(16.dp))
            .background(if (playing) PlayerColors.Selected else PlayerColors.Card)
            .then(
                if (playing) Modifier.border(1.5.dp, PlayerColors.Mint, RoundedCornerShape(16.dp))
                else Modifier,
            )
            .clickable(onClick = onClick),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LiveLogo(name = name, logo = logo, size = 40.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                name, color = if (playing) PlayerColors.MintBright else PlayerColors.Ink,
                fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                when {
                    playing -> "正在播放"
                    lineCount > 1 -> "$lineCount 条线路"
                    else -> "直播"
                },
                color = if (playing) PlayerColors.Mint else PlayerColors.InkFaint,
                fontSize = 9.5.sp, maxLines = 1,
            )
        }
        if (showFavorite && onToggleFavorite != null) {
            Box(
                Modifier.align(Alignment.TopEnd).size(30.dp).clip(CircleShape).clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (favorite) "取消收藏 $name" else "收藏 $name",
                    tint = if (favorite) Color(0xFFF5C451) else PlayerColors.InkFaint.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 搜索框 / 分类标签

/** 直播搜索框：圆角胶囊，带放大镜与一键清空。 */
@Composable
internal fun LiveSearchField(
    query: String,
    onQuery: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    dark: Boolean = true,
) {
    val bg = if (dark) PlayerColors.Card else MovieColors.Card
    val ink = if (dark) PlayerColors.Ink else MovieColors.Ink
    val soft = if (dark) PlayerColors.InkSoft else MovieColors.InkSoft
    Row(
        modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).background(bg).padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = soft, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(placeholder, color = soft, fontSize = 13.sp, maxLines = 1)
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = ink, fontSize = 13.5.sp),
                cursorBrush = SolidColor(if (dark) PlayerColors.Mint else MovieColors.Mint),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).clickable { onQuery("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "清空", tint = soft, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** 分类标签行：横向滚动，选中加粗 + 薄荷色下划线。 */
@Composable
internal fun LiveCategoryRow(
    categories: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = true,
) {
    val ink = if (dark) PlayerColors.Ink else MovieColors.Ink
    val soft = if (dark) PlayerColors.InkSoft else MovieColors.InkSoft
    val accent = if (dark) PlayerColors.Mint else MovieColors.Mint
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        categories.forEach { t ->
            val on = t == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onSelect(t) }.padding(top = 2.dp),
            ) {
                Text(
                    t, color = if (on) ink else soft, fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier.width(20.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (on) accent else Color.Transparent),
                )
            }
        }
    }
}
