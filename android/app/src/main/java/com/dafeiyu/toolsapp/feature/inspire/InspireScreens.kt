package com.dafeiyu.toolsapp.feature.inspire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** 流光笺 —— `ndd.u`：文案图文浏览。 */
@Composable
fun WenAnScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf(InspireKit.FALLBACK_NOTES) }
    var hint by remember { mutableStateOf("") }

    LaunchedEffect(tick) {
        val body = withContext(Dispatchers.IO) { NewsNet.get(InspireKit.wenanUrl()).getOrNull() }
        val parsed = body?.let(InspireKit::parseNotes).orEmpty()
        if (parsed.isNotEmpty()) {
            notes = parsed
            hint = ""
        } else {
            notes = InspireKit.FALLBACK_NOTES
            hint = "当前展示离线文案"
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("流光笺") }, actions = { TextButton(onClick = { tick++ }) { Text(InspireKit.REFRESH) } })
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(12.dp)) {
            if (hint.isNotEmpty()) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            notes.forEach { note ->
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(note.title, style = MaterialTheme.typography.labelLarge)
                        if (note.image != null) {
                            RemoteThumb(note.image, Modifier.fillMaxWidth().padding(top = 8.dp))
                        }
                        Text(note.body, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                writeClipboardText(context, note.body)
                                toast(context, InspireKit.COPIED)
                            }) { Text(InspireKit.COPY) }
                        }
                    }
                }
            }
        }
    }
}

/** 故事骰子 —— `dx5.j`：离线随机五要素 + 锁定重抽。 */
@Composable
fun StoryDiceScreen() {
    val context = LocalContext.current
    var values by remember { mutableStateOf(InspireKit.STORY_DICE.map { it.faces.first() }) }
    var locked by remember { mutableStateOf(emptySet<Int>()) }
    var prompt by remember { mutableStateOf("") }

    Scaffold(topBar = { TopAppBar(title = { Text("故事骰子") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp)) {
            InspireKit.STORY_DICE.forEachIndexed { index, slot ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(slot.label, style = MaterialTheme.typography.labelMedium)
                            Text(values[index], style = MaterialTheme.typography.titleMedium)
                        }
                        FilterChip(
                            selected = index in locked,
                            onClick = { locked = if (index in locked) locked - index else locked + index },
                            label = { Text("锁定") },
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        values = InspireKit.STORY_DICE.mapIndexed { i, slot ->
                            if (i in locked) values[i] else InspireKit.rollSlot(slot, Random.Default)
                        }
                        prompt = ""
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("掷骰子") }
                OutlinedButton(
                    onClick = {
                        locked = emptySet()
                        values = InspireKit.STORY_DICE.map { InspireKit.rollSlot(it, Random.Default) }
                        prompt = ""
                    },
                ) { Text("全部重来") }
            }
            if (prompt.isNotEmpty()) {
                Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(prompt, style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                writeClipboardText(context, prompt)
                                toast(context, InspireKit.COPIED)
                            }) { Text(InspireKit.COPY) }
                        }
                    }
                }
            }
            Button(
                onClick = { prompt = InspireKit.storyPrompt(values) },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) { Text("生成创作提示") }
        }
    }
}

/** 梗名生成器 —— `fq5.b`：随机梗名，可复制分享。 */
@Composable
fun MemeNameScreen() {
    val context = LocalContext.current
    var name by remember { mutableStateOf(InspireKit.memeName()) }

    Scaffold(topBar = { TopAppBar(title = { Text("梗名生成器") }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(20.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    name,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(vertical = 36.dp, horizontal = 16.dp),
                )
            }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { name = InspireKit.memeName() }) { Text("换一个") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, name)
                    toast(context, InspireKit.COPIED)
                }) { Text(InspireKit.COPY) }
            }
        }
    }
}

/** 随机超能力 —— `ey5.l`：PearAPI superpower。 */
@Composable
fun SuperpowerScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf(InspireKit.FALLBACK_POWERS.random()) }

    LaunchedEffect(tick) {
        val body = runCatching {
            withContext(Dispatchers.IO) { NewsNet.get(InspireKit.SUPERPOWER_URL, readTimeoutMs = 4_000).getOrNull() }
        }.getOrNull()
        val remote = body?.let(InspireKit::extractText)
        if (remote != null) text = remote else text = InspireKit.FALLBACK_POWERS.random()
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("随机超能力") }, actions = { TextButton(onClick = { tick++ }) { Text("再来一个") } })
    }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(24.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("你抽到的超能力是", style = MaterialTheme.typography.labelLarge)
            Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 24.dp))
            Button(onClick = { tick++ }) { Text("再来一个") }
            TextButton(onClick = {
                writeClipboardText(context, text)
                toast(context, InspireKit.COPIED)
            }) { Text(InspireKit.COPY) }
        }
    }
}

/** 诗词一言 —— `sv5.l`：今日诗词 `v1.jinrishici.com/rensheng.txt`。 */
@Composable
fun PoetryScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var lines by remember { mutableStateOf<List<String>>(listOf("人生若只如初见，何事秋风悲画扇。")) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(tick) {
        failed = false
        lines = listOf("人生若只如初见，何事秋风悲画扇。")
        val body = runCatching {
            withContext(Dispatchers.IO) { NewsNet.get(InspireKit.POETRY_URL, readTimeoutMs = 4_000).getOrNull() }
        }.getOrNull()
        val parsed = body?.let(InspireKit::parsePoetry).orEmpty()
        if (parsed.isNotEmpty()) lines = parsed
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("诗词一言") }, actions = { TextButton(onClick = { tick++ }) { Text("换一首") } })
    }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(24.dp), verticalArrangement = Arrangement.Center) {
            if (failed) Text(InspireKit.FAIL, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            lines.forEach { line ->
                Text(line, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 6.dp))
            }
            Row(Modifier.padding(top = 16.dp)) {
                Button(onClick = { tick++ }) { Text("换一首") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, lines.joinToString("\n"))
                    toast(context, InspireKit.COPIED)
                }, modifier = Modifier.padding(start = 10.dp)) { Text(InspireKit.COPY) }
            }
        }
    }
}

/** 随机一言 —— `ndd.l`：PearAPI hitokoto。 */
@Composable
fun HitokotoScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf(InspireKit.FALLBACK_HITOKOTO.random()) }

    LaunchedEffect(tick) {
        // 首屏直接给内置句子，PearAPI 响应慢时不影响使用；成功后再异步替换
        val body = runCatching {
            withContext(Dispatchers.IO) { NewsNet.get(InspireKit.HITOKOTO_URL, readTimeoutMs = 4_000).getOrNull() }
        }.getOrNull()
        val remote = body?.let(InspireKit::extractText)
        if (remote != null) text = remote else text = InspireKit.FALLBACK_HITOKOTO.random()
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("随机一言") }, actions = { TextButton(onClick = { tick++ }) { Text("再来一条") } })
    }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(24.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text, style = MaterialTheme.typography.titleLarge)
            Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { tick++ }) { Text("再来一条") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, text)
                    toast(context, InspireKit.COPIED)
                }) { Text(InspireKit.COPY) }
            }
        }
    }
}

/** 中文胡言乱语 —— 目录 `ChineseGibberish`：离线随机拼字。 */
@Composable
fun ChineseGibberishScreen() {
    val context = LocalContext.current
    var length by remember { mutableStateOf(60f) }
    var text by remember { mutableStateOf(InspireKit.gibberish(60)) }

    Scaffold(topBar = { TopAppBar(title = { Text("中文胡言乱语") }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(20.dp)) {
            Text("长度 ${length.toInt()} 字", style = MaterialTheme.typography.labelLarge)
            Slider(value = length, onValueChange = { length = it }, valueRange = 10f..200f)
            Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { text = InspireKit.gibberish(length.toInt()) }) { Text("生成") }
                OutlinedButton(onClick = {
                    writeClipboardText(context, text)
                    toast(context, InspireKit.COPIED)
                }) { Text(InspireKit.COPY) }
            }
        }
    }
}
