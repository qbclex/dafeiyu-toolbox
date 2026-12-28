package com.dafeiyu.toolsapp.feature.tools.time

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** 紫微斗数 —— `eld.h` 入口，`pkd` 十二宫盘。 */
@Composable
fun ZiWeiScreen() {
    val today = remember { LocalDate.now() }
    var year by remember { mutableStateOf(today.year.toString()) }
    var month by remember { mutableStateOf(today.monthValue.toString()) }
    var day by remember { mutableStateOf(today.dayOfMonth.toString()) }
    var shiChen by remember { mutableIntStateOf(6) }
    var male by remember { mutableStateOf(true) }

    val chart = remember(year, month, day, shiChen, male) {
        runCatching {
            ZiWeiKit.compute(
                solarYear = year.toInt(),
                solarMonth = month.toInt(),
                solarDay = day.toInt(),
                hour = GanZhiKit.hourOfShiChen(shiChen),
                male = male,
            )
        }.getOrNull()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("紫微斗数") }) }) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(year, { year = it }, label = { Text("年") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(month, { month = it }, label = { Text("月") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(day, { day = it }, label = { Text("日") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GanZhiKit.shiChenLabels().indices.forEach { index ->
                        FilterChip(selected = shiChen == index, onClick = { shiChen = index }, label = { Text(GanZhiKit.shiChenLabels()[index]) })
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = male, onClick = { male = true }, label = { Text("男") })
                    FilterChip(selected = !male, onClick = { male = false }, label = { Text("女") })
                }
            }

            if (chart == null) {
                item { Text("请输入有效的日期", color = MaterialTheme.colorScheme.error) }
            } else {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("紫微斗数 · ${chart.lunarLabel}", style = MaterialTheme.typography.titleMedium)
                            Text("八字: ${chart.bazi}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            Text("${chart.ju} · ${chart.yinYang}")
                            Text("命主: ${chart.mingZhu} 身主: ${chart.shenZhu}", style = MaterialTheme.typography.bodySmall)
                            if (chart.huaLine.isNotBlank()) {
                                Text("四化: ${chart.huaLine}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (chart.pattern.isNotBlank()) {
                                Text(chart.pattern, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                items(chart.palaces) { palace ->
                    val isMing = palace.zhi == ZiWeiKit.ZHI[chart.mingIndex]
                    val isShen = palace.zhi == ZiWeiKit.ZHI[chart.shenIndex]
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(palace.zhi + "宫", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    palace.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (isMing) Text("命", style = MaterialTheme.typography.labelSmall)
                                if (isShen) Text("身", style = MaterialTheme.typography.labelSmall)
                            }
                            if (palace.stars.isEmpty()) {
                                Text("借对宫", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text(
                                    palace.stars.joinToString(" ") { star ->
                                        if (star.hua != null) "${star.name}(${star.hua})" else star.name
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                item { HorizontalDivider() }
                item {
                    Text(
                        "排盘规则：命宫由寅起正月逆数生时；五行局取命宫纳音；紫微按生日与局数定位，天府与紫微寅申对称。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
