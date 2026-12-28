package com.dafeiyu.toolsapp.feature.parse

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

private enum class ParseMode { BILI, GENERIC, DOUYIN }

@Composable
private fun ParseWorkbenchScreen(title: String, mode: ParseMode) {
    var link by remember { mutableStateOf("") }
    var video by remember { mutableStateOf<ParseKit.Video?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var request by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(request) {
        if (request == 0) return@LaunchedEffect
        if (link.isBlank()) {
            error = ParseKit.EMPTY
            video = null
            return@LaunchedEffect
        }
        loading = true
        error = null
        video = null
        val result = when (mode) {
            ParseMode.BILI -> ParseKit.parseBili(link)
            ParseMode.GENERIC -> ParseKit.parseGeneric(link)
            ParseMode.DOUYIN -> Result.failure(IllegalStateException(ParseKit.NOT_FOUND))
        }
        result.onSuccess { video = it }
            .onFailure { error = it.message ?: ParseKit.NOT_FOUND }
        loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                label = { Text(ParseKit.INPUT_LABEL) },
                placeholder = { Text(ParseKit.INPUT_HINT) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
            Button(onClick = { request++ }, enabled = !loading) {
                Text(if (loading) ParseKit.FETCHING else ParseKit.START)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            video?.let { info ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(info.title, style = MaterialTheme.typography.titleMedium)
                        if (info.author.isNotBlank()) {
                            Text(info.author, style = MaterialTheme.typography.bodySmall)
                        }
                        val duration = ParseKit.durationText(info.durationSec)
                        if (duration.isNotEmpty()) {
                            Text("时长 " + duration, style = MaterialTheme.typography.labelSmall)
                        }
                        if (info.desc.isNotBlank()) {
                            Text(
                                info.desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            info.playUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedButton(onClick = {
                    video?.playUrl?.takeIf { it.isNotBlank() }?.let {
                        clipboard.setText(AnnotatedString(it))
                        Toast.makeText(context, ParseKit.COPIED, Toast.LENGTH_SHORT).show()
                    }
                }) { Text(ParseKit.COPY) }
                OutlinedButton(onClick = {
                    video?.playUrl?.takeIf { it.isNotBlank() }?.let {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it)))
                        }
                    }
                }) { Text(ParseKit.OPEN) }
            }
        }
    }
}

@Composable
fun BiliParseScreen() = ParseWorkbenchScreen("bilibili解析", ParseMode.BILI)

@Composable
fun DouyinParseScreen() = ParseWorkbenchScreen("解析4", ParseMode.DOUYIN)

@Composable
fun Parse1Screen() = ParseWorkbenchScreen("解析1", ParseMode.GENERIC)

@Composable
fun Parse2Screen() = ParseWorkbenchScreen("解析2", ParseMode.GENERIC)

@Composable
fun Parse3Screen() = ParseWorkbenchScreen("解析3", ParseMode.GENERIC)

@Composable
fun Parse5Screen() = ParseWorkbenchScreen("解析5", ParseMode.GENERIC)

@Composable
fun Parse6Screen() = ParseWorkbenchScreen("解析6", ParseMode.GENERIC)

@Composable
fun Parse7Screen() = ParseWorkbenchScreen("解析7", ParseMode.GENERIC)

@Composable
fun Parse8Screen() = ParseWorkbenchScreen("解析8", ParseMode.GENERIC)

@Composable
fun Parse9Screen() = ParseWorkbenchScreen("解析9", ParseMode.GENERIC)

@Composable
fun Parse10Screen() = ParseWorkbenchScreen("解析10", ParseMode.GENERIC)

@Composable
fun Parse11Screen() = ParseWorkbenchScreen("解析11", ParseMode.GENERIC)
