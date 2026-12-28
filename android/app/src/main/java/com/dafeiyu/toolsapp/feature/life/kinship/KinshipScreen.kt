package com.dafeiyu.toolsapp.feature.life.kinship

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KinshipScreen() {
    val chain = remember { mutableStateListOf<String>() }
    var query by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val result = KinshipKit.resolve(chain.toList())
    val matches = KinshipKit.reverse(query)

    Scaffold(topBar = { TopAppBar(title = { Text(KinshipKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(KinshipKit.STEP_HINT, style = MaterialTheme.typography.bodySmall)
            Text(KinshipKit.chainLabel(chain.toList()), style = MaterialTheme.typography.titleMedium)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((step, label) in KinshipKit.STEPS) {
                    AssistChip(onClick = { chain += step }, label = { Text(label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { if (chain.isNotEmpty()) chain.removeAt(chain.size - 1) }) {
                    Text(KinshipKit.BACK)
                }
                OutlinedButton(onClick = { chain.clear() }) { Text(KinshipKit.CLEAR) }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val text = when {
                        chain.isEmpty() -> KinshipKit.EMPTY_CHAIN
                        result == null -> KinshipKit.UNKNOWN
                        else -> result.name
                    }
                    Text(text, style = MaterialTheme.typography.headlineSmall)
                    if (result != null && result.aliases.isNotEmpty()) {
                        Text("又称：" + result.aliases.joinToString(" / "), style = MaterialTheme.typography.bodySmall)
                    }
                    if (result != null) {
                        TextButton(onClick = { clipboard.setText(AnnotatedString(result.name)) }) {
                            Text(KinshipKit.COPY)
                        }
                    }
                }
            }

            Text(KinshipKit.REVERSE, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(KinshipKit.REVERSE_HINT) },
            )
            if (query.isNotBlank() && matches.isEmpty()) {
                Text(KinshipKit.NO_MATCH, style = MaterialTheme.typography.bodySmall)
            }
            for (m in matches) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(m.name, style = MaterialTheme.typography.titleSmall)
                        Text(KinshipKit.chainLabel(m.chain), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
