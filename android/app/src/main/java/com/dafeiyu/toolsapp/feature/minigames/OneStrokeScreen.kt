package com.dafeiyu.toolsapp.feature.minigames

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.text.toast

/**
 * 一笔画 —— `lx5.d`：120 关离线解谜。
 *
 * 石板 + 立体节点 + 已走线光晕；节点和线宽按画布尺寸换算，
 * 不再是一堆钉在左上角的小点。底部换成自绘的三个键。
 */
@Composable
fun OneStrokeScreen() {
    val context = LocalContext.current
    val levels = remember { OneStrokeKit.generate() }
    var index by remember { mutableIntStateOf(0) }
    var current by remember { mutableStateOf(levels.first().start) }
    var used by remember { mutableStateOf(emptySet<Long>()) }
    val level = levels[index]
    val usedColor = GamePalette.Mint
    val currentColor = GamePalette.Coral
    val done = OneStrokeKit.completed(level, used)

    fun goTo(newIndex: Int) {
        val i = newIndex.coerceIn(0, levels.size - 1)
        index = i
        current = levels[i].start
        used = emptySet()
    }

    fun reset() {
        current = level.start
        used = emptySet()
    }

    /** 把本关图形按包围盒缩放并居中，避免线全都挤在棋盘一角。 */
    fun fit(w: Float, h: Float): FloatArray {
        val rs = level.nodes.map { it / OneStrokeKit.GRID }
        val cs = level.nodes.map { it % OneStrokeKit.GRID }
        val r0 = rs.min()
        val r1 = rs.max()
        val c0 = cs.min()
        val c1 = cs.max()
        val cols = (c1 - c0 + 1).toFloat()
        val rows = (r1 - r0 + 1).toFloat()
        val cell = minOf(w / (cols + 0.55f), h / (rows + 0.55f))
        val ox = (w - cell * cols) / 2f - cell * c0
        val oy = (h - cell * rows) / 2f - cell * r0
        return floatArrayOf(cell, ox, oy)
    }

    Scaffold(containerColor = Color.Transparent) { _ ->
        GameStage {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.size(10.dp))
            GameHeader(
                title = "一笔画",
                subtitle = "从一个节点出发 · 一笔连完所有线 · 共 120 关",
                accent = GamePalette.Violet,
            )
            Spacer(Modifier.size(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScorePill("第 ${index / 20 + 1} 章", "第 ${index % 20 + 1}/20 关", GamePalette.Violet)
                ScorePill("进度", "${used.size}/${level.edges.size}", GamePalette.Mint)
                Spacer(Modifier.weight(1f))
                ResetKey { reset() }
            }
            Spacer(Modifier.size(10.dp))

            Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(index, current, used) {
                                detectTapGestures { offset ->
                                    val f = fit(size.width.toFloat(), size.height.toFloat())
                                    val cell = f[0]
                                    val ox = f[1]
                                    val oy = f[2]
                                    val c = ((offset.x - ox) / cell).toInt().coerceIn(0, OneStrokeKit.GRID - 1)
                                    val r = ((offset.y - oy) / cell).toInt().coerceIn(0, OneStrokeKit.GRID - 1)
                                    val node = r * OneStrokeKit.GRID + c
                                    if (node == current) return@detectTapGestures
                                    if (!level.nodes.contains(node)) return@detectTapGestures
                                    val key = level.edgeKey(current, node)
                                    if (level.hasEdge(current, node) && key !in used) {
                                        used = used + key
                                        current = node
                                    } else if (level.hasEdge(current, node)) {
                                        toast(context, "这段已经走过")
                                    } else {
                                        toast(context, "没有可走的线，请重玩本关")
                                    }
                                }
                            },
                    ) {
                        val f = fit(size.width, size.height)
                        val cell = f[0]
                        val ox = f[1]
                        val oy = f[2]
                        fun nodeCenter(n: Int): Offset {
                            val r = n / OneStrokeKit.GRID
                            val c = n % OneStrokeKit.GRID
                            return Offset(ox + cell * (c + 0.5f), oy + cell * (r + 0.5f))
                        }
                        val nodeR = cell * 0.21f
                        val lineW = cell * 0.16f

                        // 石板：深色底 + 细网格 + 内描边
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF1A2540), Color(0xFF0C1424))),
                            size = size,
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(GamePalette.Violet.copy(alpha = 0.10f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.45f,
                            ),
                            size = size,
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        )
                        run {
                            val rs = level.nodes.map { it / OneStrokeKit.GRID }
                            val cs = level.nodes.map { it % OneStrokeKit.GRID }
                            val r0 = rs.min()
                            val r1 = rs.max()
                            val c0 = cs.min()
                            val c1 = cs.max()
                            for (c in c0..c1 + 1) {
                                val x = ox + cell * c
                                drawLine(
                                    Color.White.copy(alpha = 0.030f),
                                    Offset(x, oy + cell * r0),
                                    Offset(x, oy + cell * (r1 + 1)),
                                    1f,
                                )
                            }
                            for (r in r0..r1 + 1) {
                                val y = oy + cell * r
                                drawLine(
                                    Color.White.copy(alpha = 0.030f),
                                    Offset(ox + cell * c0, y),
                                    Offset(ox + cell * (c1 + 1), y),
                                    1f,
                                )
                            }
                        }

                        val idleLine = Color(0xFF3E4E6E)
                        for (a in level.nodes) {
                            for (b in level.neighbors(a)) {
                                if (a < b) {
                                    val key = level.edgeKey(a, b)
                                    if (key in used) {
                                        // 已走：宽光晕 + 亮芯
                                        drawLine(
                                            color = usedColor.copy(alpha = 0.20f),
                                            start = nodeCenter(a),
                                            end = nodeCenter(b),
                                            strokeWidth = lineW * 2.6f,
                                            cap = StrokeCap.Round,
                                        )
                                        drawLine(
                                            color = usedColor,
                                            start = nodeCenter(a),
                                            end = nodeCenter(b),
                                            strokeWidth = lineW,
                                            cap = StrokeCap.Round,
                                        )
                                    } else {
                                        drawLine(
                                            color = idleLine,
                                            start = nodeCenter(a),
                                            end = nodeCenter(b),
                                            strokeWidth = lineW * 0.72f,
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                            }
                        }

                        for (n in level.nodes) {
                            val center = nodeCenter(n)
                            if (n == current) {
                                drawCircle(currentColor.copy(alpha = 0.16f), nodeR * 1.55f, center)
                                disc(center, nodeR, currentColor)
                                drawCircle(Color.White.copy(alpha = 0.9f), nodeR * 0.24f, Offset(center.x - nodeR * 0.3f, center.y - nodeR * 0.3f))
                            } else {
                                drawCircle(idleLine.copy(alpha = 0.30f), nodeR, center)
                                drawCircle(Color(0xFF223050), nodeR * 0.76f, center)
                                drawCircle(
                                    Color.White.copy(alpha = 0.14f),
                                    nodeR * 0.76f,
                                    center,
                                    style = Stroke(1.4f),
                                )
                            }
                        }
                    }

                    if (done) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color(0x990A111C)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xF00C1424))
                                    .padding(horizontal = 28.dp, vertical = 20.dp),
                            ) {
                                Text("本关完成", color = GamePalette.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    "第 ${index / 20 + 1} 章 · 第 ${index % 20 + 1} 关",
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
                                        .clickable { goTo(index + 1) }
                                        .padding(horizontal = 26.dp, vertical = 10.dp),
                                ) {
                                    Text("下一关", color = Color(0xFF20180A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.size(8.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavKey("上一关", index > 0, Modifier.weight(1f)) { goTo(index - 1) }
                NavKey("重置", true, Modifier.weight(1f)) { reset() }
                NavKey("下一关", index < levels.size - 1, Modifier.weight(1f)) { goTo(index + 1) }
            }
            Spacer(Modifier.size(16.dp))
        }
    }
}

@Composable
private fun NavKey(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (enabled) Brush.verticalGradient(listOf(Color(0xFF26344F), Color(0xFF1A2439)))
                else Brush.verticalGradient(listOf(Color(0xFF1B2436), Color(0xFF161E2E))),
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (enabled) GamePalette.Text else GamePalette.TextDim.copy(alpha = 0.5f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ResetKey(onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(GamePalette.Gold.copy(alpha = 0.16f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text("重玩", color = GamePalette.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
