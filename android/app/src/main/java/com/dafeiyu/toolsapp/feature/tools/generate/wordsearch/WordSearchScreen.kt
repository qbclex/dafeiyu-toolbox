package com.dafeiyu.toolsapp.feature.tools.generate.wordsearch

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.media.ImageIo
import kotlin.random.Random

@Composable
fun WordSearchScreen() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("大肥鱼\n迷宫\n藏词\n字符画") }
    var n by remember { mutableIntStateOf(14) }
    var seed by remember { mutableLongStateOf(42L) }
    var showAnswer by remember { mutableStateOf(false) }

    val parsed = remember(text) { WordSearchKit.parse(text) }
    val puzzle = remember(parsed.words, n, seed) {
        if (parsed.words.isEmpty()) null else WordSearchKit.generate(parsed.words, n, seed)
    }
    val bitmap = remember(puzzle, showAnswer) {
        puzzle?.let { renderGrid(it, showAnswer, highlight = showAnswer) }
    }

    GenScaffold(WordSearchKit.TITLE) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(WordSearchKit.WORDS) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
            )
            parsed.errors.forEach { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
            Text(WordSearchKit.promptText(parsed.words.size), fontWeight = FontWeight.Medium)
            Text(parsed.words.joinToString("、"))
            if (puzzle != null) {
                Text(WordSearchKit.placedText(puzzle), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${WordSearchKit.GRID}：$n", modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    n = Random.nextInt(12, 21)
                    seed = Random.nextLong(1, 99999)
                }) { Text("随机") }
            }
            Slider(value = n.toFloat(), onValueChange = { n = it.toInt() }, valueRange = 12f..20f, steps = 7)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(WordSearchKit.SEED, modifier = Modifier.weight(1f))
                OutlinedTextField(
                    value = seed.toString(),
                    onValueChange = { v -> v.toLongOrNull()?.let { seed = it } },
                    modifier = Modifier.fillMaxWidth(0.5f),
                    singleLine = true,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(WordSearchKit.ANSWER, modifier = Modifier.weight(1f))
                Switch(checked = showAnswer, onCheckedChange = { showAnswer = it })
            }
            Text(WordSearchKit.NOTE, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = WordSearchKit.TITLE,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = {
                    val name = "wordsearch_${n}_${seed}.png"
                    ImageIo.saveImage(
                        context,
                        name,
                        "image/png",
                        ImageIo.encode(bitmap, Bitmap.CompressFormat.PNG, 100),
                    )
                }) { Text(WordSearchKit.EXPORT) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun renderGrid(puzzle: WordSearchKit.Puzzle, answer: Boolean, highlight: Boolean): Bitmap {
    val n = puzzle.n
    val cell = 40
    val pad = 24
    val size = n * cell + pad * 2
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)
    val bg = Paint().apply { color = Color.parseColor("#FFFFE08A") }
    val line = Paint().apply {
        color = Color.parseColor("#33000000")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    val letter = Paint().apply {
        color = Color.parseColor("#FF222222")
        textSize = 24f
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    for (y in 0 until n) {
        for (x in 0 until n) {
            val left = (pad + x * cell).toFloat()
            val top = (pad + y * cell).toFloat()
            val index = y * n + x
            if (highlight && answer && puzzle.answer[index]) {
                canvas.drawRect(left, top, left + cell, top + cell, bg)
            }
            canvas.drawRect(left, top, left + cell, top + cell, line)
            val ch = puzzle.grid[index].toString()
            val baseline = top + cell / 2f - (letter.descent() + letter.ascent()) / 2f
            canvas.drawText(ch, left + cell / 2f, baseline, letter)
        }
    }
    return bitmap
}
