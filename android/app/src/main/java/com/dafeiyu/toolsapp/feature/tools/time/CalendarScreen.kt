package com.dafeiyu.toolsapp.feature.tools.time

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** 万年历 —— `f.i` 入口，`jzb` 内容：月历 + 选中日黄历。 */
@Composable
fun CalendarScreen() {
    val today = remember { LocalDate.now() }
    var year by remember { mutableStateOf(today.year) }
    var month by remember { mutableStateOf(today.monthValue) }
    var selectedDay by remember { mutableStateOf(today.dayOfMonth) }

    val cells = remember(year, month) { CalendarKit.monthCells(year, month) }
    val info = remember(year, month, selectedDay) { CalendarKit.dayInfo(year, month, selectedDay) }

    Scaffold(topBar = { TopAppBar(title = { Text("万年历") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = {
                    if (month == 1) { year -= 1; month = 12 } else month -= 1
                    selectedDay = 1
                }) { Text("‹") }
                Text("$year 年 $month 月", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    if (month == 12) { year += 1; month = 1 } else month += 1
                    selectedDay = 1
                }) { Text("›") }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                CalendarKit.WEEK_HEADERS.forEach { header ->
                    Text(
                        header,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 月历用普通 Column/Row 网格：外层已是可滚动 Column，
            // 若再放 LazyVerticalGrid 会因无限高度约束直接崩溃。
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { cell ->
                            if (!cell.isCurrentMonth) {
                                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {}
                            } else {
                                val selected = cell.day == selectedDay
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface,
                                        )
                                        .clickable { selectedDay = cell.day }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        cell.day.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    Text(
                                        cell.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${info.solarLabel} ${info.weekdayLabel}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${info.lunarLabel} · 生肖${info.shengXiao}" + if (info.jieQi.isNotBlank()) " · ${info.jieQi}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(info.ganZhiLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                if (info.festivals.isNotEmpty()) {
                    Text(info.festivals.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                }
                Text("冲煞：${info.chongSha}", style = MaterialTheme.typography.bodySmall)
                Text("${info.xiu}宿 · ${info.xiuLuck}", style = MaterialTheme.typography.bodySmall)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LabeledList(CalendarKit.YI, info.yi, Modifier.weight(1f))
                    LabeledList(CalendarKit.JI, info.ji, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LabeledList(title: String, values: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = if (title == CalendarKit.YI) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        Text(
            if (values.isEmpty()) "—" else values.joinToString(" "),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
