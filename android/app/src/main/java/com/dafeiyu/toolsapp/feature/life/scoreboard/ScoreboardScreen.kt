package com.dafeiyu.toolsapp.feature.life.scoreboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private data class Team(val name: String, val score: Long)

@Composable
fun ScoreboardScreen() {
    val teams = remember {
        mutableStateListOf(Team(ScoreboardKit.defaultTeams[0], 0), Team(ScoreboardKit.defaultTeams[1], 0))
    }
    var editingName by remember { mutableStateOf<Int?>(null) }
    var editingScore by remember { mutableStateOf<Int?>(null) }
    var draft by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text(ScoreboardKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(ScoreboardKit.HINT, style = MaterialTheme.typography.bodySmall)
            teams.forEachIndexed { index, team ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                team.name,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f).clickable {
                                    draft = team.name
                                    editingName = index
                                },
                            )
                            if (teams.size > ScoreboardKit.MIN_TEAMS) {
                                TextButton(onClick = { teams.removeAt(index) }) { Text("删除") }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(onClick = {
                                teams[index] = team.copy(score = ScoreboardKit.clamp(team.score - 1))
                            }) { Text("−1") }
                            Text(
                                ScoreboardKit.scoreText(team.score),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.clickable {
                                    draft = team.score.toString()
                                    editingScore = index
                                },
                            )
                            FilledTonalButton(onClick = {
                                teams[index] = team.copy(score = ScoreboardKit.clamp(team.score + 1))
                            }) { Text("+1") }
                        }
                    }
                }
            }
            if (teams.size < ScoreboardKit.MAX_TEAMS) {
                OutlinedButton(onClick = {
                    teams.add(Team("队伍 ${'A' + teams.size}", 0))
                }) { Text("添加队伍") }
            }
            Text(ScoreboardKit.MODE_TITLE, style = MaterialTheme.typography.titleSmall)
            Text(ScoreboardKit.MODE_TEXT, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { confirmReset = true }) { Text("重置计分牌") }
        }
    }

    editingName?.let { index ->
        AlertDialog(
            onDismissRequest = { editingName = null },
            title = { Text(ScoreboardKit.EDIT_NAME) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(ScoreboardKit.NAME_LABEL) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (draft.isNotBlank() && index in teams.indices) {
                        teams[index] = teams[index].copy(name = draft.trim())
                    }
                    editingName = null
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { editingName = null }) { Text("取消") } },
        )
    }
    editingScore?.let { index ->
        AlertDialog(
            onDismissRequest = { editingScore = null },
            title = { Text(ScoreboardKit.INPUT_SCORE) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { v -> draft = v.filter { it.isDigit() }.take(10) },
                        label = { Text(ScoreboardKit.SCORE_LABEL) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Text(ScoreboardKit.RANGE, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = draft.toLongOrNull()
                    if (value != null && index in teams.indices) {
                        teams[index] = teams[index].copy(score = ScoreboardKit.clamp(value))
                    }
                    editingScore = null
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { editingScore = null }) { Text("取消") } },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(ScoreboardKit.RESET_TITLE) },
            text = { Text(ScoreboardKit.RESET_TEXT) },
            confirmButton = {
                TextButton(onClick = {
                    teams.clear()
                    teams.add(Team(ScoreboardKit.defaultTeams[0], 0))
                    teams.add(Team(ScoreboardKit.defaultTeams[1], 0))
                    confirmReset = false
                }) { Text("重置") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("取消") } },
        )
    }
}
