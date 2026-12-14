package com.dafeiyu.toolsapp.feature.tools.generate.maze

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage
import kotlin.random.Random

/** 迷宫图纸 —— `mi`。 */
@Composable
fun MazeScreen() {
    val context = LocalContext.current
    var n by remember { mutableStateOf(12f) }
    var seedText by remember { mutableStateOf("1") }
    var showAnswer by remember { mutableStateOf(false) }

    val seed = remember(seedText) { MazeKit.seedHash(seedText.ifBlank { "1" }) }
    val maze = remember(n, seed) { MazeKit.generate(n.toInt(), seed) }
    val image = remember(maze, showAnswer) { MazeKit.render(maze, showAnswer) }

    GenScaffold(MazeKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = "迷宫预览")
        Text("${MazeKit.TITLE} · ${n.toInt()} × ${n.toInt()}" + if (showAnswer) " · ${MazeKit.ANSWER}" else "",
            style = MaterialTheme.typography.labelSmall)
        Text("${MazeKit.ENTRY}    ${MazeKit.EXIT}", style = MaterialTheme.typography.labelSmall)
        Text("边长：${n.toInt()}", style = MaterialTheme.typography.bodySmall)
        Slider(value = n, onValueChange = { n = it }, valueRange = 2f..35f, steps = 32)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = seedText,
                onValueChange = { seedText = it },
                label = { Text(MazeKit.SEED) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { seedText = Random.nextInt(10000).toString() }) { Text("随机") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(MazeKit.ANSWER, style = MaterialTheme.typography.bodySmall)
            Switch(checked = showAnswer, onCheckedChange = { showAnswer = it })
        }
        Text(MazeKit.NOTE, style = MaterialTheme.typography.labelSmall)
        Button(
            onClick = {
                val name = "maze_${n.toInt()}_${seedText}${if (showAnswer) "_answer" else ""}.png"
                toast(context, if (saveGenImage(context, image, name)) "已导出 $name" else "导出失败")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(MazeKit.EXPORT) }
    }
}
