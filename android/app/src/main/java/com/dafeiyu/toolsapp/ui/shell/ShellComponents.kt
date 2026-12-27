package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/** 鲸鱼娘：门面/拟人形象（首页英雄卡、设置与关于）。 */
@Composable
fun WhaleGirlFace(size: Dp, modifier: Modifier = Modifier, corner: Dp = 22.dp) {
    Image(
        painter = painterResource(R.drawable.dafeiyu_girl_face),
        contentDescription = "大肥鱼鲸鱼娘",
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(RoundedCornerShape(corner)),
    )
}

@Composable
fun WhaleGirlFull(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.dafeiyu_girl),
        contentDescription = "大肥鱼鲸鱼娘",
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(RoundedCornerShape(20.dp)),
    )
}

/** 胖鲸：品牌符号/装饰（图标、空态、波浪、分类页）。 */
@Composable
fun WhaleMark(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.dafeiyu_mascot),
        contentDescription = "大肥鱼",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

@Composable
fun HeroCard(
    toolCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    searchActive: Boolean,
    onSearch: () -> Unit,
    onClearOrCancel: () -> Unit,
    focusRequester: FocusRequester,
) {
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..18 -> "下午好"
        else -> "晚上好"
    }
    val active by animateFloatAsState(if (searchActive) 1f else 0f, label = "searchActive")
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("M月d日 · EEEE", Locale.CHINA))
    Surface(
        color = FishColors.Ink,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "$greeting，我是大肥鱼",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$date · $toolCount 个工具待命",
                        color = Color(0xFFB7C6CF),
                        fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    AnimatedWhaleGirlFace(
                        size = 78.dp,
                        corner = 18.dp,
                        modifier = Modifier.padding(3.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            // 搜索胶囊本身就是输入框：点击后原地获得焦点，不再弹出第二个搜索框
            Surface(
                onClick = onSearch,
                color = Color.White,
                shape = RoundedCornerShape(28.dp),
                border = if (active > 0.01f) BorderStroke(2.dp, FishColors.Orange) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .graphicsLayer {
                        scaleX = 1f + 0.02f * active
                        scaleY = 1f + 0.02f * active
                        translationY = -2.dp.toPx() * active
                    },
            ) {
                Row(
                    Modifier.fillMaxSize().padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (active > 0.5f) FishColors.Orange else Color(0xFF8A8F99),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        // 未激活只画文字（避免只读输入框吞掉点击），激活后同一个位置变成输入框
                        if (!searchActive) {
                            Text(
                                "搜索工具、功能一站直达",
                                color = Color(0xFF8A8F99),
                                fontSize = 14.sp,
                                maxLines = 1,
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        "搜索工具、功能一站直达",
                                        color = Color(0xFF8A8F99),
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = onQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 14.sp, color = Color(0xFF2B2B2B)),
                                    cursorBrush = SolidColor(FishColors.Orange),
                                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                                )
                            }
                        }
                    }
                    if (searchActive) {
                        IconButton(onClick = { if (query.isEmpty()) onClearOrCancel() else onQueryChange("") }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = if (query.isEmpty()) "取消" else "清空",
                                tint = Color(0xFF8A8F99),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                color = FishColors.Orange,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(onClick = onAction),
            )
        }
    }
}

/** 收藏角标：已收藏的磁贴右上角一枚小星。 */
@Composable
private fun FavoriteStar(show: Boolean) {
    if (!show) return
    Icon(
        Icons.Rounded.Star,
        contentDescription = "已收藏",
        tint = Color(0xFFF0A93C),
        modifier = Modifier.size(15.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeatureMainCard(
    route: String,
    title: String,
    subtitle: String,
    cta: String,
    color: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    favorited: Boolean = false,
) {
    val shape = RoundedCornerShape(24.dp)
    val wash = lerp(MaterialTheme.colorScheme.surface, color, 0.10f)
    Surface(
        color = wash,
        shape = shape,
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ToolGlyph(
                route = route,
                group = null,
                color = color,
                size = 54.dp,
                corner = 16.dp,
                title = title,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (favorited) {
                        Spacer(Modifier.width(6.dp))
                        FavoriteStar(true)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Spacer(Modifier.height(7.dp))
                Text("$cta →", color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeatureHalfCard(
    route: String,
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    favorited: Boolean = false,
) {
    val shape = RoundedCornerShape(22.dp)
    val wash = lerp(MaterialTheme.colorScheme.surface, color, 0.09f)
    Surface(
        color = wash,
        shape = shape,
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.24f)),
        modifier = modifier
            .height(112.dp)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(Modifier.fillMaxSize().padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToolGlyph(route = route, group = null, color = color, size = 36.dp, corner = 12.dp, title = title)
                Spacer(Modifier.weight(1f))
                FavoriteStar(favorited)
            }
            Spacer(Modifier.height(9.dp))
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniBadgeTile(
    route: String,
    title: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    favorited: Boolean = false,
) {
    val shape = RoundedCornerShape(20.dp)
    val wash = lerp(MaterialTheme.colorScheme.surface, color, 0.05f)
    Surface(
        color = wash,
        shape = shape,
        modifier = modifier
            .height(98.dp)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ToolGlyph(route = route, group = null, color = color, size = 36.dp, corner = 12.dp, title = title)
            Spacer(Modifier.height(7.dp))
            Text(
                title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (favorited) {
                Spacer(Modifier.height(2.dp))
                FavoriteStar(true)
            }
        }
    }
}

private data class ShellTab(val route: String, val label: String, val icon: ImageVector)

private val shellTabs = listOf(
    ShellTab("__workbench", "工作台", Icons.Rounded.Home),
    ShellTab("__categories", "分类", Icons.Rounded.GridView),
    ShellTab("__settings", "设置", Icons.Rounded.Settings),
)

val shellTabRoutes = shellTabs.map { it.route }.toSet()

@Composable
fun ShellBottomBar(current: String?, onSelect: (String) -> Unit) {
    val selectedIndex = shellTabs.indexOfFirst { it.route == current }.coerceAtLeast(0)
    // 选中胶囊用弹簧平滑滑到目标页签，图标与文字颜色同步渐变
    val pill by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "shellTabPill",
    )
    val gap = 4.dp
    val edge = 6.dp
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(30.dp),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tabWidth = (maxWidth - edge * 2 - gap * (shellTabs.size - 1)) / shellTabs.size
            Box(
                Modifier.align(Alignment.CenterStart)
                    .offset(x = edge + (tabWidth + gap) * pill)
                    .width(tabWidth)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(FishColors.Blue),
            )
            Row(
                Modifier.padding(edge),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                shellTabs.forEach { tab ->
                    val selected = current == tab.route
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "shellTabTint",
                    )
                    Row(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(23.dp))
                            .clickable { onSelect(tab.route) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = contentTint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tab.label,
                            color = contentTint,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

/** 波浪 + 胖鲸，页脚装饰：波浪左右流动、鲸鱼游动，整体无缝循环。 */
@Composable
fun WaveBanner(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "wave")
    val flow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "waveFlow",
    )
    Box(modifier.fillMaxWidth().height(88.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun wave(base: Float, amp: Float, color: Color, phase: Float) {
                val path = Path().apply {
                    moveTo(0f, base + sin(phase * 2f * PI.toFloat()) * amp * 0.35f)
                    val step = w / 2f
                    var x = 0f
                    while (x <= w) {
                        val t = x / w
                        val y = base + sin((t * 2f + phase) * 2f * PI.toFloat()) * amp
                        lineTo(x, y)
                        x += step / 8f
                    }
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path, color)
            }
            wave(h * 0.46f, h * 0.16f, FishColors.SeaLight, flow)
            wave(h * 0.70f, h * 0.13f, FishColors.SeaDeep, -flow)
        }
        AnimatedWhale(
            size = 54.dp,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 10.dp),
        )
    }
}
