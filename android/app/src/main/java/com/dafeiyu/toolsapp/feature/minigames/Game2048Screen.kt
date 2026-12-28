package com.dafeiyu.toolsapp.feature.minigames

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.text.toast
import kotlin.math.abs

/**
 * 2048：毛毡台面 + 光泽方块 + 合并粒子。
 *
 * 逻辑仍然全在 Game2048Kit 里，这一层只管「看起来像个游戏」：
 * 深色舞台、带高光的方块、得分飘字、滑动手势。
 */
@Composable
fun Game2048Screen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("minigame_2048", 0) }
    val measurer = rememberTextMeasurer()

    var state by remember { mutableStateOf(Game2048Kit.start()) }
    var best by remember { mutableIntStateOf(prefs.getInt("best", 0)) }
    var lastScore by remember { mutableIntStateOf(state.score) }
    var burstKey by remember { mutableIntStateOf(0) }
    var floatKey by remember { mutableIntStateOf(0) }
    var floatText by remember { mutableStateOf("") }

    fun restart() {
        state = Game2048Kit.start()
        lastScore = 0
    }

    LaunchedEffect(state.score) {
        val gained = state.score - lastScore
        if (gained > 0) {
            burstKey++
            floatText = "+$gained"
            floatKey++
        }
        lastScore = state.score
        if (state.score > best) {
            best = state.score
            prefs.edit().putInt("best", best).apply()
        }
    }

    Scaffold(containerColor = Color.Transparent) { _ ->
        GameStage {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.size(10.dp))
            GameHeader(
                title = "2048",
                subtitle = "滑动合并同数方块 · 凑出 2048",
                accent = GamePalette.Gold,
                trailing = {
                    IconButton(onClick = { restart() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "重开", tint = GamePalette.TextDim)
                    }
                },
            )
            Spacer(Modifier.size(12.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScorePill("得分", state.score.toString(), GamePalette.Gold)
                ScorePill("最高", best.toString(), GamePalette.Mint)
                Spacer(Modifier.weight(1f))
                if (state.won) ScorePill("已达成", "2048", GamePalette.Violet)
            }
            Spacer(Modifier.size(12.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(1f),
            ) {
                GamePanel(Modifier.fillMaxSize()) {
                    var dx by remember { mutableStateOf(0f) }
                    var dy by remember { mutableStateOf(0f) }
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(state.over) {
                                if (state.over) return@pointerInput
                                detectDragGestures(
                                    onDragStart = {
                                        dx = 0f
                                        dy = 0f
                                    },
                                    onDragEnd = {
                                        if (abs(dx) > abs(dy) && abs(dx) > 40f) {
                                            state = Game2048Kit.move(
                                                state,
                                                if (dx > 0) Game2048Kit.Dir.RIGHT else Game2048Kit.Dir.LEFT,
                                            )
                                        } else if (abs(dy) > 40f) {
                                            state = Game2048Kit.move(
                                                state,
                                                if (dy > 0) Game2048Kit.Dir.DOWN else Game2048Kit.Dir.UP,
                                            )
                                        }
                                    },
                                ) { change, drag ->
                                    change.consume()
                                    dx += drag.x
                                    dy += drag.y
                                }
                            },
                    ) {
                        val gap = size.width * 0.026f
                        val cell = (size.width - gap * 5) / 4f
                        for (r in 0 until 4) {
                            for (c in 0 until 4) {
                                val v = state.cells[r * 4 + c]
                                val x = gap + c * (cell + gap)
                                val y = gap + r * (cell + gap)
                                if (v == 0) {
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            listOf(Color(0xFF16203A), Color(0xFF111A2C)),
                                            startY = y,
                                            endY = y + cell,
                                        ),
                                        topLeft = Offset(x, y),
                                        size = Size(cell, cell),
                                        cornerRadius = CornerRadius(cell * 0.15f, cell * 0.15f),
                                    )
                                } else {
                                    glazeTile(
                                        topLeft = Offset(x, y),
                                        size = Size(cell, cell),
                                        color = tileColor(v),
                                        corner = cell * 0.15f,
                                        highlight = if (v <= 4) 0.30f else 0.22f,
                                    )
                                    val style = TextStyle(
                                        color = if (v <= 4) Color(0xFF4A3B2A) else Color.White,
                                        fontSize = (cell * if (v >= 1024) 0.28f else if (v >= 128) 0.33f else 0.40f).toSp(),
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val layout = measurer.measure(v.toString(), style)
                                    drawText(
                                        layout,
                                        topLeft = Offset(
                                            x + (cell - layout.size.width) / 2f,
                                            y + (cell - layout.size.height) / 2f,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
                // 得分时从棋盘中心炸一圈金屑，再飘一个 +N
                Burst(
                    trigger = burstKey,
                    origin = Offset(0f, 0f),
                    color = GamePalette.Gold,
                    modifier = Modifier.fillMaxSize(),
                    count = 16,
                )
                FloatingScore(
                    trigger = floatKey,
                    text = floatText,
                    origin = Offset(0f, 0f),
                    color = GamePalette.Gold,
                    modifier = Modifier.fillMaxSize(),
                )
                if (state.over) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xDD0B1220)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text("没空格了", color = GamePalette.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.size(6.dp))
                        Text("本局 ${state.score} 分 · 最高 $best", color = GamePalette.TextDim, fontSize = 12.sp)
                        Spacer(Modifier.size(12.dp))
                        TextButton(onClick = { restart() }) { Text("再来一局", color = GamePalette.Gold) }
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            Text(
                "也可以直接在棋盘上滑动",
                color = GamePalette.TextDim.copy(alpha = 0.7f),
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            )
            Spacer(Modifier.size(10.dp))
            DirectionPad(
                onLeft = { state = Game2048Kit.move(state, Game2048Kit.Dir.LEFT) },
                onUp = { state = Game2048Kit.move(state, Game2048Kit.Dir.UP) },
                onDown = { state = Game2048Kit.move(state, Game2048Kit.Dir.DOWN) },
                onRight = { state = Game2048Kit.move(state, Game2048Kit.Dir.RIGHT) },
                onRestart = { restart() },
            )
            Spacer(Modifier.size(20.dp))
        }
    }
}

/** 方向键：四向 + 中央重开，圆角深底。 */
@Composable
private fun DirectionPad(
    onLeft: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRight: () -> Unit,
    onRestart: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        PadKey("↑", onUp)
        Spacer(Modifier.size(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PadKey("←", onLeft)
            Spacer(Modifier.size(6.dp))
            PadKey("↻", onRestart, accent = GamePalette.Gold)
            Spacer(Modifier.size(6.dp))
            PadKey("→", onRight)
        }
        Spacer(Modifier.size(6.dp))
        PadKey("↓", onDown)
    }
}

private fun tileColor(v: Int): Color = when (v) {
    2 -> Color(0xFFF3E7D3)
    4 -> Color(0xFFF0DDBB)
    8 -> Color(0xFFF2B179)
    16 -> Color(0xFFF59563)
    32 -> Color(0xFFF67C5F)
    64 -> Color(0xFFF65E3B)
    128 -> Color(0xFFEDCF72)
    256 -> Color(0xFFEDCC61)
    512 -> Color(0xFFEDC850)
    1024 -> Color(0xFFEDC53F)
    else -> Color(0xFFEDC22E)
}
