package com.dafeiyu.toolsapp.feature.life.mbti

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MbtiScreen() {
    val total = MbtiBank.questions.size
    var index by remember { mutableIntStateOf(0) }
    var answers by remember { mutableStateOf(IntArray(total) { -1 }) }
    var result by remember { mutableStateOf<MbtiKit.Result?>(null) }
    var browsing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MbtiBank.Profile?>(null) }
    BackHandler(enabled = selected != null) { selected = null }

    fun choose(option: Int) {
        answers = answers.copyOf().also { it[index] = option }
        if (index + 1 < total) index++ else result = MbtiKit.score(answers)
    }

    fun restart() {
        answers = IntArray(total) { -1 }
        index = 0
        result = null
        browsing = false
        selected = null
    }

    Scaffold(topBar = { TopAppBar(title = { Text(MbtiKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val current = selected
            val done = result
            when {
                current != null -> {
                    Text(current.type + " · " + current.name, style = MaterialTheme.typography.headlineSmall)
                    Text(current.summary, style = MaterialTheme.typography.bodyMedium)
                    Text(current.relation, style = MaterialTheme.typography.bodyMedium)
                    Section("优势", current.strengths)
                    Section("成长提示", current.growth)
                    Section("可能适合", current.careers)
                    Text(
                        MbtiKit.DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { selected = null }) { Text("返回") }
                }
                browsing -> {
                    Text("16型人格", style = MaterialTheme.typography.titleMedium)
                    MbtiBank.profiles.values.forEach { profile ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(profile.type + " · " + profile.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        profile.summary.take(48) + "…",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                                TextButton(onClick = { selected = profile }) { Text("查看") }
                            }
                        }
                    }
                    TextButton(onClick = { browsing = false }) { Text("返回") }
                }
                done != null -> {
                    val profile = MbtiKit.profile(done.type)
                    Text(
                        profile?.let { it.type + " · " + it.name } ?: MbtiKit.NOT_FOUND,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    if (profile != null) {
                        Text(profile.summary, style = MaterialTheme.typography.bodyMedium)
                        Text(profile.relation, style = MaterialTheme.typography.bodyMedium)
                        for ((dim, poles) in MbtiBank.dimensions) {
                            val percent = done.percents[dim] ?: 50
                            Text(
                                poles[0] + "：" + poles[1] + " " + percent + "% / " + poles[2] + " " + (100 - percent) + "%",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            LinearProgressIndicator(
                                progress = { percent / 100f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Section("优势", profile.strengths)
                        Section("成长提示", profile.growth)
                        Section("可能适合", profile.careers)
                    }
                    Text(
                        MbtiKit.DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { restart() }) { Text(MbtiKit.RESTART) }
                        OutlinedButton(onClick = { browsing = true }) { Text(MbtiKit.BROWSE_ALL) }
                    }
                }
                else -> {
                    val question = MbtiBank.questions[index]
                    Text("第 ${index + 1} / $total 题", style = MaterialTheme.typography.labelMedium)
                    LinearProgressIndicator(
                        progress = { (index + 1).toFloat() / total },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(question.text, style = MaterialTheme.typography.titleMedium)
                    question.options.forEachIndexed { option, label ->
                        OutlinedButton(
                            onClick = { choose(option) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(label) }
                    }
                    if (answers[index] >= 0) {
                        TextButton(onClick = { if (index > 0) index-- }) { Text("上一题") }
                    }
                    Text(
                        MbtiKit.DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleSmall)
    items.forEach { Text("· " + it, style = MaterialTheme.typography.bodySmall) }
}
