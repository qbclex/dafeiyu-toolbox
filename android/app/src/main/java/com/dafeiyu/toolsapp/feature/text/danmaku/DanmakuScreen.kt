package com.dafeiyu.toolsapp.feature.text.danmaku

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** 滚动弹幕屏 —— `rr2.b` 设置表单 + `rr2.a` 全屏跑马灯预览。 */
@Composable
fun DanmakuScreen() {
    var text by remember { mutableStateOf("") }
    var speed by remember { mutableFloatStateOf(160f) }
    var font by remember { mutableFloatStateOf(22f) }
    var textColor by remember { mutableStateOf(DanmakuDefaults.COLORS[0]) }
    var rightToLeft by remember { mutableStateOf(true) }
    var bold by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }

    // 全屏模式：整屏黑底跑马灯，隐藏设置表单与标题栏
    if (fullscreen) {
        DanmakuFullscreen(
            text = DanmakuDefaults.marqueeText(text),
            speed = speed,
            fontSize = font,
            color = textColor,
            rightToLeft = rightToLeft,
            bold = bold,
            onExit = { fullscreen = false },
        )
        return
    }

    Scaffold(topBar = { TopAppBar(title = { Text("滚动弹幕") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("弹幕内容（支持多行）") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
            Text("滚动速度：${speed.toInt()}", style = MaterialTheme.typography.labelLarge)
            Slider(value = speed, onValueChange = { speed = it }, valueRange = DanmakuDefaults.MIN_SPEED..DanmakuDefaults.MAX_SPEED)
            Text("字体大小：${font.toInt()}", style = MaterialTheme.typography.labelLarge)
            Slider(value = font, onValueChange = { font = it }, valueRange = DanmakuDefaults.MIN_FONT..DanmakuDefaults.MAX_FONT)
            Text("文本颜色", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DanmakuDefaults.COLORS.forEach { color ->
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .border(2.dp, if (color == textColor) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                            .clickable { textColor = color },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = rightToLeft, onClick = { rightToLeft = true }, label = { Text("从右向左") })
                FilterChip(selected = !rightToLeft, onClick = { rightToLeft = false }, label = { Text("从左向右") })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("加粗")
                Switch(checked = bold, onCheckedChange = { bold = it })
            }
            Text("预览", style = MaterialTheme.typography.titleSmall)
            DanmakuPreview(
                text = DanmakuDefaults.marqueeText(text),
                speed = speed,
                fontSize = font,
                color = textColor,
                rightToLeft = rightToLeft,
                bold = bold,
            )
            Button(onClick = { fullscreen = true }, modifier = Modifier.fillMaxWidth()) {
                Text("全屏展示")
            }
            Text(
                "设置文字、速度、颜色和方向后查看预览。弹幕支持多行内容，显示时会自动连接为连续滚动文本。",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** 全屏跑马灯：整屏黑底、无标题栏，点击任意处退出。 */
@Composable
private fun DanmakuFullscreen(
    text: String,
    speed: Float,
    fontSize: Float,
    color: Long,
    rightToLeft: Boolean,
    bold: Boolean,
    onExit: () -> Unit,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = TextStyle(
        fontSize = (fontSize * 2.2f).sp,
        color = Color(color),
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
    val textWidthPx = remember(text, fontSize, bold) {
        measurer.measure(text, style).size.width
    }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(text, speed, rightToLeft) {
        val distance = 400f + with(density) { textWidthPx.toDp().value }
        while (true) {
            progress.snapTo(1f)
            progress.animateTo(0f, tween(durationMillis = (distance / speed * 1000).roundToInt(), easing = LinearEasing))
        }
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).clickable(onClick = onExit),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val x = if (rightToLeft) widthPx + (0f - widthPx - textWidthPx) * (1f - progress.value)
        else -textWidthPx + (widthPx + textWidthPx) * (1f - progress.value)
        Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset { IntOffset(x.roundToInt(), (heightPx / 2).roundToInt()) },
        )
        Text(
            "点击任意处退出全屏",
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.BottomCenter).padding(18.dp),
        )
    }
}

@Composable
private fun DanmakuPreview(
    text: String,
    speed: Float,
    fontSize: Float,
    color: Long,
    rightToLeft: Boolean,
    bold: Boolean,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontSize = fontSize.sp, color = Color(color), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    val textWidthPx = remember(text, fontSize, bold) {
        measurer.measure(text, style).size.width
    }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(text, speed, rightToLeft) {
        val distance = 400f + with(density) { textWidthPx.toDp().value }
        while (true) {
            progress.snapTo(1f)
            progress.animateTo(0f, tween(durationMillis = (distance / speed * 1000).roundToInt(), easing = LinearEasing))
        }
    }
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(120.dp).background(Color.Black),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val x = if (rightToLeft) widthPx + (0f - widthPx - textWidthPx) * (1f - progress.value)
        else -textWidthPx + (widthPx + textWidthPx) * (1f - progress.value)
        Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset { IntOffset(x.roundToInt(), 0) }.padding(top = 40.dp),
        )
    }
}
