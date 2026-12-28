package com.dafeiyu.toolsapp.feature.tools.color

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText

/** MD3 参考色 —— `zo6`：预设种子 + HEX 输入，6 组色板 × tone 0-100。 */
@Composable
fun Md3ColorReferenceScreen() {
    val context = LocalContext.current
    var seed by remember { mutableStateOf(Md3ColorModel.seeds.first().argb) }
    var hexInput by remember { mutableStateOf(ColorCore.hexOfArgb(seed)) }
    var hexError by remember { mutableStateOf(false) }
    val roles = remember(seed) { Md3ColorModel.roles(seed) }

    Scaffold(topBar = { TopAppBar(title = { Text("MD3参考色") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("预设", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Md3ColorModel.seeds) { item ->
                    FilterChip(
                        selected = seed == item.argb,
                        onClick = {
                            seed = item.argb
                            hexInput = ColorCore.hexOfArgb(seed)
                            hexError = false
                        },
                        leadingIcon = {
                            Box(
                                Modifier.size(16.dp).clip(CircleShape)
                                    .background(Color(item.argb.toInt())),
                            )
                        },
                        label = { Text(item.name) },
                    )
                }
            }

            OutlinedTextField(
                value = hexInput,
                onValueChange = { text ->
                    hexInput = text
                    val value = ColorCore.seedFromInput(text)
                    if (value != null) {
                        seed = value
                        hexError = false
                    } else {
                        hexError = text.trim().isNotEmpty()
                    }
                },
                label = { Text("HEX 色值") },
                placeholder = { Text("请输入有效的 HEX，如 #1A6B52") },
                isError = hexError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val hex = ColorCore.hexOfArgb(seed)
                    writeClipboardText(context, hex)
                    toast(context, "已复制 $hex")
                },
            ) { Text("复制当前种子色") }

            roles.forEach { role ->
                Text(
                    "${role.zh} ${role.en}",
                    style = MaterialTheme.typography.titleSmall,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(role.tones.indices.toList()) { index ->
                        val argb = role.tones[index]
                        val hex = ColorCore.hexOfArgb(argb.toLong() and 0xFFFFFFFFL)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(argb))
                                    .clickable {
                                        writeClipboardText(context, hex)
                                        toast(context, "已复制 $hex")
                                    },
                            )
                            Text(
                                Md3ColorModel.toneStops[index].toString(),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}
