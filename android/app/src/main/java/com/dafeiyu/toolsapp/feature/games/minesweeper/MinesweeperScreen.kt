package com.dafeiyu.toolsapp.feature.games.minesweeper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import com.dafeiyu.toolsapp.feature.minigames.glazeTile
import kotlinx.coroutines.delay

/** 深色台面上重排的号码色，比 Material 那套深色亮一档。 */
private val NumberColors = listOf(
    Color.Unspecified,
    Color(0xFF6FB3FF), Color(0xFF6BD98A), Color(0xFFFF7B72), Color(0xFFB79CFF),
    Color(0xFFFFB86B), Color(0xFF5FD3D3), Color(0xFFE6EAF2), Color(0xFFA7B3C6),
)

/**
 * 交互：点击翻开、长按插旗。
 */
@Composable
fun MinesweeperScreen() {
    var difficulty by remember { mutableStateOf(Difficulty.BEGINNER) }
    var board by remember { mutableStateOf(MinesweeperEngine.newBoard(Difficulty.BEGINNER)) }

    LaunchedEffect(board.started, board.status) {
        while (board.started && board.status == Status.PLAYING) {
            delay(1_000)
            board = board.copy(elapsed = board.elapsed + 1)
        }
    }

    Scaffold(containerColor = Color.Transparent) { _ ->
        GameStage {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.size(10.dp))
            GameHeader(
                title = "扫雷",
                subtitle = "点击翻开 · 长按插旗 · 三档难度",
                accent = GamePalette.Mint,
            )
            Spacer(Modifier.size(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Difficulty.entries.forEach { d ->
                    LevelChip(d.label, d == difficulty) {
                        difficulty = d
                        board = MinesweeperEngine.newBoard(d)
                    }
                }
            }
            Spacer(Modifier.size(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScorePill("余雷", (board.mineCount - board.flagCount).toString(), GamePalette.Coral)
                ScorePill(
                    "用时",
                    "%d:%02d".format(board.elapsed / 60, board.elapsed % 60),
                    GamePalette.Sky,
                )
                Spacer(Modifier.weight(1f))
                PadKey("↻", { board = MinesweeperEngine.newBoard(difficulty) }, GamePalette.Gold, size = 44.dp, fontSize = 17.sp)
            }

            Box(
                Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .aspectRatio(board.cols.toFloat() / board.rows),
                ) {
                    BoardCanvas(board) { updated -> board = updated }
                    if (board.status != Status.PLAYING) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xCC0A111C)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xF00C1424))
                                    .padding(horizontal = 28.dp, vertical = 20.dp),
                            ) {
                                Text(
                                    if (board.status == Status.WON) "扫雷成功" else "踩雷了",
                                    color = GamePalette.Text,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    "用时 %d:%02d".format(board.elapsed / 60, board.elapsed % 60),
                                    color = GamePalette.TextDim,
                                    fontSize = 11.sp,
                                )
                                Spacer(Modifier.size(14.dp))
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(GamePalette.Gold, Color(0xFFF2D27C)),
                                            ),
                                        )
                                        .clickable { board = MinesweeperEngine.newBoard(difficulty) }
                                        .padding(horizontal = 26.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        "再来一局",
                                        color = Color(0xFF20180A),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Text(
                "长按格子插旗 · 数字是周围八格的地雷数",
                color = GamePalette.TextDim,
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
            Spacer(Modifier.size(16.dp))
        }
    }
}

@Composable
private fun LevelChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = if (selected) GamePalette.Gold else GamePalette.TextDim
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun BoardCanvas(board: Board, onBoard: (Board) -> Unit) {
    val measurer = rememberTextMeasurer()
    val hiddenColor = Color(0xFF2C3A55)
    val raisedColor = Color(0xFF3B4C6E)
    val openColor = Color(0xFF151E31)
    val flagColor = Color(0xFFE9B949)
    val mineColor = Color(0xFF0B1220)
    val lostCell = Color(0xFF6B2B2B)

    Canvas(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(board.difficulty, board.status) {
                detectTapGestures(
                    onTap = { off ->
                        val cell = cellAt(off, size.width.toFloat(), size.height.toFloat(), board)
                        if (cell != null) {
                            onBoard(MinesweeperEngine.reveal(board, cell.first, cell.second))
                        }
                    },
                    onLongPress = { off ->
                        val cell = cellAt(off, size.width.toFloat(), size.height.toFloat(), board)
                        if (cell != null) {
                            onBoard(MinesweeperEngine.toggleFlag(board, cell.first, cell.second))
                        }
                    },
                )
            },
    ) {
        val cw = size.width / board.cols
        val chh = size.height / board.rows
        val pad = minOf(cw, chh) * 0.06f
        val radius = CornerRadius(pad * 2f, pad * 2f)

        // 台面：深色底 + 顶部柔光 + 内描边
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF1B2740), Color(0xFF0F1726))),
            size = size,
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(GamePalette.Sky.copy(alpha = 0.08f), Color.Transparent),
                startY = 0f,
                endY = size.height * 0.35f,
            ),
            size = size,
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f),
            size = size,
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(1.2f),
        )

        for (r in 0 until board.rows) {
            for (c in 0 until board.cols) {
                val cell = board.cells[r][c]
                val topLeft = Offset(c * cw + pad, r * chh + pad)
                val cs = Size(cw - pad * 2, chh - pad * 2)
                val detonated = board.detonated == r to c
                if (detonated) {
                    drawRoundRect(color = lostCell, topLeft = topLeft, size = cs, cornerRadius = radius)
                } else if (!cell.revealed) {
                    glazeTile(
                        topLeft = topLeft,
                        size = cs,
                        color = if (cell.flagged) raisedColor else hiddenColor,
                        corner = pad * 1.8f,
                        highlight = 0.18f,
                    )
                } else {
                    drawRoundRect(color = openColor, topLeft = topLeft, size = cs, cornerRadius = radius)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.28f),
                        topLeft = topLeft,
                        size = cs,
                        cornerRadius = radius,
                        style = Stroke(1.4f),
                    )
                }

                val cx = topLeft.x + cs.width / 2
                val cy = topLeft.y + cs.height / 2
                val m = minOf(cs.width, cs.height)
                when {
                    cell.revealed && cell.mine -> {
                        // 地雷：圆盘 + 八根尖刺 + 高光
                        for (i in 0 until 8) {
                            val a = (i * 0.7853982f)
                            drawLine(
                                color = mineColor,
                                start = Offset(cx + kotlin.math.cos(a) * m * 0.12f, cy + kotlin.math.sin(a) * m * 0.12f),
                                end = Offset(cx + kotlin.math.cos(a) * m * 0.30f, cy + kotlin.math.sin(a) * m * 0.30f),
                                strokeWidth = pad * 0.9f,
                            )
                        }
                        drawCircle(mineColor, m * 0.22f, Offset(cx, cy))
                        drawCircle(Color.White.copy(alpha = 0.28f), m * 0.07f, Offset(cx - m * 0.07f, cy - m * 0.08f))
                    }
                    cell.flagged -> {
                        drawLine(
                            color = flagColor,
                            start = Offset(cx - cs.width * 0.14f, cy + cs.height * 0.24f),
                            end = Offset(cx - cs.width * 0.14f, cy - cs.height * 0.26f),
                            strokeWidth = pad * 1.2f,
                        )
                        val tri = Path().apply {
                            moveTo(cx - cs.width * 0.12f, cy - cs.height * 0.24f)
                            lineTo(cx + cs.width * 0.24f, cy - cs.height * 0.10f)
                            lineTo(cx - cs.width * 0.12f, cy + cs.height * 0.04f)
                            close()
                        }
                        drawPath(tri, flagColor)
                    }
                    cell.revealed && cell.adjacent in 1..8 -> {
                        val n = cell.adjacent
                        val layout = measurer.measure(
                            "$n",
                            style = TextStyle(
                                color = NumberColors[n],
                                fontSize = (minOf(cw, chh) * 0.50f).toSp(),
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        drawText(
                            textLayoutResult = layout,
                            topLeft = Offset(
                                topLeft.x + (cs.width - layout.size.width) / 2f,
                                topLeft.y + (cs.height - layout.size.height) / 2f,
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun cellAt(off: Offset, w: Float, h: Float, board: Board): Pair<Int, Int>? {
    val c = (off.x / (w / board.cols)).toInt()
    val r = (off.y / (h / board.rows)).toInt()
    return if (board.inBounds(r, c)) r to c else null
}
