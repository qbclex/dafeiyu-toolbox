package com.dafeiyu.toolsapp.feature.tools.time

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** 时间屏幕 —— `n6c.c` 入口，`l6c` 模板/世界时钟/防烧屏，10 秒级刷新。 */
@Composable
fun TimeScreen() {
    var templateIndex by remember { mutableIntStateOf(0) }
    var use24h by remember { mutableStateOf(true) }
    var showSeconds by remember { mutableStateOf(true) }
    var showDate by remember { mutableStateOf(true) }
    var showWorld by remember { mutableStateOf(false) }
    var keepOn by remember { mutableStateOf(false) }
    var burnIn by remember { mutableStateOf(true) }
    var burnInDelay by remember { mutableIntStateOf(TimeScreenData.DEFAULT_DELAY_MINUTES) }
    var autoDim by remember { mutableStateOf(true) }
    var selectedZones by remember { mutableStateOf(listOf("Europe/London", "America/New_York", "Asia/Tokyo")) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    val template = TimeScreenData.templates[templateIndex]
    val pattern = when {
        template.showAmPm && !use24h -> "hh:mm"
        showSeconds || template.useSeconds -> if (use24h) "HH:mm:ss" else "hh:mm:ss"
        else -> if (use24h) "HH:mm" else "hh:mm"
    }
    val timeText = remember(nowMillis, pattern) { format("", nowMillis, pattern) }
    val amPm = remember(nowMillis) { format("", nowMillis, "a") }

    Scaffold(topBar = { TopAppBar(title = { Text("时间屏幕") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)))
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        timeText,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (templateIndex % 2 == 1) FontFamily.Serif else FontFamily.Default,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (template.showAmPm && !use24h) {
                        Text(amPm, fontSize = 20.sp, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp))
                    }
                }
                if (showDate) {
                    Text(
                        format("", nowMillis, template.datePattern),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("模板", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TimeScreenData.templates.indices.toList()) { index ->
                        FilterChip(
                            selected = index == templateIndex,
                            onClick = { templateIndex = index },
                            label = { Text(TimeScreenData.templates[index].label) },
                        )
                    }
                }

                HorizontalDivider()
                SettingRow("24 小时制", use24h) { use24h = it }
                SettingRow("显示秒", showSeconds) { showSeconds = it }
                SettingRow("显示日期", showDate) { showDate = it }
                SettingRow("世界时钟", showWorld) { showWorld = it }

                if (showWorld) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TimeScreenData.zones) { zone ->
                            val selected = zone.zoneId in selectedZones
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedZones = if (selected) selectedZones - zone.zoneId
                                    else selectedZones + zone.zoneId
                                },
                                label = { Text(zone.label) },
                            )
                        }
                    }
                    selectedZones.forEach { zoneId ->
                        val clock = remember(nowMillis, zoneId) { format(zoneId, nowMillis, "HH:mm:ss") }
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(TimeScreenData.zoneLabel(zoneId), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    TimeScreenData.utcOffsetText(TimeZone.getTimeZone(zoneId).getOffset(nowMillis)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(clock, fontFamily = FontFamily.Monospace, fontSize = 18.sp)
                        }
                    }
                }

                HorizontalDivider()
                SettingRow("保持屏幕常亮", keepOn) { keepOn = it }
                SettingRow("防烧屏", burnIn) { burnIn = it }
                if (burnIn) {
                    Text(
                        "启用延迟：${burnInDelay} 分钟",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = burnInDelay.toFloat(),
                        onValueChange = { burnInDelay = it.toInt().coerceIn(1, 30) },
                        valueRange = 1f..30f,
                        steps = 28,
                    )
                    SettingRow("自动降低亮度", autoDim) { autoDim = it }
                }
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        when {
                            !burnIn -> TimeScreenData.BURN_IN_OFF
                            else -> TimeScreenData.BURN_IN_ACTIVE
                        },
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Text(
                    TimeScreenData.burnInPendingText(burnInDelay),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun format(zoneId: String, millis: Long, pattern: String): String {
    val formatter = SimpleDateFormat(pattern, Locale.CHINA)
    if (zoneId.isNotBlank()) formatter.timeZone = TimeZone.getTimeZone(zoneId)
    return formatter.format(Date(millis))
}
