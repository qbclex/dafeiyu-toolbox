package com.dafeiyu.toolsapp.feature.tools.color

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** 渐变色参考 —— `vr4`：178 组双色渐变，点击复制起止色值。 */
@Composable
fun GradientReferenceScreen() {
    val context = LocalContext.current

    Scaffold(topBar = { TopAppBar(title = { Text("渐变色参考") }) }) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(GradientData.gradients) { gradient ->
                val startHex = ColorCore.hexOfArgb(gradient.start)
                val endHex = ColorCore.hexOfArgb(gradient.end)
                Card(
                    Modifier.clickable {
                        val text = "$startHex $endHex"
                        writeClipboardText(context, text)
                        toast(context, "已复制 $text")
                    },
                ) {
                    Column {
                        Box(
                            Modifier.fillMaxWidth().height(80.dp)
                                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(gradient.start.toInt()), Color(gradient.end.toInt())),
                                    ),
                                ),
                        )
                        Row(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(
                                gradient.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text("$startHex → $endHex", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
