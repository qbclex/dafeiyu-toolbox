package com.dafeiyu.toolsapp.feature.recommend.fitness

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun FitnessScreen() {
    var active by remember { mutableStateOf<FitnessKit.Plan?>(null) }
    val plan = active
    Scaffold(topBar = { TopAppBar(title = { Text(plan?.title ?: FitnessKit.TITLE) }) }) { inner ->
    if (plan == null) {
        LazyColumn(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(FitnessKit.PLANS) { _, item ->
                Card(Modifier.fillMaxWidth().clickable { active = item }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text("${item.items.size} 个动作 · 约 ${item.minutes} 分钟", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        return@Scaffold
    }

    var index by remember(plan) { mutableIntStateOf(0) }
    var remain by remember(plan) { mutableIntStateOf(plan.items[0].seconds) }
    var finished by remember(plan) { mutableStateOf(false) }

    LaunchedEffect(plan, index) {
        remain = plan.items[index].seconds
        while (remain > 0) {
            delay(1000)
            remain -= 1
        }
        if (index == plan.items.lastIndex) finished = true else index += 1
    }

    Column(Modifier.fillMaxSize().padding(inner).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { active = null }) { Text(FitnessKit.STOP) }
        }
        Spacer(Modifier.height(24.dp))
        if (finished) {
            Text(FitnessKit.DONE, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { active = null }) { Text("返回列表") }
            return@Column
        }
        Text("${index + 1} / ${plan.items.size}", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(12.dp))
        Text(plan.items[index].name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("$remain s", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { 1f - remain.toFloat() / plan.items[index].seconds },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Text(plan.items[index].tip, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Button(onClick = { index = (index + 1).coerceAtMost(plan.items.lastIndex) }) {
            Text("下一个")
        }
    }
    }
}
