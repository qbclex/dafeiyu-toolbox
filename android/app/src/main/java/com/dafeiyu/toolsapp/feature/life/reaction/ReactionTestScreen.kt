package com.dafeiyu.toolsapp.feature.life.reaction

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class Phase { IDLE, WAIT, GO, EARLY, DONE }

@Composable
fun ReactionTestScreen() {
    var phase by remember { mutableStateOf(Phase.IDLE) }
    var startedAt by remember { mutableStateOf(0L) }
    var lastMs by remember { mutableStateOf(0L) }
    var lastEarly by remember { mutableStateOf(0L) }
    var round by remember { mutableStateOf(0) }
    val times = remember { mutableStateListOf<Long>() }

    LaunchedEffect(round) {
        if (phase != Phase.WAIT) return@LaunchedEffect
        delay(Random.nextLong(1500, 4000))
        if (phase == Phase.WAIT) {
            startedAt = System.nanoTime()
            phase = Phase.GO
        }
    }

    fun onTap() {
        when (phase) {
            Phase.IDLE, Phase.DONE -> {
                phase = Phase.WAIT
                round++
            }
            Phase.WAIT -> {
                phase = Phase.EARLY
                lastEarly = 0L
            }
            Phase.GO -> {
                val ms = (System.nanoTime() - startedAt) / 1_000_000
                lastMs = ms
                if (ReactionKit.valid(ms)) {
                    times += ms
                    phase = Phase.DONE
                } else {
                    lastEarly = ms
                    phase = Phase.EARLY
                }
            }
            Phase.EARLY -> {
                phase = Phase.IDLE
            }
        }
    }

    val bg = when (phase) {
        Phase.IDLE, Phase.DONE -> MaterialTheme.colorScheme.surfaceVariant
        Phase.WAIT -> MaterialTheme.colorScheme.surfaceVariant
        Phase.GO -> Color(0xFF2ECC71)
        Phase.EARLY -> Color(0xFFE74C3C)
    }
    val title = when (phase) {
        Phase.IDLE, Phase.DONE -> ReactionKit.IDLE
        Phase.WAIT -> ReactionKit.WAIT
        Phase.GO -> ReactionKit.GO
        Phase.EARLY -> ReactionKit.EARLY
    }
    val hint = when (phase) {
        Phase.IDLE -> ReactionKit.TAP_HINT
        Phase.WAIT -> ReactionKit.WAIT_HINT
        Phase.GO -> ReactionKit.GO_HINT
        Phase.EARLY -> if (lastEarly > 0) ReactionKit.fakeStart(lastEarly) else ReactionKit.EARLY_HINT
        Phase.DONE -> ReactionKit.RETRY
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ReactionKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(bg, RoundedCornerShape(24.dp))
                    .clickable { onTap() },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        title,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = if (phase == Phase.GO || phase == Phase.EARLY) Color.White
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        hint,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        color = if (phase == Phase.GO || phase == Phase.EARLY) Color.White
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (phase == Phase.DONE) {
                        val r = ReactionKit.rating(lastMs)
                        Text("$lastMs ms", fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                        Text(r.label, style = MaterialTheme.typography.titleMedium)
                        Text(r.hint, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (times.isNotEmpty()) {
                Text(ReactionKit.SUMMARY, style = MaterialTheme.typography.titleSmall)
                Text("共 ${times.size} 次有效测试", style = MaterialTheme.typography.labelMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(ReactionKit.BEST, times.min().toString() + "ms")
                    Stat(ReactionKit.AVG, ReactionKit.average(times).toString() + "ms")
                    Stat(ReactionKit.WORST, times.max().toString() + "ms")
                }
            } else {
                Text(ReactionKit.NO_TESTS, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.height(56.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
