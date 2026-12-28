package com.dafeiyu.toolsapp.feature.tools.time

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.BackCircleButton
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun HoroscopeScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(HoroscopeKit.PREFS, 0) }
    var selected by remember {
        mutableStateOf(
            HoroscopeKit.signByName(prefs.getString(HoroscopeKit.KEY_SELECTED_SIGN, HoroscopeKit.DEFAULT_SIGN) ?: HoroscopeKit.DEFAULT_SIGN),
        )
    }
    var detailOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = detailOpen) { detailOpen = false }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (detailOpen) HoroscopeKit.titleOf(selected) else "星座运势")
                },
                navigationIcon = if (detailOpen) {
                    {
                        BackCircleButton(onClick = { detailOpen = false })
                    }
                } else {
                    null
                },
            )
        },
    ) { inner ->
        if (!detailOpen) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().padding(inner).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(HoroscopeKit.signs) { sign ->
                    Card(
                        onClick = {
                            selected = sign
                            detailOpen = true
                            prefs.edit().putString(HoroscopeKit.KEY_SELECTED_SIGN, sign.name).apply()
                        },
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(sign.symbol, fontSize = 32.sp)
                            Text(sign.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        } else {
            HoroscopeDetail(sign = selected)
        }
    }
}

@Composable
private fun HoroscopeDetail(sign: ZodiacSign) {
    var state by remember(sign) { mutableStateOf<Result<HoroscopeData>?>(null) }

    LaunchedEffect(sign) {
        state = null
        state = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(HoroscopeKit.urlFor(sign)).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "DaFeiYuApp/1.0")
                }
                try {
                    HoroscopeKit.parse(conn.inputStream.bufferedReader().use { it.readText() })
                } finally {
                    conn.disconnect()
                }
            }
        }
    }

    val result = state
    if (result == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val data = result.getOrNull()
    if (data == null) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                result.exceptionOrNull()?.message ?: HoroscopeKit.ERROR_CONNECT,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(sign.symbol, fontSize = 36.sp)
            Column {
                Text(sign.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (data.date.isNotBlank()) {
                    Text(data.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (data.summary.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Text(data.summary, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
        val chips = listOfNotNull(
            data.luckyColor.takeIf { it.isNotBlank() }?.let { "幸运颜色" to it },
            data.luckyNumber.takeIf { it.isNotBlank() }?.let { "幸运数字" to it },
            data.luckySign.takeIf { it.isNotBlank() }?.let { "幸运星座" to it },
            data.healthIndex.takeIf { it.isNotBlank() }?.let { "健康指数" to it },
        )
        if (chips.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { (label, value) ->
                    Card {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall)
                            Text(value, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        FortuneSection("综合运势", data.overall)
        FortuneSection("爱情运势", data.love)
        FortuneSection("事业运势", data.work)
        FortuneSection("财运运势", data.money)
        FortuneSection("健康运势", data.health)
    }
}

@Composable
private fun FortuneSection(title: String, body: String) {
    if (body.isBlank()) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
