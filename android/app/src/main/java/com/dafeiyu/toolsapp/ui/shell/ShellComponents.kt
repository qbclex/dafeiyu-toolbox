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