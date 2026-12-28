package com.dafeiyu.toolsapp.feature.minigames

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * 最后空战 —— `rva.u`：一命射击 · 拖动战机 · 历史得分。
 *
 * 舞台化：去掉系统 TopAppBar 与那行白底文字，改成深色星空 + 胶囊 HUD；
 * 所有尺寸按画布短边换算，飞机和子弹不再是几个像素的小点。
 */
@Composable
fun DogfightScreen() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("game_dogfight", android.content.Context.MODE_PRIVATE)
    }
    var best by remember { mutableIntStateOf(prefs.getInt("best", 0)) }
    var world by remember { mutableStateOf(DogfightKit.World()) }
    var over by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var elapsed by remember { mutableStateOf(0L) }
    var blastKey by remember { mutableIntStateOf(0) }
    val blasts = remember { mutableStateListOf<Blast>() }

    fun restart() {
        world = DogfightKit.World()
        blasts.clear()
        over = false
        started = true
        elapsed = 0L
    }

    LaunchedEffect(over, started) {
        if (over || !started) return@LaunchedEffect
        var frame = 0
        while (!over) {
            delay(16)
            frame++
            elapsed += 16
            val random = Random.Default
            val enemies = world.enemies.mapNotNull {
                it.y += it.speed * 16
                if (it.y > 1.05f) null else it
            }.toMutableList()
            val bullets = world.bullets.mapNotNull {
                it.y -= DogfightKit.BULLET_SPEED * 16
                if (it.y < -0.05f) null else it
            }.toMutableList()

            if (frame % 45 == 0) {
                enemies += DogfightKit.spawn(world.wave, random, elapsed)
            }

            var score = world.score
            var combo = world.combo
            val bulletIter = bullets.iterator()
            while (bulletIter.hasNext()) {
                val bullet = bulletIter.next()
                val hit = enemies.firstOrNull { DogfightKit.hitTest(bullet, it) }
                if (hit != null) {
                    bulletIter.remove()
                    hit.hp--
                    if (hit.hp <= 0) {
                        enemies.remove(hit)
                        combo++
                        score += DogfightKit.comboBonus(combo)
                        blasts += Blast(hit.x, hit.y, 0f)
                        blastKey++
                    }
                }
            }

            // 爆炸向外扩一圈然后消失
            val it2 = blasts.iterator()
            while (it2.hasNext()) {
                val b = it2.next()
                b.life += 0.06f
                if (b.life >= 1f) it2.remove()
            }

            val shipHit = enemies.any { it.y > 0.86f && kotlin.math.abs(it.x - world.shipX) < 0.08f }
            if (shipHit) {
                over = true
                blasts += Blast(world.shipX, 0.9f, 0f)
                if (score > best) {
                    best = score
                    prefs.edit().putInt("best", best).apply()
                }
            }

            val wave = 1 + (elapsed / 20000).toInt()
            world = world.copy(
                enemies = enemies,
                bullets = bullets + if (frame % 12 == 0) listOf(DogfightKit.Bullet(world.shipX, 0.9f)) else emptyList(),
                score = score,
                combo = combo,
                wave = wave,
            )
        }
    }

    Scaffold(containerColor = Color.Transparent) { _ ->
        GameStage {
            Spacer(Modifier.statusBarsPadding())
            Spacer(Modifier.size(10.dp))
            GameHeader(
                title = "最后空战",
                subtitle = when {
                    !started -> "拖动战机 · 一命到底 · 敌机越攒越多"
                    over -> "座机被击落 · 点一下再来"
                    else -> "拖动战机 · 自动开火 · 连击加分"
                },
                accent = GamePalette.Sky,
            )
            Spacer(Modifier.size(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScorePill("得分", world.score.toString(), GamePalette.Gold)
                ScorePill("最高", best.toString(), GamePalette.Mint)
                ScorePill("波次", world.wave.toString(), GamePalette.Sky)
                if (world.combo > 1) ScorePill("连击", "×${world.combo}", GamePalette.Coral)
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
                            .pointerInput(over, started) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    world = world.copy(
                                        shipX = DogfightKit.clampShip(world.shipX + dragAmount.x / size.width),
                                    )
                                }
                            }
                            .pointerInput(over, started) {
                                detectTapGestures {
                                    if (over) restart() else if (!started) started = true
                                }
                            },
                    ) {
                        val w = size.width
                        val h = size.height
                        val u = minOf(w, h) / 14f

                        // 星空：深蓝底 + 星点 + 星云
                        drawRect(
                            Brush.verticalGradient(
                                listOf(Color(0xFF050A16), Color(0xFF0D1830), Color(0xFF060C1A)),
                            ),
                        )
                        for (i in 0 until 56) {
                            val sx = ((i * 73) % 101) / 101f * w
                            val sy = ((i * 37) % 97) / 97f * h
                            val r = if (i % 5 == 0) u * 0.045f else u * 0.022f
                            drawCircle(Color.White.copy(alpha = 0.10f + (i % 7) * 0.045f), r, Offset(sx, sy))
                        }
                        listOf(
                            Triple(0.25f, 0.18f, 0.55f) to Color(0xFF2C5C9A),
                            Triple(0.82f, 0.62f, 0.45f) to Color(0xFF5A3E7A),
                        ).forEach { (spec, color) ->
                            val (cx, cy, rr) = spec
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(color.copy(alpha = 0.18f), Color.Transparent),
                                    center = Offset(w * cx, h * cy),
                                    radius = w * rr,
                                ),
                                radius = w * rr,
                                center = Offset(w * cx, h * cy),
                            )
                        }

                        // 敌机：光晕 + 菱形机身 + 核心
                        for (e in world.enemies) {
                            val c = Offset(e.x * w, e.y * h)
                            val s = u * 0.52f
                            drawCircle(Color(0xFFEF5350).copy(alpha = 0.16f), s * 1.9f, c)
                            val body = Path().apply {
                                moveTo(c.x, c.y + s)
                                lineTo(c.x - s, c.y - s * 0.62f)
                                lineTo(c.x, c.y - s * 0.18f)
                                lineTo(c.x + s, c.y - s * 0.62f)
                                close()
                            }
                            drawPath(
                                body,
                                Brush.verticalGradient(
                                    listOf(Color(0xFFFF8A80), Color(0xFFC62828)),
                                    startY = c.y - s,
                                    endY = c.y + s,
                                ),
                            )
                            drawCircle(Color(0xFFFFE082), s * 0.28f, c)
                        }

                        // 子弹：竖直的柔光条 + 亮芯，不要一圈圈的光晕
                        for (b in world.bullets) {
                            val c = Offset(b.x * w, b.y * h)
                            drawOval(
                                brush = Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xFFFFD54F).copy(alpha = 0.42f), Color.Transparent),
                                    startY = c.y - u * 0.75f,
                                    endY = c.y + u * 0.55f,
                                ),
                                topLeft = Offset(c.x - u * 0.22f, c.y - u * 0.75f),
                                size = Size(u * 0.44f, u * 1.30f),
                            )
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xFFFFFDE7), Color(0xFFFFC107)),
                                    startY = c.y - u * 0.30f,
                                    endY = c.y + u * 0.30f,
                                ),
                                topLeft = Offset(c.x - u * 0.065f, c.y - u * 0.30f),
                                size = Size(u * 0.13f, u * 0.60f),
                                cornerRadius = CornerRadius(u * 0.065f, u * 0.065f),
                            )
                        }

                        // 爆炸
                        for (b in blasts) {
                            val c = Offset(b.x * w, b.y * h)
                            val t = b.life.coerceIn(0f, 1f)
                            drawCircle(
                                color = Color(0xFFFFC107).copy(alpha = (1f - t) * 0.55f),
                                radius = u * (0.25f + t * 1.5f),
                                center = c,
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = (1f - t) * 0.7f),
                                radius = u * (0.1f + t * 0.7f),
                                center = c,
                            )
                        }

                        // 战机：三角机身 + 驾驶舱 + 尾焰
                        val ship = Offset(world.shipX * w, 0.9f * h)
                        val ps = u * 0.85f
                        drawOval(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFFFFB74D).copy(alpha = 0.75f), Color.Transparent),
                            ),
                            topLeft = Offset(ship.x - ps * 0.22f, ship.y + ps * 0.55f),
                            size = Size(ps * 0.44f, ps * 0.95f),
                        )
                        drawCircle(Color(0xFF42A5F5).copy(alpha = 0.16f), ps * 1.1f, ship)
                        val plane = Path().apply {
                            moveTo(ship.x, ship.y - ps)
                            lineTo(ship.x - ps * 0.72f, ship.y + ps * 0.62f)
                            lineTo(ship.x - ps * 0.22f, ship.y + ps * 0.34f)
                            lineTo(ship.x, ship.y + ps * 0.70f)
                            lineTo(ship.x + ps * 0.22f, ship.y + ps * 0.34f)
                            lineTo(ship.x + ps * 0.72f, ship.y + ps * 0.62f)
                            close()
                        }
                        drawPath(
                            plane,
                            Brush.verticalGradient(
                                listOf(Color(0xFFB3E5FC), Color(0xFF1E88E5)),
                                startY = ship.y - ps,
                                endY = ship.y + ps * 0.7f,
                            ),
                        )
                        drawCircle(Color(0xFFE1F5FE), ps * 0.16f, Offset(ship.x, ship.y - ps * 0.22f))
                    }

                    if (!started || over) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color(0xB30A111C)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xE60C1424))
                                    .padding(horizontal = 28.dp, vertical = 20.dp),
                            ) {
                                Text(
                                    if (over) "座机被击落" else "准备升空",
                                    color = GamePalette.Text,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    if (over) "得分 ${world.score} · 最高 $best" else "手指拖动战机躲子弹，自动开火",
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
                                        .clickable { restart() }
                                        .padding(horizontal = 26.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        if (over) "再来一次" else "开始",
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
            Spacer(Modifier.size(6.dp))
            Text(
                "拖动屏幕控制战机 · 放开手指也会继续开火",
                color = GamePalette.TextDim,
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
            Spacer(Modifier.size(14.dp))
        }
    }
}

private data class Blast(val x: Float, val y: Float, var life: Float)
