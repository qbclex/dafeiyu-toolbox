package com.dafeiyu.toolsapp.feature.life.hidden

import androidx.activity.compose.BackHandler

import android.content.ComponentName
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HiddenSettingsScreen() {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("全部") }
    var intro by remember { mutableStateOf(true) }
    var detail by remember { mutableStateOf<HiddenSettingsData.Item?>(null) }
    BackHandler(enabled = detail != null) { detail = null }
    val list = HiddenSettingsKit.filter(query, category)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Scaffold(topBar = { TopAppBar(title = { Text(HiddenSettingsKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (intro) {
                Card {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(HiddenSettingsKit.INTRO, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { intro = false }) { Text("我知道了") }
                    }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(HiddenSettingsKit.SEARCH_HINT) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        TextButton(onClick = { query = "" }) { Text(HiddenSettingsKit.CLEAR) }
                    }
                },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in listOf("全部") + HiddenSettingsData.categories) {
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                }
            }
            Text("共 " + list.size + " 项", style = MaterialTheme.typography.labelSmall)
            for (item in list) {
                Card(Modifier.fillMaxWidth().clickable { detail = item }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                        if (item.desc.isNotBlank()) {
                            Text(item.desc, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(item.cat + " · " + item.activity, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    val item = detail
    if (item != null) {
        ModalBottomSheet(onDismissRequest = { detail = null }) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                if (item.desc.isNotBlank()) Text(item.desc, style = MaterialTheme.typography.bodyMedium)
                Text(item.pkg + "/" + item.activity, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = {
                        if (item.pkg.isBlank() || item.activity.isBlank()) {
                            Toast.makeText(context, HiddenSettingsKit.UNSUPPORTED, Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        runCatching {
                            context.startActivity(
                                Intent().setComponent(ComponentName(item.pkg, item.activity))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }.onFailure {
                            Toast.makeText(context, HiddenSettingsKit.OPEN_FAILED, Toast.LENGTH_SHORT).show()
                        }
                        detail = null
                    }) { Text("打开") }
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(item.pkg + "/" + item.activity))
                    }) { Text("复制组件") }
                    TextButton(onClick = { detail = null }) { Text("关闭") }
                }
            }
        }
    }
}
