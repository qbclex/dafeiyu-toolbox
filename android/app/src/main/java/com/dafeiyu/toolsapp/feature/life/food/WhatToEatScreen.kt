package com.dafeiyu.toolsapp.feature.life.food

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import kotlin.random.Random

@Composable
fun WhatToEatScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(WhatToEatKit.PREFS, 0) }
    val dishes = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getString(WhatToEatKit.KEY, null)
            val parsed = runCatching { JSONArray(saved ?: "[]") }.getOrNull()
            if (parsed != null && parsed.length() > 0) {
                for (i in 0 until parsed.length()) add(parsed.optString(i))
            } else {
                addAll(WhatToEatKit.defaults)
            }
        }
    }
    fun persist() {
        prefs.edit().putString(WhatToEatKit.KEY, JSONArray(dishes.toList()).toString()).apply()
    }

    var picked by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Int?>(null) }
    var draft by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text(WhatToEatKit.TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        picked ?: if (dishes.isEmpty()) WhatToEatKit.EMPTY else "？",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        WhatToEatKit.COUNT_PREFIX + dishes.size + WhatToEatKit.COUNT_SUFFIX,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Button(
                        onClick = { if (dishes.isNotEmpty()) picked = dishes[Random.nextInt(dishes.size)] },
                        enabled = dishes.isNotEmpty(),
                    ) { Text(WhatToEatKit.PICK) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = {
                    draft = ""
                    adding = true
                }) { Text(WhatToEatKit.ADD) }
            }
            dishes.forEachIndexed { index, dish ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(dish, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            draft = dish
                            editing = index
                        }) { Text(WhatToEatKit.EDIT) }
                        TextButton(onClick = {
                            dishes.removeAt(index)
                            persist()
                        }) { Text("删除") }
                    }
                }
            }
        }
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(WhatToEatKit.ADD) },
            text = {
                OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (draft.isNotBlank()) {
                        dishes.add(draft.trim())
                        persist()
                    }
                    adding = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("取消") } },
        )
    }
    editing?.let { index ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(WhatToEatKit.EDIT) },
            text = {
                OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (draft.isNotBlank() && index in dishes.indices) {
                        dishes[index] = draft.trim()
                        persist()
                    }
                    editing = null
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("取消") } },
        )
    }
}
