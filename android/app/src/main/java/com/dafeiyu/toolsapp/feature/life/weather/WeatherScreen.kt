package com.dafeiyu.toolsapp.feature.life.weather

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun WeatherScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("weather_cities", 0) }
    val cities = remember {
        mutableStateListOf<WeatherKit.City>().apply {
            val raw = prefs.getString("cities", "")
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            WeatherKit.City(
                                o.optString("name"), o.optString("admin"), o.optString("country"),
                                o.optDouble("lat"), o.optDouble("lon"),
                            ),
                        )
                    }
                }
            }
            if (isEmpty()) add(WeatherKit.City(WeatherKit.DEFAULT_CITY, "", "中国", 39.9042, 116.4074))
        }
    }
    fun persist() {
        val arr = JSONArray()
        for (c in cities) {
            arr.put(
                JSONObject()
                    .put("name", c.name).put("admin", c.admin).put("country", c.country)
                    .put("lat", c.lat).put("lon", c.lon),
            )
        }
        prefs.edit().putString("cities", arr.toString()).apply()
    }

    var index by remember { mutableIntStateOf(0) }
    var forecast by remember { mutableStateOf<WeatherKit.Forecast?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WeatherKit.City>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val city = cities.getOrNull(index)

    LaunchedEffect(index, reload) {
        val target = cities.getOrNull(index) ?: return@LaunchedEffect
        loading = true
        error = ""
        val res = withContextIo { NewsNet.get(WeatherKit.forecastUrl(target)) }
        loading = false
        res.onSuccess { forecast = WeatherKit.parseForecast(it) }
            .onFailure { error = WeatherKit.FAIL }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(WeatherKit.TITLE) },
                actions = {
                    TextButton(onClick = { showDialog = true }) { Text(WeatherKit.MANAGE) }
                },
            )
        },
    ) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (cities.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cities.forEachIndexed { i, c ->
                        TextButton(onClick = { index = i }) {
                            Text(if (i == index) "● " + c.name else c.name)
                        }
                    }
                }
            }
            when {
                loading -> Text(WeatherKit.LOCATING, style = MaterialTheme.typography.titleMedium)
                error.isNotBlank() -> Column {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { reload++ }) { Text("重试") }
                }
                else -> {
                    val f = forecast
                    val current = f?.current
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(city?.label ?: "", style = MaterialTheme.typography.titleMedium)
                            Text(WeatherKit.temp(current?.temp ?: 0.0), style = MaterialTheme.typography.displayMedium)
                            Text(WeatherKit.describe(current?.code ?: 0), style = MaterialTheme.typography.titleMedium)
                            Text(
                                "体感 " + WeatherKit.temp(current?.feels ?: 0.0) +
                                    " · 湿度 " + (current?.humidity ?: 0) + "%" +
                                    " · 风速 " + WeatherKit.temp(current?.wind ?: 0.0).removeSuffix("°"),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    for (d in f?.days.orEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(d.date, style = MaterialTheme.typography.bodyMedium)
                            Text(WeatherKit.describe(d.code), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                WeatherKit.temp(d.min) + " ~ " + WeatherKit.temp(d.max) + " · 降水 " + d.rain + "%",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
            Text(WeatherKit.CREDIT, style = MaterialTheme.typography.labelSmall)
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(WeatherKit.PICK_CITY) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        Button(
                            onClick = {
                                val q = query.trim()
                                if (q.isEmpty()) return@Button
                                searching = true
                                scope.launch(Dispatchers.IO) {
                                    val res = NewsNet.get(WeatherKit.geoUrl(q))
                                    results = res.getOrDefault("").let(WeatherKit::parseGeo)
                                    searching = false
                                }
                            },
                        ) { Text(WeatherKit.SEARCH) }
                    }
                    if (searching) Text(WeatherKit.LOCATING, style = MaterialTheme.typography.bodySmall)
                    if (results.isEmpty() && !searching) {
                        Text(WeatherKit.EMPTY, style = MaterialTheme.typography.bodySmall)
                    }
                    for (r in results) {
                        Text(
                            r.label,
                            Modifier.fillMaxWidth().clickable {
                                if (cities.none { it.lat == r.lat && it.lon == r.lon }) cities += r
                                index = cities.indexOfFirst { it.lat == r.lat && it.lon == r.lon }.coerceAtLeast(0)
                                persist()
                                showDialog = false
                            }.padding(vertical = 6.dp),
                        )
                    }
                    HorizontalDivider()
                    Text(WeatherKit.MANAGE, style = MaterialTheme.typography.titleSmall)
                    for ((i, c) in cities.toList().withIndex()) {
                        Text(
                            (if (i == index) "● " else "") + c.label,
                            Modifier.fillMaxWidth().clickable {
                                index = i
                                showDialog = false
                            }.padding(vertical = 6.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDialog = false }) { Text("关闭") } },
        )
    }
}

private suspend fun <T> withContextIo(block: () -> T): T =
    kotlinx.coroutines.withContext(Dispatchers.IO) { block() }
