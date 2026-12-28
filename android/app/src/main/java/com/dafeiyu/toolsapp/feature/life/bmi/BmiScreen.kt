package com.dafeiyu.toolsapp.feature.life.bmi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun BmiScreen() {
    var height by remember { mutableStateOf("170") }
    var weight by remember { mutableStateOf("65") }
    var showExplain by remember { mutableStateOf(false) }
    val result = BmiKit.bmi(height.toIntOrNull() ?: 0, weight.toIntOrNull() ?: 0)

    Scaffold(topBar = { TopAppBar(title = { Text(BmiKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = height,
                    onValueChange = { v -> height = v.filter { it.isDigit() }.take(3) },
                    label = { Text(BmiKit.HEIGHT) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = weight,
                    onValueChange = { v -> weight = v.filter { it.isDigit() }.take(3) },
                    label = { Text(BmiKit.WEIGHT) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            if (result != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(BmiKit.RESULT_TITLE, style = MaterialTheme.typography.labelMedium)
                        Text(BmiKit.format(result.value), style = MaterialTheme.typography.displaySmall)
                        Text(result.label, style = MaterialTheme.typography.titleMedium)
                        Text(result.tip, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            TextButton(onClick = { showExplain = !showExplain }) { Text(BmiKit.WHAT) }
            if (showExplain) {
                Text(BmiKit.EXPLAIN, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
