package com.dafeiyu.toolsapp.feature.life.sysmon

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SystemMonitorScreen() {
    val context = LocalContext.current
    var cpu by remember { mutableStateOf(0) }
    var memUsed by remember { mutableStateOf(0L) }
    var memTotal by remember { mutableStateOf(0L) }
    var battery by remember { mutableStateOf(0) }
    var temp by remember { mutableStateOf(0f) }
    var voltage by remember { mutableStateOf(0) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                battery = SystemMonitorKit.batteryPercent(level, scale)
                temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
                voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(Unit) {
        var prev = runCatching { SystemMonitorKit.parseProcStat(File("/proc/stat").readText()) }.getOrNull()
        while (true) {
            val cur = withContext(Dispatchers.IO) {
                runCatching { SystemMonitorKit.parseProcStat(File("/proc/stat").readText()) }.getOrNull()
            }
            if (prev != null && cur != null) cpu = SystemMonitorKit.cpuPercent(prev, cur)
            if (cur != null) prev = cur
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            memUsed = info.totalMem - info.availMem
            memTotal = info.totalMem
            delay(1000)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(SystemMonitorKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(SystemMonitorKit.SUBTITLE, style = MaterialTheme.typography.bodySmall)
            StatCard(SystemMonitorKit.CPU, "$cpu%", cpu / 100f)
            StatCard(
                SystemMonitorKit.MEMORY,
                SystemMonitorKit.formatBytes(memUsed) + " / " + SystemMonitorKit.formatBytes(memTotal),
                if (memTotal <= 0L) 0f else (memUsed.toDouble() / memTotal).toFloat(),
            )
            StatCard(SystemMonitorKit.BATTERY + " " + battery + "%", "${temp}℃ · ${voltage}mV", battery / 100f)
            Text(
                "数据每秒刷新；CPU 为整机使用率，电池温度与电压来自系统广播。",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, progress: Float) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(value, style = MaterialTheme.typography.headlineSmall)
            LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        }
    }
}
