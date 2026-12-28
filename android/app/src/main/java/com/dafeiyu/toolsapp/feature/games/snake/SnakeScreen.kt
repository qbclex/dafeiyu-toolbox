package com.dafeiyu.toolsapp.feature.games.snake

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.minigames.GameHeader
import com.dafeiyu.toolsapp.feature.minigames.GamePalette
import com.dafeiyu.toolsapp.feature.minigames.GameStage
import com.dafeiyu.toolsapp.feature.minigames.PadKey
import com.dafeiyu.toolsapp.feature.minigames.ScorePill
import com.dafeiyu.toolsapp.feature.minigames.disc
import com.dafeiyu.toolsapp.feature.minigames.glazeTile
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * 贪吃蛇屏 —— 屏入口 `jld.A`，屏内 Composable body `b1b.b`。
 *
 * 界面走小游戏统一的深色舞台：自绘台面、得分胶囊、自绘方向键，
 * 支持在棋盘上滑动转向，中央键兼「开始 / 暂停 / 继续」。
 */
@Composable
fun SnakeScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("minigame_snake", 0) }

    var mode by remember { mutableStateOf(Mode.Classic) }
    var engine by remember { mutableStateOf(SnakeEngine(Settings(mode = Mode.Classic))) }
    val tick = remember { mutableIntStateOf(0) }
    val version = tick.intValue
    var best by remember { mutableIntStateOf(prefs.getInt("best", 0)) }
    var flash by remember { mutableIntStateOf(0) }
    var lastScore by remember { mutableIntStateOf(0) }

    fun reset(m: Mode) {
        mode = m
        engine = SnakeEngine(Settings(mode = m))
        lastScore = 0
        tick.intValue++
    }

    LaunchedEffect(engine) {
        while (true) {
            if (engine.state == SnakeState.Running) {
                val now = System.nanoTime()
                delay(engine.tickMillis(now))
                engine.step(System.nanoTime())
                tick.intValue++
            } else {
                delay(30)
            }
        }
    }

    // 得分变化：台面闪光 + 记最高分
    LaunchedEffect(version) {
        val gained = engine.score - lastScore
        if (gained > 0) flash++
        lastScore = engine.score
        if (engine.score > best) {
            best = engine.score
            prefs.edit().putInt("best", best).apply()
        }
    }

    val mutableModes = remember { Mode.entries.filter { it != Mode.Duel } }
    // 生效中的道具效果（version 变化时才重算）
    val activeEffects = remember(version) {
        val now = System.nanoTime()
        Effect.entries.filter { engine.active(it, now) }
    }

    Scaffold(containerColor = Color.Transparent) { _ ->
        GameStage {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.size(10.dp))
            GameHeader(
                title = "贪吃蛇",
                subtitle = mode.subtitle,
                accent = GamePalette.Mint,
                trailing = {
                    IconButton(onClick = { reset(mode) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "重开", tint = GamePalette.TextDim)
                    }
                },
            )
            Spacer(Modifier.size(10.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                mutableModes.forEach { m ->
                    ModeChip(m.label, m == mode) { reset(m) }
                }
            }
            Spacer(Modifier.size(10.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScorePill("得分", engine.score.toString(), GamePalette.Gold)
                ScorePill("最高", best.toString(), GamePalette.Mint)
                ScorePill("长", engine.length.toString(), GamePalette.Sky)
                Spacer(Modifier.weight(1f))
                if (mode == Mode.Sprint && engine.state != SnakeState.Idle) {
                    ScorePill("剩余", "%.1fs".format(engine.remainingMs(System.nanoTime()) / 1000f), GamePalette.Coral)
                }
            }
            if (engine.combo > 1 || engine.level > 1 || activeEffects.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (engine.level > 1) ScorePill("等级", engine.level.toString(), GamePalette.Violet)
                    if (engine.combo > 1) ScorePill("连击", "×${engine.combo}", GamePalette.Coral)
                    activeEffects.forEach { ScorePill(effectLabel(it), "生效中", GamePalette.Mint) }
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .aspectRatio(if (engine.s.rows > 0) engine.s.cols.toFloat() / engine.s.rows else 1f),
                ) {
                    BoardCanvas(engine, tick)
                    FlashOverlay(flash)
                    StatusOverlay(
                        state = engine.state,
                        reason = engine.endReason,
                        score = engine.score,
                        length = engine.length,
                        onStart = {
                            engine.start(System.nanoTime())
                            tick.intValue++
                        },
                        onResume = {
                            engine.resume()
                            tick.intValue++
                        },
                    )
                }
            }

            Spacer(Modifier.size(4.dp))
            ControlPad(
                centerLabel = when (engine.state) {
                    SnakeState.Running -> "❚❚"
                    SnakeState.Paused -> "▶"
                    else -> "▶"
                },
                onDir = {
                    engine.turn(it)
                    tick.intValue++
                },
                onCenter = {
                    when (engine.state) {
                        SnakeState.Idle, SnakeState.Finished -> engine.start(System.nanoTime())
                        SnakeState.Running -> engine.pause()
                        SnakeState.Paused -> engine.resume()
                        else -> Unit
                    }
                    tick.intValue++
                },
            )
            Spacer(Modifier.size(18.dp))
        }
    }
}

/** 模式胶囊：深底 + 选中描金边，不用 Material Chip 的白底。 */
@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = if (selected) GamePalette.Gold else GamePalette.TextDim
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** 吃到东西时台面上一闪的白光，很轻，只负责「有反应」。 */
@Composable
private fun FlashOverlay(trigger: Int) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(1f)
        progress.animateTo(0f, tween(280))
    }
    Canvas(Modifier.fillMaxSize()) {
        val a = progress.value
        if (a <= 0.01f) return@Canvas
        drawRoundRect(
            color = Color.White.copy(alpha = a * 0.10f),
            size = size,
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
        )
    }
}

/**
 * 未开始 / 暂停 / 终局时的覆盖层。
 *
 * 原来这几种状态全靠底下那排 Material 按钮，玩家看不出现在能不能动；
 * 现在直接盖在台面上，一句话 + 一个键，不用犹豫。
 */
@Composable
private fun StatusOverlay(
    state: SnakeState,
    reason: EndReason?,
    score: Int,
    length: Int,
    onStart: () -> Unit,
    onResume: () -> Unit,
) {
    if (state == SnakeState.Running || state == SnakeState.Countdown) return
    val (title, hint, action, actionLabel) = when (state) {
        SnakeState.Idle -> Overlay("准备出发", "滑动台面或用下方方向键转向", onStart, "开始")
        SnakeState.Paused -> Overlay("已暂停", "身体还在原地等你", onResume, "继续")
        SnakeState.Finished -> Overlay(
            reason?.label ?: "终局",
            "得分 $score · 身长 $length",
            onStart,
            "再来一局",
        )
        else -> Overlay("终局", "", onStart, "重开")
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // 只在中间立一张深色卡片，台面和蛇都还看得见——终局时能看清自己死在哪
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xE60C1424))
                .padding(horizontal = 28.dp, vertical = 20.dp),
        ) {
            Text(title, color = GamePalette.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (hint.isNotEmpty()) {
                Spacer(Modifier.size(6.dp))
                Text(hint, color = GamePalette.TextDim, fontSize = 11.sp)
            }
            Spacer(Modifier.size(14.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFE9B949), Color(0xFFF2D27C))))
                    .clickable { action() }
                    .padding(horizontal = 26.dp, vertical = 10.dp),
            ) {
                Text(actionLabel, color = Color(0xFF20180A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class Overlay(
    val title: String,
    val hint: String,
    val action: () -> Unit,
    val actionLabel: String,
)

@Composable
private fun BoardCanvas(engine: SnakeEngine, tick: MutableIntState) {
    val measurer = rememberTextMeasurer()
    val s = engine.s

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .pointerInput(engine) {
                    var dx = 0f
                    var dy = 0f
                    detectDragGestures(
                        onDragStart = {
                            dx = 0f
                            dy = 0f
                        },
                        onDragEnd = {
                            if (abs(dx) > abs(dy) && abs(dx) > 30f) {
                                engine.turn(if (dx > 0) Dir.Right else Dir.Left)
                            } else if (abs(dy) > 30f) {
                                engine.turn(if (dy > 0) Dir.Down else Dir.Up)
                            }
                        },
                    ) { change, drag ->
                        change.consume()
                        dx += drag.x
                        dy += drag.y
                    }
                },
        ) {
            // 必须在这个 lambda 内读一次 tick：Canvas 的绘制不会因为重组自动失效，
            // 只有在 draw 阶段读到的 snapshot state 变化才会真正触发重绘。
            @Suppress("UNUSED_EXPRESSION") tick.intValue
            val cw = size.width / s.cols
            val ch = size.height / s.rows
            val pad = minOf(cw, ch) * 0.06f

            // 台面：深色渐变 + 极淡网格
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1A2540), Color(0xFF0E1626))),
                size = size,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            )
            // 顶部一层柔光，让台面不像一块死板的色块
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(GamePalette.Sky.copy(alpha = 0.10f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.42f,
                ),
                size = size,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                size = size,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 1.2f),
            )
            for (c in 0..s.cols) {
                drawLine(Color.White.copy(alpha = 0.028f), Offset(c * cw, 0f), Offset(c * cw, size.height), 1f)
            }
            for (r in 0..s.rows) {
                drawLine(Color.White.copy(alpha = 0.024f), Offset(0f, r * ch), Offset(size.width, r * ch), 1f)
            }

            // 障碍：立起来的石块
            for (r in 0 until s.rows) for (c in 0 until s.cols) {
                val i = r * s.cols + c
                if (engine.grid.kind[i] != 1) continue
                val topLeft = Offset(c * cw + pad, r * ch + pad)
                val cs = Size(cw - pad * 2, ch - pad * 2)
                glazeTile(topLeft, cs, Color(0xFF4A5670), corner = pad * 1.8f, highlight = 0.16f)
            }

            // 蛇身：尾巴深、头亮；块与块之间补连接带，看起来是一整条
            val body = engine.bodyCells
            if (body.isNotEmpty()) {
                body.forEachIndexed { idx, cell ->
                    val t = if (body.size > 1) idx / (body.size - 1f) else 1f
                    val color = lerp(Color(0xFF2E7BE6), Color(0xFF62E0B8), t)
                    val r = cell / s.cols
                    val c = cell % s.cols
                    val topLeft = Offset(c * cw + pad, r * ch + pad)
                    val cs = Size(cw - pad * 2, ch - pad * 2)
                    if (idx < body.lastIndex) {
                        val next = body[idx + 1]
                        val nr = next / s.cols
                        val nc = next % s.cols
                        val mid = Offset((c + nc) * cw / 2f + cw / 2f, (r + nr) * ch / 2f + ch / 2f)
                        if (r == nr || c == nc) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(mid.x - cs.width / 2f, mid.y - cs.height / 2f),
                                size = cs,
                                cornerRadius = CornerRadius(pad * 1.2f, pad * 1.2f),
                            )
                        }
                    }
                    glazeTile(
                        topLeft,
                        cs,
                        color,
                        corner = pad * 1.9f,
                        highlight = if (idx == body.lastIndex) 0.34f else 0.20f,
                    )
                }

                // 头：一对眼睛，朝行进方向
                val head = body.last()
                val hr = head / s.cols
                val hc = head % s.cols
                val hx = hc * cw + cw / 2
                val hy = hr * ch + ch / 2
                val eyeR = minOf(cw, ch) * 0.085f
                val fwd = when (engine.dir) {
                    Dir.Up -> Offset(0f, -1f)
                    Dir.Down -> Offset(0f, 1f)
                    Dir.Left -> Offset(-1f, 0f)
                    Dir.Right -> Offset(1f, 0f)
                }
                val side = Offset(-fwd.y, fwd.x)
                listOf(1f, -1f).forEach { sign ->
                    val e = Offset(
                        hx + fwd.x * cw * 0.16f + side.x * sign * cw * 0.18f,
                        hy + fwd.y * ch * 0.16f + side.y * sign * ch * 0.18f,
                    )
                    drawCircle(Color(0xFF0B1220), eyeR, e)
                    drawCircle(Color.White, eyeR * 0.55f, Offset(e.x - eyeR * 0.2f, e.y - eyeR * 0.2f))
                }
            }

            // 食物/道具：外圈光晕 + 立体圆 + 字
            engine.markers.forEach { m ->
                val r = m.cell / s.cols
                val c = m.cell % s.cols
                val cx = c * cw + cw / 2
                val cy = r * ch + ch / 2
                val base = minOf(cw, ch)
                val color = itemColor(m.item)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(color.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = base * 0.75f,
                    ),
                    radius = base * 0.75f,
                    center = Offset(cx, cy),
                )
                disc(Offset(cx, cy), base * 0.31f, color)
                val layout = measurer.measure(
                    itemLabel(m.item),
                    style = TextStyle(
                        color = Color.White,
                        fontSize = (base * 0.30f).toSp(),
                        fontWeight = FontWeight.Bold,
                    ),
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f),
                )
            }
        }
    }
}

private fun effectLabel(e: Effect): String = when (e) {
    Effect.Rush -> "加速"
    Effect.Calm -> "减速"
    Effect.Phase -> "穿行"
    Effect.Magnet -> "磁吸"
    Effect.Double -> "双倍"
    Effect.Freeze -> "冻结"
}

private fun itemLabel(item: Item): String = when (item) {
    Item.Apple -> "果"
    Item.Golden -> "金"
    Item.Rush -> "速"
    Item.Calm -> "缓"
    Item.Trim -> "剪"
    Item.Phase -> "穿"
    Item.Magnet -> "磁"
    Item.Double -> "双"
    Item.Freeze -> "冻"
    Item.Toxin -> "毒"
}

private fun itemColor(item: Item): Color = when (item) {
    Item.Apple -> Color(0xFFE53935)
    Item.Golden -> Color(0xFFFFB300)
    Item.Rush -> Color(0xFFFB8C00)
    Item.Calm -> Color(0xFF1E88E5)
    Item.Trim -> Color(0xFF8E24AA)
    Item.Phase -> Color(0xFF00ACC1)
    Item.Magnet -> Color(0xFFD81B60)
    Item.Double -> Color(0xFF43A047)
    Item.Freeze -> Color(0xFF64B5F6)
    Item.Toxin -> Color(0xFF2E7D32)
}

@Composable
private fun ControlPad(centerLabel: String, onDir: (Dir) -> Unit, onCenter: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        PadKey("↑", { onDir(Dir.Up) }, GamePalette.Sky)
        Spacer(Modifier.size(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PadKey("←", { onDir(Dir.Left) }, GamePalette.Sky)
            Spacer(Modifier.size(6.dp))
            PadKey(centerLabel, onCenter, GamePalette.Gold, fontSize = 15.sp)
            Spacer(Modifier.size(6.dp))
            PadKey("→", { onDir(Dir.Right) }, GamePalette.Sky)
        }
        Spacer(Modifier.size(6.dp))
        PadKey("↓", { onDir(Dir.Down) }, GamePalette.Sky)
    }
}
