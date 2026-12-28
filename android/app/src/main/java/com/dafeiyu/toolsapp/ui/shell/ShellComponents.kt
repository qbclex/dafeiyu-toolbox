package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.R

/** 鲸鱼娘：门面/拟人形象（首页问候、设置与关于）。 */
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

/** 胖鲸：品牌符号/装饰（图标、空态、分类页）。 */
@Composable
fun WhaleMark(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.dafeiyu_mascot),
        contentDescription = "大肥鱼",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

/**
 * 带圆角底托的胖鲸徽章：胖鲸原图自带奶油底色，放进圆角小方块里就当一枚品牌 Logo 用，
 * 放在白卡片或彩色渐变上都不会露出一个生硬的方角。
 */
@Composable
fun WhaleBadge(size: Dp, modifier: Modifier = Modifier, corner: Dp = size * 0.28f) {
    val bg = if (LocalAppStyle.current == AppStyle.MINIMAL) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color(0xFFF7F2E8)
    }
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.dafeiyu_mascot),
            contentDescription = "大肥鱼",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * 品牌头像徽章：主题色渐变描边 + 白色内衬 + 鲸鱼娘头像，右下角一枚在线小绿点。
 * 工作台抬头与设置页抬头共用，尺寸随页面主次调整。
 */
@Composable
fun BrandAvatar(size: Dp = 58.dp, modifier: Modifier = Modifier, online: Boolean = true) {
    val style = LocalAppStyle.current
    val dark = LocalAppDark.current
    val accent = MaterialTheme.colorScheme.primary
    val ring = if (style == AppStyle.MINIMAL) {
        listOf(Color(0xFF3A3A3E), Color(0xFF77777C))
    } else {
        listOf(accent, FishColors.SeaLight, FishColors.Orange)
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(size * 0.32f))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(ring)),
        )
        Box(
            Modifier
                .size(size * 0.88f)
                .clip(RoundedCornerShape(size * 0.27f))
                .background(if (dark) Color(0xFF1B1D22) else Color.White),
            contentAlignment = Alignment.Center,
        ) {
            WhaleGirlFace(size = size * 0.82f, corner = size * 0.24f)
        }
        if (online) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.24f)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(if (dark) Color(0xFF1B1D22) else Color.White)
                    .padding(size * 0.035f)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color(0xFF4CC26A)),
            )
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
    val style = LocalAppStyle.current
    val pillBrush: androidx.compose.ui.graphics.Brush = if (style == AppStyle.LIQUID) {
        androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(FishColors.Accent, androidx.compose.ui.graphics.lerp(FishColors.Accent, Color(0xFF2B9BB5), 0.55f)),
        )
    } else {
        // 极简深色是白底胶囊，必须搭配 onPrimary 的黑字，不能继续写死白字。
        androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)
    }
    AppSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(30.dp),
        shadowElevation = if (style == AppStyle.STANDARD) 10.dp else 0.dp,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tabWidth = (maxWidth - edge * 2 - gap * (shellTabs.size - 1)) / shellTabs.size
            Box(
                Modifier.align(Alignment.CenterStart)
                    .offset(x = edge + (tabWidth + gap) * pill)
                    .width(tabWidth)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(pillBrush),
            )
            Row(
                Modifier.padding(edge),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                shellTabs.forEach { tab ->
                    val selected = current == tab.route
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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