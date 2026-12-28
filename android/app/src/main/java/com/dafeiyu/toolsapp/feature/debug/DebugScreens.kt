package com.dafeiyu.toolsapp.feature.debug

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentLibraryScreen() {
    var checked by remember { mutableStateOf(true) }
    var switched by remember { mutableStateOf(false) }
    var slider by remember { mutableFloatStateOf(0.4f) }
    Scaffold(topBar = { TopAppBar(title = { Text(DebugKit.COMPONENT_TITLE) }) }) { inner ->
        LazyColumn(Modifier.padding(inner).fillMaxSize()) {
            item {
                Card(Modifier.fillMaxWidth().padding(12.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Buttons", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {}) { Text("Filled") }
                            OutlinedButton(onClick = {}) { Text("Outlined") }
                            TextButton(onClick = {}) { Text("Text") }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth().padding(12.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Selection", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { checked = it })
                            Text("Checkbox")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = switched, onCheckedChange = { switched = it })
                            Text("Switch")
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth().padding(12.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Slider(value = slider, onValueChange = { slider = it })
                        LinearProgressIndicator(progress = { slider }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth().padding(12.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Chips", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(Modifier.padding(top = 8.dp)) {
                            FilterChip(selected = true, onClick = {}, label = { Text("Selected") })
                            FilterChip(selected = false, onClick = {}, label = { Text("Normal") }, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarouselDemoScreen() {
    val slides = listOf("第 1 张", "第 2 张", "第 3 张", "第 4 张")
    var interval by remember { mutableIntStateOf(DebugKit.CAROUSEL_INTERVALS.first()) }
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(interval) {
        while (true) {
            delay(interval * 1000L)
            index = (index + 1) % slides.size
        }
    }
    Scaffold(topBar = { TopAppBar(title = { Text(DebugKit.CAROUSEL_TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                DebugKit.CAROUSEL_INTERVALS.forEach { seconds ->
                    FilterChip(
                        selected = interval == seconds,
                        onClick = { interval = seconds },
                        label = { Text(DebugKit.intervalLabel(seconds)) },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }
            LazyRow(
                Modifier.fillMaxWidth().padding(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(slides) { slide ->
                    Card(Modifier.width(260.dp).height(150.dp)) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(slide, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            Text(
                "自动轮播间隔 ${DebugKit.intervalLabel(interval)} · 当前第 ${index + 1} 张",
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoTestScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text(DebugKit.VIDEO_TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize().padding(16.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("视频解码测试", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "演示页需要本地视频样本与解码回调，当前仅保留测试入口说明。",
                        Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {}) { Text("播放样本") }
                OutlinedButton(onClick = {}) { Text("暂停") }
            }
            Text("状态：待选择视频", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerticalTabTestScreen() {
    val tabs = listOf("基础", "布局", "动效", "导出")
    var selected by remember { mutableIntStateOf(0) }
    Scaffold(topBar = { TopAppBar(title = { Text(DebugKit.VERTICAL_TAB_TITLE) }) }) { inner ->
        Row(Modifier.padding(inner).fillMaxSize()) {
            Column(Modifier.width(120.dp)) {
                tabs.forEachIndexed { i, name ->
                    Tab(
                        selected = selected == i,
                        onClick = { selected = i },
                        text = { Text(name) },
                    )
                }
            }
            Column(Modifier.weight(1f).padding(16.dp)) {
                Text(tabs[selected], style = MaterialTheme.typography.headlineSmall)
                Text(
                    "纵列选项卡内容区：${tabs[selected]}",
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnapScaffoldDemoScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text(DebugKit.SNAP_TITLE) }) }) { inner ->
        LazyColumn(Modifier.padding(inner).fillMaxSize()) {
            items((1..30).toList()) { i ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("列表项 $i", style = MaterialTheme.typography.titleSmall)
                    Text("折叠顶栏演示 · 滚动查看占位内容", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LottiePickerScreen() {
    var state by remember { mutableStateOf(DebugKit.STATES.first()) }
    Scaffold(topBar = { TopAppBar(title = { Text(DebugKit.LOTTIE_TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                DebugKit.STATES.forEach { name ->
                    FilterChip(
                        selected = state == name,
                        onClick = { state = name },
                        label = { Text(name) },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when (state) {
                    "加载" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(Modifier.size(32.dp))
                        Text("加载中…", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.labelMedium)
                    }
                    "空态" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("暂无数据", style = MaterialTheme.typography.titleMedium)
                        Text("调整筛选条件后再试试", style = MaterialTheme.typography.bodySmall)
                    }
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("加载失败", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = {}, modifier = Modifier.padding(top = 8.dp)) { Text("重试") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconExportScreen() {
    var filter by remember { mutableStateOf("全部") }
    val shown = remember(filter) {
        if (filter == "全部") DebugKit.ICON_NAMES else DebugKit.ICON_NAMES.filter { it.contains(filter, true) }
    }
    Scaffold(topBar = { TopAppBar(title = { Text(DebugKit.ICON_TITLE) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                listOf("全部", "Filled", "Outlined").forEach { name ->
                    FilterChip(
                        selected = filter == name,
                        onClick = { filter = name },
                        label = { Text(name) },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
            ) {
                items(shown) { name ->
                    Card(Modifier.padding(4.dp)) {
                        Column(Modifier.padding(10.dp)) {
                            Text("★", style = MaterialTheme.typography.headlineSmall)
                            Text(name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
