package com.dafeiyu.toolsapp.feature.minigames

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

/**
 * 跳一跳 —— `bk0.N`：长按蓄力 · 只向前跳 · 落点不吸附。
 *
 * 画面按「世界单位」重画：一块台面 = 1 个 world unit，镜头跟着玩家走，
 * 这样才能有三段式台面（顶面 / 立面 / 影子）、远处城市剪影和真正的高度感。
 */
@Composable
fun JumpGameScreen() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("game_jump", android.content.Context.MODE_PRIVATE)
    }
    val scope = rememberCoroutineScope()

    var best by remember { mutableIntStateOf(prefs.getInt("best", 0)) }
    var platforms by remember { mutableStateOf(JumpKit.nextPlatforms(16, Random.Default)) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var over by remember { mutableStateOf(false) }
    var perfect by remember { mutableStateOf(false) }
    var charging by remember { mutableStateOf(false) }
    var chargeStart by remember { mutableStateOf(0L) }
    var chargeT by remember { mutableFloatStateOf(0f) }

    // 玩家当前所在的世界坐标（落地后更新），跳跃进度用 0→1 的动画插值
    var landedX by remember { mutableFloatStateOf(2f) }
    var flightFrom by remember { mutableFloatStateOf(2f) }
    var flightTo by remember { mutableFloatStateOf(2f) }
    val flight = remember { Animatable(0f) }
    val fall = remember { Animatable(0f) }

    fun restart() {
        platforms = JumpKit.nextPlatforms(16, Random.Default)
        currentIndex = 0
        score = 0
        over = false
        perfect = false
        landedX = 2f
        flightFrom = 2f
        flightTo = 2f
        chargeT = 0f
    }

    fun release() {
        if (!charging) return
        charging = false
        chargeT = 0f
        val charge = System.currentTimeMillis() - chargeStart
        val distance = JumpKit.distanceFor(charge)
        val from = platforms[currentIndex]
        val next = JumpKit.landing(from.center, distance, platforms)
        val ok = next >= 0 && next != currentIndex
        val isPerfect = ok && JumpKit.perfect(from.center, distance, platforms[next])

        flightFrom = landedX
        flightTo = landedX + distance
        scope.launch {
            flight.snapTo(0f)
            flight.animateTo(1f, tween(if (ok) 300 else 360, easing = FastOutSlowInEasing))
            if (ok) {
                landedX = flightTo
                perfect = isPerfect
                score += if (isPerfect) JumpKit.PERFECT_BONUS else 1
                currentIndex = next
                if (score > best) {
                    best = score
                    prefs.edit().putInt("best", best).apply()
                }
            } else {
                over = true
                if (score > best) {
                    best = score
                    prefs.edit().putInt("best", best).apply()
                }
                fall.snapTo(0f)
                fall.animateTo(1f, tween(520))
            }
        }
    }

    // 蓄力进度：每帧刷一次，让底部的条真的在走
    LaunchedEffect(charging) {
        if (!charging) {
            chargeT = 0f
            return@LaunchedEffect
        }
        while (true) {
            chargeT = ((System.currentTimeMillis() - chargeStart).toFloat() / JumpKit.MAX_CHARGE)
                .coerceIn(0f, 1f)
            delay(16)
        }
    }

    Scaffold(containerColor = Color.Transparent) { _ ->
        GameStage {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.size(10.dp))
            GameHeader(
                title = "跳一跳",
                subtitle = when {
                    over -> "掉下去了 · 点一下重来"
                    charging -> "蓄力中… 松手起跳"
                    else -> "长按蓄力 · 松手起跳 · 落在块上才算数"
                },
                accent = GamePalette.Mint,
            )
            Spacer(Modifier.size(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScorePill("得分", score.toString(), GamePalette.Gold)
                ScorePill("最高", best.toString(), GamePalette.Mint)
                if (perfect) ScorePill("完美", "×${JumpKit.PERFECT_BONUS}", GamePalette.Violet)
            }

            Box(Modifier.fillMaxWidth().weight(1f)) {
                Canvas(Modifier.fillMaxSize()) {
                    val perUnit = size.width / 6f
                    val baseY = size.height * 0.70f
                    val u = perUnit
                    val camX = flightFrom + (flightTo - flightFrom) * flight.value
                    val palette = listOf(
                        Color(0xFF5AB0FF), Color(0xFF4FD1A5), Color(0xFFE9B949),
                        Color(0xFFEF6F6C), Color(0xFF9A8CF0), Color(0xFF48C9C9),
                    )

                    fun sx(worldX: Float) = (worldX - camX + 2.2f) * perUnit

                    // 星空：散点 + 一枚月亮，把上面这片天填满
                    var sd = 20240118
                    repeat(46) {
                        sd = (sd * 1103515245 + 12345) and 0x7fffffff
                        val sxStar = (sd % 1000) / 1000f * size.width
                        val syStar = (sd / 1000 % 620) / 620f * baseY * 0.92f
                        val r = u * (0.008f + (sd % 7) / 900f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f + (sd % 50) / 320f),
                            radius = r,
                            center = Offset(sxStar, syStar),
                        )
                    }
                    run {
                        val mx = size.width * 0.80f
                        val my = baseY * 0.20f
                        val mr = u * 0.30f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFEDE3C8).copy(alpha = 0.16f), Color.Transparent),
                                center = Offset(mx, my),
                                radius = mr * 3.4f,
                            ),
                            radius = mr * 3.4f,
                            center = Offset(mx, my),
                        )
                        drawCircle(Color(0xFFF2E9D0).copy(alpha = 0.90f), mr, Offset(mx, my))
                        drawCircle(Color(0xFFDCCFAA).copy(alpha = 0.5f), mr * 0.22f, Offset(mx - mr * 0.24f, my - mr * 0.18f))
                    }
                    // 云带：两条横着的柔光，压住天空和大地的分界
                    listOf(0.30f to 0.16f, 0.48f to 0.10f).forEach { (hf, alpha) ->
                        val cy = baseY * hf
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, GamePalette.Sky.copy(alpha = alpha), Color.Transparent),
                                startY = cy - u * 0.5f,
                                endY = cy + u * 0.5f,
                            ),
                            topLeft = Offset(0f, cy - u * 0.5f),
                            size = Size(size.width, u),
                        )
                    }

                    // 夜空：一抹从地平线升起来的光
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, GamePalette.Sky.copy(alpha = 0.14f)),
                            startY = baseY - u * 2.6f,
                            endY = baseY,
                        ),
                        topLeft = Offset(0f, baseY - u * 2.6f),
                        size = Size(size.width, u * 2.6f),
                    )
                    // 远处城市剪影：几组高低不同的楼，交代「前面还有很远」
                    val skyline = 9
                    var bx = -u * 0.4f
                    var seed = 7
                    repeat(skyline) {
                        seed = (seed * 1103515245 + 12345) and 0x7fffffff
                        val w = u * (0.22f + (seed % 40) / 100f)
                        val h = u * (0.35f + (seed % 70) / 100f)
                        drawRect(
                            color = Color(0xFF1B2740).copy(alpha = 0.85f),
                            topLeft = Offset(bx, baseY - h),
                            size = Size(w, h),
                        )
                        // 楼里几扇亮着的窗
                        if (seed % 3 == 0) {
                            drawRect(
                                color = GamePalette.Gold.copy(alpha = 0.22f),
                                topLeft = Offset(bx + w * 0.3f, baseY - h + h * 0.2f),
                                size = Size(w * 0.4f, h * 0.16f),
                            )
                        }
                        bx += w + u * 0.10f
                    }
                    // 地平线下压一层暗面，别让台面悬在虚空里
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF101A2C), Color(0xFF0A1120)),
                            startY = baseY,
                            endY = size.height,
                        ),
                        topLeft = Offset(0f, baseY),
                        size = Size(size.width, size.height - baseY),
                    )
                    drawLine(
                        color = GamePalette.Sky.copy(alpha = 0.18f),
                        start = Offset(0f, baseY),
                        end = Offset(size.width, baseY),
                        strokeWidth = 1.4f,
                    )
                    // 地平线下的一团余光，撑住下半屏
                    run {
                        val gx = size.width * 0.5f
                        val gy = baseY + u * 0.5f
                        drawRect(
                            brush = Brush.radialGradient(
                                listOf(GamePalette.Sky.copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(gx, gy),
                                radius = size.height - baseY,
                            ),
                            topLeft = Offset(0f, baseY),
                            size = Size(size.width, size.height - baseY),
                        )
                    }

                    // 台面：顶面 + 立面 + 影子
                    val topH = u * 0.17f
                    val faceH = u * 0.30f
                    platforms.forEachIndexed { i, p ->
                        if (i < currentIndex - 1 || i > currentIndex + 7) return@forEachIndexed
                        val left = sx(p.center - p.width / 2)
                        val w = p.width * perUnit
                        if (left > size.width + u || left + w < -u) return@forEachIndexed
                        val color = palette[i % palette.size]
                        // 影子
                        drawOval(
                            color = Color.Black.copy(alpha = 0.28f),
                            topLeft = Offset(left + w * 0.06f, baseY + faceH + u * 0.04f),
                            size = Size(w * 0.88f, u * 0.14f),
                        )
                        // 立面
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(color.copy(alpha = 0.55f), lerp(color, Color.Black, 0.72f)),
                                startY = baseY,
                                endY = baseY + faceH,
                            ),
                            topLeft = Offset(left, baseY),
                            size = Size(w, faceH),
                        )
                        // 顶面
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(lerp(color, Color.White, 0.42f), color, lerp(color, Color.Black, 0.18f)),
                                startY = baseY - topH,
                                endY = baseY,
                            ),
                            topLeft = Offset(left, baseY - topH),
                            size = Size(w, topH),
                            cornerRadius = CornerRadius(topH * 0.5f, topH * 0.5f),
                        )
                        // 顶面高光
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.22f),
                            topLeft = Offset(left + w * 0.06f, baseY - topH + topH * 0.16f),
                            size = Size(w * 0.88f, topH * 0.30f),
                            cornerRadius = CornerRadius(topH * 0.4f, topH * 0.4f),
                        )
                        // 目标块标一个小圆点，方便对中心
                        if (i > currentIndex) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f),
                                radius = u * 0.035f,
                                center = Offset(left + w / 2f, baseY - topH * 0.5f),
                            )
                        }
                    }

                    // 玩家：蓄力时压扁，飞行时沿抛物线
                    val squash = if (charging) 1f - chargeT * 0.28f else 1f
                    val px = sx(flightFrom + (flightTo - flightFrom) * flight.value)
                    val arc = sin(flight.value * Math.PI).toFloat() * u * 0.85f
                    val groundY = baseY - topH + if (over) fall.value * u * 2.6f else 0f
                    val bodyH = u * 0.40f * squash
                    val bodyW = u * 0.24f / squash.coerceAtLeast(0.7f)
                    val footY = groundY - arc

                    drawOval(
                        color = Color.Black.copy(alpha = 0.30f * (1f - arc / (u * 0.85f)).coerceIn(0f, 1f)),
                        topLeft = Offset(px - bodyW * 0.62f, groundY + u * 0.02f),
                        size = Size(bodyW * 1.24f, u * 0.10f),
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFFF9A8F), Color(0xFFE14B45))),
                        topLeft = Offset(px - bodyW / 2f, footY - bodyH),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(bodyW * 0.46f, bodyW * 0.46f),
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(px - bodyW * 0.32f, footY - bodyH + bodyH * 0.10f),
                        size = Size(bodyW * 0.64f, bodyH * 0.20f),
                        cornerRadius = CornerRadius(bodyW * 0.3f, bodyW * 0.3f),
                    )
                    // 眼睛
                    drawCircle(Color(0xFF0B1220), bodyW * 0.10f, Offset(px + bodyW * 0.16f, footY - bodyH * 0.72f))
                }

                if (over) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xE60C1424))
                                .padding(horizontal = 28.dp, vertical = 20.dp),
                        ) {
                            Text("掉下去了", color = GamePalette.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.size(6.dp))
                            Text("得分 $score · 最高 $best", color = GamePalette.TextDim, fontSize = 11.sp)
                            Spacer(Modifier.size(14.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(GamePalette.Gold, Color(0xFFF2D27C))))
                                    .clickable { restart() }
                                    .padding(horizontal = 26.dp, vertical = 10.dp),
                            ) {
                                Text("再来一次", color = Color(0xFF20180A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 蓄力键：整块可长按，进度直接染在键身上
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1B2740))
                    .pointerInput(over) {
                        detectTapGestures(
                            onPress = {
                                if (over) return@detectTapGestures
                                charging = true
                                chargeStart = System.currentTimeMillis()
                                tryAwaitRelease()
                                release()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                // 进度填充
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = Color.Transparent,
                        size = size,
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    )
                    if (chargeT > 0.001f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(GamePalette.Mint, GamePalette.Gold, GamePalette.Coral),
                            ),
                            size = Size(size.width * chargeT, size.height),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        )
                    }
                }
                Text(
                    when {
                        charging -> "蓄力 ${(chargeT * 100).toInt()}%"
                        over -> "点上面再来一次"
                        else -> "按住蓄力 · 松手起跳"
                    },
                    color = if (chargeT > 0.55f) Color(0xFF20180A) else GamePalette.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.size(18.dp))
        }
    }
}
