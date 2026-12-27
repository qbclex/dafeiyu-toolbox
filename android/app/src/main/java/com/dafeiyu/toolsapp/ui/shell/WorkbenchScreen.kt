package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.navigation.FeatureCatalog
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 工作台「大肥鱼推荐」：8 个高频工具（4 列 × 2 行），卡片标题优先用短名。 */
private val recommendedShortNames = listOf(
    "Novel" to "小说",
    "WordBook" to "单词",
    "Media" to "影视",
    "MusicHub" to "音乐",
    "AiHotNews" to "AI 热点",
    "DailyEnglish" to "每日英语",
    "HistoryToday" to "历史今天",
    "AiModelRanking" to "AI 排行",
)

/** 最近使用固定只显示一排（4 个），再多就留在偏好里不撑高首页。 */
private const val RECENT_ONE_ROW = 4

/**
 * 工作台：从上到下依次是大肥鱼品牌抬头 + 问候 + 搜索、最近使用（固定一排）、我的收藏、大肥鱼推荐。
 * 卡片跟随界面风格（极简 / 标准 / 液态玻璃），工具格放大到 54dp，并点缀胖鲸与水墨气泡。
 */
@Composable
fun WorkbenchScreen(
    onOpenRoute: (String) -> Unit,
    onOpenCategories: () -> Unit,
) {
    val context = LocalContext.current
    var favorites by remember { mutableStateOf(ShellPrefs.favorites(context)) }
    val recentRoutes = ShellPrefs.recentTools(context)
        .mapNotNull { FeatureCatalog.byRoute[it] }
        .take(RECENT_ONE_ROW)
    val toolCount = FeatureCatalog.entries.size
    val groupCount = FeatureCatalog.groups.count { g -> FeatureCatalog.entries.any { it.group == g } }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun closeSearch() {
        if (searchOpen) keyboard?.hide()
        searchOpen = false
        query = ""
    }

    fun toggleFavorite(route: String) {
        val entry = FeatureCatalog.byRoute[route] ?: return
        favoriteAction(context, entry)
        favorites = ShellPrefs.favorites(context)
    }

    SearchFocusEffect(searchOpen, searchFocus, keyboard)
    SearchBackHandler(searchOpen) { closeSearch() }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(10.dp))
            WorkbenchGreeting(toolCount = toolCount)
            Spacer(Modifier.height(12.dp))
            ShellSearchBar(
                query = query,
                active = searchOpen,
                onQueryChange = { query = it },
                onActivate = { searchOpen = true },
                onClearOrCancel = { closeSearch() },
                focusRequester = searchFocus,
            )
            Spacer(Modifier.height(10.dp))
            if (searchOpen) {
                SearchResultsPanel(
                    query = query,
                    onQueryChange = { query = it },
                    onOpenRoute = { route ->
                        closeSearch()
                        onOpenRoute(route)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                ) {
                    if (recentRoutes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        SectionTitle("最近使用")
                        Spacer(Modifier.height(6.dp))
                        ToolGridCard(watermark = false) {
                            ToolRows(
                                entries = recentRoutes,
                                columns = 4,
                                favorites = favorites,
                                onOpenRoute = onOpenRoute,
                                onToggleFavorite = { toggleFavorite(it.route) },
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    SectionTitle(
                        title = "我的收藏",
                        action = if (favorites.isEmpty()) null else "去分类添加",
                        onAction = onOpenCategories,
                    )
                    Spacer(Modifier.height(6.dp))
                    val favoriteEntries = favorites.mapNotNull { FeatureCatalog.byRoute[it] }
                    if (favoriteEntries.isEmpty()) {
                        EmptyFavoritesHint(onOpenCategories)
                    } else {
                        ToolGridCard {
                            ToolRows(
                                entries = favoriteEntries,
                                columns = 4,
                                favorites = favorites,
                                onOpenRoute = onOpenRoute,
                                onToggleFavorite = { toggleFavorite(it.route) },
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    SectionTitle("大肥鱼推荐", "全部分类", onOpenCategories)
                    Spacer(Modifier.height(6.dp))
                    val recommended = recommendedShortNames.mapNotNull { (route, short) ->
                        FeatureCatalog.byRoute[route]?.let { it to short }
                    }
                    ToolGridCard {
                        ToolRows(
                            entries = recommended.map { it.first },
                            columns = 4,
                            favorites = favorites,
                            onOpenRoute = onOpenRoute,
                            onToggleFavorite = { toggleFavorite(it.route) },
                            labels = recommended.associate { it.first.route to it.second },
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    BrandFooter(toolCount = toolCount, groupCount = groupCount)
                }
            }
        }
    }
}

@Composable
private fun WorkbenchGreeting(toolCount: Int) {
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..18 -> "下午好"
        else -> "晚上好"
    }
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("M月d日 · EEEE", Locale.CHINA))
    val style = LocalAppStyle.current
    val dark = LocalAppDark.current
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth()) {
        // 抬头右侧两团淡水泡，给「大肥鱼」一点海里的味道（极简风格不加装饰）
        if (style != AppStyle.MINIMAL) {
            Canvas(Modifier.matchParentSize()) {
                val h = size.height
                val w = size.width
                drawCircle(
                    color = FishColors.SeaLight.copy(alpha = if (dark) 0.12f else 0.30f),
                    radius = h * 0.86f,
                    center = Offset(w * 0.94f, h * 0.42f),
                )
                drawCircle(
                    color = accent.copy(alpha = if (dark) 0.14f else 0.10f),
                    radius = h * 0.46f,
                    center = Offset(w * 0.80f, h * 0.88f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = h * 0.10f,
                    center = Offset(w * 0.70f, h * 0.18f),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WhaleBadge(20.dp, corner = 6.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "大肥鱼工具箱",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "$greeting，我是大肥鱼",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "$date · $toolCount 个工具待命",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            // 头像外套一圈主题色渐变描边，像品牌徽章一样
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(
                        Brush.linearGradient(
                            if (style == AppStyle.MINIMAL) {
                                listOf(Color(0xFF3A3A3E), Color(0xFF77777C))
                            } else {
                                listOf(accent, FishColors.SeaLight, FishColors.Orange)
                            },
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // 静态头像：工作台常驻首屏，不做逐帧动画，省电也避免低端机 / 模拟器掉帧
                WhaleGirlFace(
                    size = 50.dp,
                    corner = 16.dp,
                    modifier = Modifier,
                )
            }
        }
    }
}

/** 页脚品牌行：胖鲸 + 一句「大肥鱼出品」。 */
@Composable
private fun BrandFooter(toolCount: Int, groupCount: Int) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WhaleBadge(18.dp, corner = 5.dp)
        Spacer(Modifier.width(5.dp))
        Text(
            "共 $toolCount 个工具 · $groupCount 个分类 · 大肥鱼出品",
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** 收藏为空时的一条细提示，不再占一大张卡片。 */
@Composable
private fun EmptyFavoritesHint(onOpenCategories: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), corner = 18.dp) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpenCategories).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Rounded.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
            Column(Modifier.weight(1f)) {
                Text("还没有收藏的工具", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    "长按任意工具图标即可收藏，会出现在这里",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "去逛逛 →",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}