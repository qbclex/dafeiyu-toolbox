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

/** 天干地支 —— `il4.h` 入口，`sk4` 结果排版。 */
@Composable
fun GanZhiScreen() {
    val today = remember { LocalDate.now() }
    var year by remember { mutableStateOf(today.year.toString()) }
    var month by remember { mutableStateOf(today.monthValue.toString()) }
    var day by remember { mutableStateOf(today.dayOfMonth.toString()) }
    var shiChen by remember { mutableIntStateOf(6) }
    var male by remember { mutableStateOf(true) }
    var cityIndex by remember { mutableIntStateOf(0) }

    val result = remember(year, month, day, shiChen, male, cityIndex) {
        runCatching {
            GanZhiKit.compute(
                year = year.toInt(),
                month = month.toInt(),
                day = day.toInt(),
                hour = GanZhiKit.hourOfShiChen(shiChen),
                minute = 0,
                genderMale = male,
                city = GanZhiKit.cities[cityIndex],
            )
        }.getOrNull()
    }

    Scaffold(topBar = { TopAppBar(title = { Text("天干地支") }) }) { inner ->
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
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = male, onClick = { male = true }, label = { Text("男") })
                    FilterChip(selected = !male, onClick = { male = false }, label = { Text("女") })
                    GanZhiKit.cities.forEachIndexed { index, city ->
                        FilterChip(selected = cityIndex == index, onClick = { cityIndex = index }, label = { Text(city.name) })
                    }
                }
            }

            if (result == null) {
                item { Text("请输入有效的日期", color = MaterialTheme.colorScheme.error) }
            } else {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(GanZhiKit.HEADER, style = MaterialTheme.typography.titleMedium)
                            Text("${result.solarLabel} ${result.weekLabel}")
                            Text("${GanZhiKit.LUNAR}${result.lunarLabel}")
                            Text("生肖 ${result.shengXiao} · ${result.xingZuo}", style = MaterialTheme.typography.bodyMedium)
                            Text("${result.shichenFull}")
                            Text(GanZhiKit.BAZI + result.baziLine, fontFamily = FontFamily.Monospace)
                            Text(result.trueSolarNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                items(result.pillars) { pillar ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(pillar.label, style = MaterialTheme.typography.titleSmall)
                                Text(pillar.ganZhi, style = MaterialTheme.typography.titleMedium)
                                Text(pillar.naYin, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("十神 ${pillar.shiShenGan} · 藏干 ${pillar.hideGan.joinToString("/")} · ${pillar.diShi} · 旬空${pillar.xunKong}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${GanZhiKit.DAY_MASTER}：${result.dayMaster}")
                            Text("五行：${result.wuXingLine}")
                            Text(GanZhiKit.MING_GONG + result.mingGong)
                            Text(GanZhiKit.SHEN_GONG + result.shenGong)
                            Text(GanZhiKit.TAI_YUAN + result.taiYuan)
                            Text(GanZhiKit.TAI_XI + result.taiXi)
                            Text("日禄：${result.dayLu} · 值星：${result.zhiXing}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { HorizontalDivider() }
                item { Text(GanZhiKit.DA_YUN_TITLE, style = MaterialTheme.typography.titleMedium) }
                item { Text(result.yunStartLabel, style = MaterialTheme.typography.bodySmall) }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.daYun.forEach { line ->
                            Card {
                                Column(Modifier.padding(10.dp)) {
                                    Text(line.range, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        line.ganZhi,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (line.current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                item { Text(GanZhiKit.LIU_NIAN_TITLE, style = MaterialTheme.typography.titleSmall) }
                item {
                    Text(result.liuNian.joinToString("  "), style = MaterialTheme.typography.bodySmall)
                }
                item { Text(GanZhiKit.XIAO_YUN_TITLE, style = MaterialTheme.typography.titleSmall) }
                item {
                    Text(result.xiaoYun.joinToString("  "), style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text(
                        GanZhiKit.FOOTER,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
