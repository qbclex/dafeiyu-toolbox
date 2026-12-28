package com.dafeiyu.toolsapp.feature.life.screeninfo

import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Suppress("DEPRECATION")
@Composable
fun ScreenInfoScreen() {
    val context = LocalContext.current
    val rows = remember { buildRows(context) }

    Scaffold(topBar = { TopAppBar(title = { Text(ScreenInfoKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(ScreenInfoKit.SIZE_RES, style = MaterialTheme.typography.titleSmall)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    for ((k, v) in rows) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(k, style = MaterialTheme.typography.bodySmall)
                            Text(v, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

private fun buildRows(context: Context): List<Pair<String, String>> {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val metrics = DisplayMetrics()
    @Suppress("DEPRECATION")
    wm.defaultDisplay.getRealMetrics(metrics)
    val dpi = metrics.densityDpi
    val display = wm.defaultDisplay
    val refresh = runCatching { display.refreshRate }.getOrDefault(0f)
    val mode = runCatching { display.mode }.getOrNull()
    val width = metrics.widthPixels
    val height = metrics.heightPixels
    return listOf(
        ScreenInfoKit.PHYSICAL_RES to "$width × $height",
        ScreenInfoKit.LOGICAL_RES to "${metrics.widthPixels / metrics.density} × ${metrics.heightPixels / metrics.density} dp",
        ScreenInfoKit.MIN_WIDTH to "${(metrics.widthPixels / metrics.density).toInt()} dp",
        ScreenInfoKit.SCREEN_SIZE to ScreenInfoKit.formatInches(ScreenInfoKit.diagonalInches(width, height, dpi)),
        ScreenInfoKit.PHYSICAL_SIZE to ScreenInfoKit.physicalSize(width, height, dpi),
        ScreenInfoKit.ASPECT to ScreenInfoKit.aspectRatio(width, height),
        ScreenInfoKit.REFRESH to if (refresh > 0f) String.format("%.1f Hz", refresh) else ScreenInfoKit.UNKNOWN,
        ScreenInfoKit.TOUCH_RATE to ScreenInfoKit.UNKNOWN,
        ScreenInfoKit.BRIGHTNESS to ScreenInfoKit.UNKNOWN,
        ScreenInfoKit.GAMUT to ScreenInfoKit.UNKNOWN,
        ScreenInfoKit.DENSITY to "$dpi dpi · ${metrics.density}x · ${ScreenInfoKit.densityBucket(dpi)}",
        ScreenInfoKit.ORIENTATION to (if (width >= height) ScreenInfoKit.HORIZONTAL else ScreenInfoKit.VERTICAL) + " · " + ScreenInfoKit.FLAT,
        "Android" to Build.VERSION.RELEASE,
    )
}
