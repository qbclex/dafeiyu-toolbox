package com.dafeiyu.toolsapp.feature.find.butterfly

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.find.findHttpGet
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 蝴蝶图鉴 —— `o41` 登录门 + `qv` 目录；远端接口要求大肥鱼账号（AUTH_REQUIRED）。 */
@Composable
fun ButterflyScreen() {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var authRequired by remember { mutableStateOf(false) }
    var manifest by remember { mutableStateOf<ButterflyManifest?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val text = withContext(Dispatchers.IO) { findHttpGet(ButterflyKit.MANIFEST_URL) }
            if (ButterflyKit.isAuthRequired(text)) {
                authRequired = true
            } else {
                manifest = ButterflyKit.parseManifest(text)
                authRequired = false
            }
        } catch (e: Exception) {
            authRequired = false
            error = e.message
        } finally {
            loading = false
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(ButterflyKit.TITLE) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                loading -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CircularProgressIndicator() }
                authRequired -> {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(ButterflyKit.LOGIN_TITLE, style = MaterialTheme.typography.titleMedium)
                            Text(ButterflyKit.LOGIN_DESC, style = MaterialTheme.typography.bodyMedium)
                            Button(
                                onClick = { toast(context, "请先在大肥鱼工具箱内登录账号") },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("登录大肥鱼账号") }
                            TextButton(onClick = { reload++ }) { Text("重新检查") }
                        }
                    }
                }
                error != null -> {
                    Text("加载失败：$error", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload++ }) { Text("重试") }
                }
                else -> {
                    Text(ButterflyKit.FIRST_BATCH, style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(ButterflyKit.SEARCH_HINT) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val categories = manifest?.categories.orEmpty()
                        .filter { query.isBlank() || it.name.contains(query, true) }
                    if (categories.isEmpty()) {
                        Text(ButterflyKit.EMPTY)
                    } else {
                        Text("共 ${manifest?.total ?: categories.sumOf { it.count }} 个物种", style = MaterialTheme.typography.titleSmall)
                        for (category in categories) {
                            Card(Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(category.name, fontWeight = FontWeight.SemiBold)
                                    Text("${category.count}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = {}, label = { Text(ButterflyKit.DIRECTORY) })
                    }
                    Text(ButterflyKit.REGION_NOTE, style = MaterialTheme.typography.bodySmall)
                    Text(ButterflyKit.QUALITY_NOTE, style = MaterialTheme.typography.bodySmall)
                    Text(ButterflyKit.GENERAL_NOTE, style = MaterialTheme.typography.labelSmall)
                    Text(ButterflyKit.LOAD_FAIL, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
