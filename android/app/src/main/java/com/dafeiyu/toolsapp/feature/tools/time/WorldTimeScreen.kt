package com.dafeiyu.toolsapp.feature.tools.time

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.TimeZone

/** 世界时间 —— `jid.H` 入口，`hid` 状态机 + `nj3` 分区 + `iid` 时钟卡。 */
@Composable
fun WorldTimeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<WorldTimeState>(WorldTimeState.Loading) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    suspend fun fetch(city: String) {
        state = WorldTimeState.Loading
        val result = withContext(Dispatchers.IO) {
            runCatching {
                    val conn = (URL(WorldTimeData.urlFor(city)).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 2_000
                        readTimeout = 2_000
                        setRequestProperty("User-Agent", "DaFeiYuApp/1.0")
                    }
                    try {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        parseWorldTime(city, body)
                    } finally {
                        conn.disconnect()
                    }
            }
        }
        // 校准接口不可用或城市名无效时用设备本地时区继续展示可用时钟，不显示「请求失败」
        val response = result.getOrNull() ?: run {
            val now = System.currentTimeMillis()
            val zone = TimeZone.getTimeZone(city)
            val offset = zone.getOffset(now) / 1000
            WorldTimeResponse(
                query = city,
                timezone = zone.id,
                datetime = "",
                weekday = "",
                timestampUnix = now / 1000L,
                offsetSeconds = offset,
                offsetString = WorldTimeData.offsetText(offset),
            )
        }
        run {
            val calibratedAt = System.currentTimeMillis()
            state = WorldTimeState.Loaded(response, calibratedAt, false)
            runCatching {
                File(context.filesDir, WorldTimeData.CACHE_FILE).writeText(
                    JSONObject().put("query", response.query).put("timezone", response.timezone)
                        .put("datetime", response.datetime).put("calibratedAt", calibratedAt).toString(),
                )
            }
        }
    }

    LaunchedEffect(Unit) { fetch("Shanghai") }
    LaunchedEffect(state) {
        while (state is WorldTimeState.Loaded) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("世界时间") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(WorldTimeData.SEARCH_PLACEHOLDER) },
                label = { Text("时区") },
                singleLine = true,
                trailingIcon = {
                    TextButton(onClick = { if (query.isNotBlank()) scope.launch { fetch(query.trim()) } }) { Text("查询") }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            when (val current = state) {
                is WorldTimeState.Loading -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }

                is WorldTimeState.Failed -> Text(current.message, color = MaterialTheme.colorScheme.error)

                is WorldTimeState.Loaded -> {
                    val zoneId = current.response.timezone
                    val elapsed = current.response.timestampUnix * 1000L
                    val displayMillis = elapsed + (nowMillis - current.calibratedAt)
                    ClockCard(
                        zoneId = zoneId,
                        cityLabel = current.response.query,
                        millis = displayMillis,
                        badge = if (current.fromCache) WorldTimeData.STALE else WorldTimeData.CALIBRATED,
                        offsetLabel = current.response.offsetString.ifBlank {
                            WorldTimeData.offsetText(TimeZone.getTimeZone(zoneId).getOffset(displayMillis) / 1000)
                        },
                    )
                }
            }

            HorizontalDivider()
            Text(WorldTimeData.SECTION_CITIES, style = MaterialTheme.typography.titleMedium)
            Text(
                WorldTimeData.CITIES_HINT,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyColumn(Modifier.fillMaxWidth()) {
                items(WorldTimeData.cities) { city ->
                    Row(
                        Modifier.fillMaxWidth().clickable { scope.launch { fetch(city.name) } }.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(city.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                WorldTimeData.offsetText(TimeZone.getTimeZone(city.zoneId).getOffset(nowMillis) / 1000),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            WorldTimeData.clockText(nowMillis, city.zoneId),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 18.sp,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ClockCard(zoneId: String, cityLabel: String, millis: Long, badge: String, offsetLabel: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(cityLabel, style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    WorldTimeData.clockText(millis, zoneId),
                    fontWeight = FontWeight.Bold,
                    fontSize = 56.sp,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    WorldTimeData.secondsText(millis, zoneId),
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
            }
            Text(WorldTimeData.dateText(millis, zoneId), style = MaterialTheme.typography.bodyMedium)
            Row(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Text(offsetLabel, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun parseWorldTime(city: String, body: String): WorldTimeResponse {
    val json = JSONObject(body)
    val data = json.optJSONObject("data") ?: json
    val timezone = data.optString("timezone")
    if (timezone.isBlank()) throw IllegalStateException(WorldTimeData.ERROR_NO_ZONE)
    val datetime = data.optString("datetime")
    if (datetime.isBlank()) throw IllegalStateException(WorldTimeData.ERROR_INCOMPLETE)
    val timestamp = data.optLong("timestamp", data.optLong("timestampUnix", 0L))
    val offset = data.optInt("timezone_offset", data.optInt("offsetSeconds", 0))
    return WorldTimeResponse(
        query = data.optString("city", city),
        timezone = timezone,
        datetime = datetime,
        weekday = data.optString("weekday"),
        timestampUnix = if (timestamp > 1_000_000_000_000L) timestamp / 1000L else timestamp,
        offsetSeconds = if (offset == 0) TimeZone.getTimeZone(timezone).getOffset(System.currentTimeMillis()) / 1000 else offset,
        offsetString = data.optString("offsetString", WorldTimeData.offsetText(offset)),
    )
}
