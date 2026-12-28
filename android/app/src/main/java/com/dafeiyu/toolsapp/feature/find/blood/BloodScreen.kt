package com.dafeiyu.toolsapp.feature.find.blood

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 血型遗传 —— `x72` 屏；等位基因等权枚举（推断见报告）。 */
@Composable
fun BloodScreen() {
    var father by remember { mutableStateOf<BloodType?>(null) }
    var mother by remember { mutableStateOf<BloodType?>(null) }
    val chances = remember(father, mother) {
        if (father != null && mother != null) BloodKit.chance(father!!, mother!!) else emptyList()
    }

    Scaffold(topBar = { TopAppBar(title = { Text(BloodKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(BloodKit.FATHER, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (type in BloodType.values()) {
                    FilterChip(
                        selected = father == type,
                        onClick = { father = type },
                        label = { Text(type.label) },
                    )
                }
            }
            Text(BloodKit.MOTHER, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (type in BloodType.values()) {
                    FilterChip(
                        selected = mother == type,
                        onClick = { mother = type },
                        label = { Text(type.label) },
                    )
                }
            }
            if (chances.isEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Text(BloodKit.RESULT_EMPTY, Modifier.padding(16.dp))
                }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(BloodKit.summary(chances), style = MaterialTheme.typography.titleMedium)
                        for (chance in chances) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(chance.type.label, fontWeight = FontWeight.SemiBold)
                                    Text(BloodKit.percentText(chance.percent))
                                }
                                LinearProgressIndicator(
                                    progress = { (chance.percent / 100.0).toFloat() },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
            Text(BloodKit.EXPLAIN_TITLE, style = MaterialTheme.typography.titleSmall)
            Text(BloodKit.EXPLAIN, style = MaterialTheme.typography.bodyMedium)
            Text(BloodKit.NOTE, style = MaterialTheme.typography.labelSmall)
        }
    }
}
