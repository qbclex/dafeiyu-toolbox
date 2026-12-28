package com.dafeiyu.toolsapp.feature.life.deviceinfo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import android.os.Build

@Composable
fun DeviceInfoScreen() {
    val clipboard = LocalClipboardManager.current
    val rows = deviceRows()
    val joined = rows.joinToString("\n") { (k, v) -> "$k：$v" }

    Scaffold(topBar = { TopAppBar(title = { Text("设备信息") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Card(Modifier.fillMaxWidth().clickable { clipboard.setText(AnnotatedString(joined)) }) {
                Column(Modifier.padding(12.dp)) {
                    for ((k, v) in rows) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(k, style = MaterialTheme.typography.bodySmall)
                            Text(v, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider()
                    }
                }
            }
            Text(
                "点击卡片复制整份设备信息",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun deviceRows(): List<Pair<String, String>> {
    val values = listOf(
        Build.MANUFACTURER,
        Build.BRAND,
        Build.MODEL,
        Build.DEVICE,
        Build.PRODUCT,
        Build.HARDWARE,
        Build.BOARD,
        Build.VERSION.RELEASE,
        Build.VERSION.SDK_INT.toString(),
        Build.VERSION.CODENAME,
        Build.FINGERPRINT,
        Build.HOST,
        Build.TAGS,
        Build.TYPE,
        Build.USER,
        Build.VERSION.INCREMENTAL,
        Build.ID,
        Build.DISPLAY,
        Build.TIME.toString(),
        Build.VERSION.SDK_INT.toString(),
    )
    return DeviceInfoData.labels.zip(values)
}
