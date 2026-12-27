package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.navigation.FeatureCatalog
import com.dafeiyu.toolsapp.navigation.FeatureEntry

/** 分类 / 工具图标的点缀色：跟 FeatureCatalog 的分组顺序绑定，同一分类永远是同一个颜色。 */
internal val toolPalette = listOf(
    FishColors.Blue, FishColors.Orange, FishColors.Green, FishColors.Red,
    Color(0xFF7C6BD6), Color(0xFF3C9AA8), Color(0xFFC98A3C), Color(0xFFB05D82),
)

fun groupColor(group: String?): Color {
    val index = FeatureCatalog.groups.indexOf(group)
    return toolPalette[(if (index < 0) 0 else index).mod(toolPalette.size)]
}

/**
 * 小节标题（Material 3 的 section header 写法）：
 * 左侧品牌胖鲸 / 极简竖条 + 标题 + 可选计数胶囊，右侧是带箭头的文字动作。
 */
@Composable
fun SectionTitle(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (LocalAppStyle.current == AppStyle.MINIMAL) {
            Box(
                Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.onSurface),
            )
        } else {
            WhaleBadge(20.dp, corner = 6.dp)
        }
        Spacer(Modifier.width(6.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            CountBadge(count.toString())
        }
        Spacer(Modifier.weight(1f))
        if (action != null && onAction != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .padding(start = 8.dp, end = 2.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    action,
                    color = scheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** 计数小胶囊：分类名后面、小节标题后面统一用它，比裸数字更精致。 */
@Composable
fun CountBadge(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            lineHeight = 12.sp,
        )
    }
}

/**
 * 工作台「分类速览」里的一枚分类胶囊：分类色圆点 + 分类名 + 工具数。
 * 排成一横排可滑动，点一下直接跳到分类页的对应分类。
 */
@Composable
fun CategoryChip(
    group: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val style = LocalAppStyle.current
    AppSurface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = if (style == AppStyle.MINIMAL) null else BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = if (style == AppStyle.STANDARD) 1.dp else 0.dp,
    ) {
        Row(
            Modifier.padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(groupColor(group)))
            Spacer(Modifier.width(7.dp))
            Column {
                Text(
                    group,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    "$count 个工具",
                    fontSize = 10.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    lineHeight = 12.sp,
                )
            }
        }
    }
}

/**
 * 工具快捷格：上图标、下名字，和手机桌面应用图标同一种读法。
 * 工作台的最近使用 / 收藏 / 推荐和分类页右侧网格共用这一枚。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolChipCell(
    entry: FeatureEntry,
    favorited: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = entry.title,
    glyphSize: Dp = 56.dp,
    corner: Dp = 19.dp,
    labelSize: TextUnit = 12.5.sp,
    onLongClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickModifier)
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            ToolGlyph(
                route = entry.route,
                group = entry.group,
                color = groupColor(entry.group),
                size = glyphSize,
                corner = corner,
                title = entry.title,
            )
            if (favorited) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "已收藏",
                        tint = Color(0xFFF0A93C),
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            fontSize = labelSize,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

/**
 * 一排四个的图标卡：把一组工具塞进一张卡片里，按 4 列排开。
 * 卡片跟随界面风格（极简细边 / 标准圆角 / 液态玻璃），右下角压一枚很淡的胖鲸水印。
 */
@Composable
fun ToolGridCard(
    modifier: Modifier = Modifier,
    watermark: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxWidth()) {
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                content()
            }
        }
        if (watermark && LocalAppStyle.current != AppStyle.MINIMAL && !LocalAppDark.current) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.dafeiyu.toolsapp.R.drawable.dafeiyu_mascot),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 4.dp)
                    .size(54.dp)
                    .alpha(0.08f),
            )
        }
    }
}

/** 把一串条目按每行 [columns] 个拆成若干行；每格等宽。 */
@Composable
fun ToolRows(
    entries: List<FeatureEntry>,
    columns: Int,
    favorites: List<String>,
    onOpenRoute: (String) -> Unit,
    onToggleFavorite: (FeatureEntry) -> Unit,
    labels: Map<String, String> = emptyMap(),
    glyphSize: Dp = 56.dp,
    corner: Dp = 19.dp,
    labelSize: TextUnit = 12.5.sp,
) {
    entries.chunked(columns).forEach { row ->
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            row.forEach { entry ->
                ToolChipCell(
                    entry = entry,
                    favorited = favorites.contains(entry.route),
                    onClick = { onOpenRoute(entry.route) },
                    label = labels[entry.route] ?: entry.title,
                    glyphSize = glyphSize,
                    corner = corner,
                    labelSize = labelSize,
                    onLongClick = { onToggleFavorite(entry) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** 允许「长按」的提示里统一用的收藏/取消收藏动作。 */
fun favoriteAction(context: android.content.Context, entry: FeatureEntry): Boolean {
    val added = ShellPrefs.toggleFavorite(context, entry.route)
    if (added) Feedback.done(context) else Feedback.tap(context)
    android.widget.Toast.makeText(
        context,
        if (added) "已收藏「${entry.title}」" else "已取消收藏「${entry.title}」",
        android.widget.Toast.LENGTH_SHORT,
    ).show()
    return added
}

/** 兼容工具磁贴里用到的自适应宽度小间距。 */
internal val ChipGap = 2.dp