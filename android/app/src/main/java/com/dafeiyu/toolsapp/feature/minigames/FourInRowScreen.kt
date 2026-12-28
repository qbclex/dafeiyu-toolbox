package com.dafeiyu.toolsapp.feature.minigames

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.ui.shell.Feedback
import kotlinx.coroutines.delay
import kotlin.math.min

/**
 * 四子棋：木纹台面 + 玻璃弹珠棋子，最后一手带光标，连四的子会亮起来。
 * 三档人机 + 同屏双人不变，逻辑全在 FourInRowKit。
 */
@Composable
fun FourInRowScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val modes = listOf("简单", "普通", "困难", "双人")
    var mode by remember { mutableIntStateOf(1) }
    var state by remember { mutableStateOf(FourInRowKit.State()) }
    var lastMoves by remember { mutableIntStateOf(0) }

    val vsAi = mode < 3
    LaunchedEffect(state) {
        if (vsAi && state.winner == 0 && state.turn == FourInRowKit.P2) {
            delay(320)
            val col = FourInRowKit.aiMove(state, mode)
            if (col >= 0) state = FourInRowKit.drop(state, col)
        }
    }
    LaunchedEffect(state.moves) {
        if (state.moves > lastMoves) Feedback.tap(context)
        lastMoves = state.moves
    }

    fun tap(col: Int) {
        if (state.winner != 0 || (vsAi && state.turn == FourInRowKit.P2)) return
        val next = FourInRowKit.drop(state, col)
        if (next !== state) state = next
    }

    val winCells = remember(state) { winningCells(state) }
    val status = when {
        state.winner == FourInRowKit.P1 -> "红方连成四子"
        state.winner == FourInRowKit.P2 -> if (vsAi) "电脑连成四子" else "黄方连成四子"
        FourInRowKit.isDraw(state) -> "下满了，和棋"
        vsAi && state.turn == FourInRowKit.P2 -> "电脑在想…"
        else -> if (vsAi) "轮到你了" else if (state.turn == FourInRowKit.P1) "红方落子" else "黄方落子"
    }

    Scaffold(containerColor = Color.Transparent) { _ ->
        GameStage {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.size(10.dp))
            GameHeader(
                title = "四子棋",
                subtitle = "选一列落子 · 横竖斜先连成四子",
                accent = GamePalette.Coral,
                trailing = {
                    IconButton(onClick = { state = FourInRowKit.State() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "重开", tint = GamePalette.TextDim)
                    }
                },
            )
            Spacer(Modifier.size(10.dp))

            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                modes.forEachIndexed { index, label ->
                    ModeChip(
                        label = label,
                        active = mode == index,
                        accent = if (index == 3) GamePalette.Violet else GamePalette.Coral,
                    ) {
                        mode = index
                        state = FourInRowKit.State()
                    }
                }
            }
            Spacer(Modifier.size(10.dp))

            // 回合指示：两枚小棋子，亮的那枚是当前执子方
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TurnDot(Color(0xFFE14B45), active = state.winner == 0 && state.turn == FourInRowKit.P1, label = "红")
                Spacer(Modifier.size(14.dp))
                TurnDot(Color(0xFFF2C94C), active = state.winner == 0 && state.turn == FourInRowKit.P2, label = "黄")
                Spacer(Modifier.weight(1f))
                Text(status, color = if (state.winner != 0) GamePalette.Gold else GamePalette.TextDim, fontSize = 12.sp)
            }
            Spacer(Modifier.size(10.dp))

            // 棋盘在剩余空间里垂直居中，别让底下空一大块
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .aspectRatio(FourInRowKit.COLS / FourInRowKit.ROWS.toFloat() * 1.04f),
                ) {
                    GamePanel(Modifier.fillMaxSize(), corner = 24.dp) {
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(state, mode) {
                            detectTapGestures { pos ->
                                val w = size.width / FourInRowKit.COLS.toFloat()
                                val col = (pos.x / w).toInt().coerceIn(0, FourInRowKit.COLS - 1)
                                tap(col)
                            }
                        },
                    ) {
                        val cellW = size.width / FourInRowKit.COLS
                        val cellH = size.height / FourInRowKit.ROWS
                        val r = min(cellW, cellH) * 0.40f
                        // 台面：一层木色渐变 + 细竖线
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF2A2A46), Color(0xFF1C2238)),
                            ),
                            size = size,
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        )
                        for (c in 1 until FourInRowKit.COLS) {
                            drawLine(
                                Color.White.copy(alpha = 0.035f),
                                Offset(c * cellW, 8.dp.toPx()),
                                Offset(c * cellW, size.height - 8.dp.toPx()),
                                1f,
                            )
                        }
                        for (row in 0 until FourInRowKit.ROWS) {
                            for (col in 0 until FourInRowKit.COLS) {
                                val cx = (col + 0.5f) * cellW
                                val cy = (row + 0.5f) * cellH
                                val center = Offset(cx, cy)
                                // 孔位：暗底 + 上沿阴影
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color(0xFF2A3654), Color(0xFF141C30)),
                                        center = Offset(cx, cy - r * 0.35f),
                                        radius = r * 1.5f,
                                    ),
                                    radius = r,
                                    center = center,
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.06f),
                                    radius = r,
                                    center = center,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f),
                                )
                                when (FourInRowKit.cell(state, row, col)) {
                                    FourInRowKit.P1 -> disc(center, r * 0.94f, Color(0xFFE14B45))
                                    FourInRowKit.P2 -> disc(center, r * 0.94f, Color(0xFFF2C94C))
                                }
                                if (winCells.contains(row to col)) {
                                    drawCircle(
                                        color = GamePalette.Gold.copy(alpha = 0.85f),
                                        radius = r * 0.98f,
                                        center = center,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(2.4f),
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }

            Spacer(Modifier.size(14.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScorePill("落子", "${state.moves} / 42", GamePalette.Sky)
                Spacer(Modifier.size(8.dp))
                ScorePill(if (vsAi) "对手" else "模式", if (vsAi) modes[mode] else "同屏双人", GamePalette.Violet)
            }
            Spacer(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun TurnDot(color: Color, active: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(14.dp)) {
            if (active) drawCircle(color.copy(alpha = 0.28f), radius = size.minDimension / 2f)
            disc(Offset(size.width / 2f, size.height / 2f), size.minDimension * 0.34f, color)
        }
        Spacer(Modifier.size(5.dp))
        Text(
            label,
            color = if (active) GamePalette.Text else GamePalette.TextDim,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun ModeChip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            color = if (active) accent else GamePalette.TextDim,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** 找出所有连成四子的格子（只用于高亮，不改棋局）。 */
private fun winningCells(state: FourInRowKit.State): Set<Pair<Int, Int>> {
    val target = state.winner
    if (target == 0) return emptySet()
    val out = mutableSetOf<Pair<Int, Int>>()
    val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
    for (row in 0 until FourInRowKit.ROWS) {
        for (col in 0 until FourInRowKit.COLS) {
            if (FourInRowKit.cell(state, row, col) != target) continue
            for ((dr, dc) in dirs) {
                val cells = (0 until 4).map { (row + dr * it) to (col + dc * it) }
                val ok = cells.all { (r, c) ->
                    r in 0 until FourInRowKit.ROWS && c in 0 until FourInRowKit.COLS &&
                        FourInRowKit.cell(state, r, c) == target
                }
                if (ok) out.addAll(cells)
            }
        }
    }
    return out
}
