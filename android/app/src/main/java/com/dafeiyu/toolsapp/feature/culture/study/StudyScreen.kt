package com.dafeiyu.toolsapp.feature.culture.study

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.platform.web.WebViewBody
import com.dafeiyu.toolsapp.ui.shell.AppCard
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.FishColors
import com.dafeiyu.toolsapp.ui.shell.SettingsGroup
import com.dafeiyu.toolsapp.ui.shell.SettingsGroupTitle
import com.dafeiyu.toolsapp.ui.shell.SettingsPage
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Todo(val text: String, val done: Boolean)

private fun todayKey(offsetDays: Int = 0): String {
    val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
    return fmt.format(Date(System.currentTimeMillis() + offsetDays * 86_400_000L))
}

/** 距今天 offset 天的星期。 */
private fun weekLabel(offset: Int): String {
    val cal = java.util.Calendar.getInstance().apply {
        add(java.util.Calendar.DAY_OF_YEAR, -offset)
    }
    val idx = cal.get(java.util.Calendar.DAY_OF_WEEK)
    return "周" + "日一二三四五六"[idx - 1]
}

private fun fmtClock(seconds: Int): String =
    "%02d:%02d".format(seconds / 60, seconds % 60)

@Composable
fun StudyScreen(onBack: () -> Unit, section: String = "all") {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(StudyKit.PREFS, 0) }

    // 学习资源点击后应用内内嵌打开（不跳默认浏览器）
    var openRes by remember { mutableStateOf<StudyKit.Res?>(null) }

    var subject by remember { mutableStateOf(prefs.getString(StudyKit.KEY_SUBJECT, "自习") ?: "自习") }
    var seconds by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var todayMin by remember { mutableIntStateOf(prefs.getInt("focus_${todayKey()}", 0)) }

    var todoText by remember { mutableStateOf("") }
    var todos by remember { mutableStateOf(loadTodos(prefs.getString(StudyKit.KEY_TODO, "") ?: "")) }
    var showAllFormulas by remember { mutableStateOf(false) }
    var resourceTag by remember { mutableStateOf("全部") }

    fun persistTodos(list: List<Todo>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().apply { put("t", it.text); put("d", it.done) }) }
        prefs.edit().putString(StudyKit.KEY_TODO, arr.toString()).apply()
    }

    fun addFocus(minutes: Int) {
        if (minutes <= 0) return
        val key = "focus_${todayKey()}"
        val next = prefs.getInt(key, 0) + minutes
        prefs.edit().putInt(key, next).apply()
        todayMin = next
    }

    LaunchedEffect(running) {
        while (running) {
            delay(1_000)
            seconds += 1
        }
    }

    val week = (6 downTo 0).map { offset ->
        offset to prefs.getInt("focus_${todayKey(-offset)}", 0)
    }
    val weekMax = (week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30)
    val weekTotal = week.sumOf { it.second }

    val (title, subtitle) = when (section) {
        "focus" -> "专注时刻" to "正计时 · 番茄倒计时 · 近 7 天记录"
        "todo" -> "作业待办" to "点击圆圈完成，长按删除"
        "formula" -> "公式速查" to "高等数学常用公式 · 26 条 · 内置无需联网"
        "resources" -> "学习资源" to "${StudyKit.RESOURCES.size} 个免登录入口 · 应用内打开"
        else -> StudyKit.TITLE to "专注计时 · 待办 · 公式速查 · 免登录学习资源"
    }

    val openedRes = openRes
    if (openedRes != null) {
        WebViewBody(title = openedRes.name, url = openedRes.url, onBack = { openRes = null })
        return
    }

    SettingsPage(
        title = title,
        subtitle = subtitle,
        onBack = onBack,
    ) {
        // ---------------------------------------------------------- 概览 / 专注
        if (section == "all" || section == "focus") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("今日专注", "${todayMin} 分", FishColors.Blue, Modifier.weight(1f))
            StatCard("待办未完成", "${todos.count { !it.done }} 项", FishColors.Orange, Modifier.weight(1f))
            StatCard("近 7 天", "${weekTotal} 分", FishColors.Green, Modifier.weight(1f))
        }

        // ---------------------------------------------------------- 专注计时
        SettingsGroupTitle("专注计时")
        SettingsGroup {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = FishColors.Blue, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(fmtClock(seconds), fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (running) "计时中" else if (seconds > 0) "已暂停" else "准备开始",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudyKit.SUBJECTS.forEach { s ->
                        val active = s == subject
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                subject = s
                                prefs.edit().putString(StudyKit.KEY_SUBJECT, s).apply()
                                Feedback.tap(context)
                            },
                        ) {
                            Text(
                                s,
                                fontSize = 12.sp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = if (running) Color(0xFFFDEBE7) else FishColors.Blue,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).clickable {
                            Feedback.tap(context)
                            running = !running
                        },
                    ) {
                        Row(
                            Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (running) Color(0xFFE4695E) else Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (running) "暂停" else if (seconds > 0) "继续" else "开始专注",
                                color = if (running) Color(0xFFE4695E) else Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).clickable {
                            if (seconds > 0) {
                                running = false
                                addFocus(if (seconds < 60) 1 else seconds / 60)
                                seconds = 0
                                Feedback.done(context)
                            }
                        },
                    ) {
                        Row(
                            Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("结束并记入", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "记为「$subject」· 结束后按分钟累加到今天",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 近 7 天柱状
        SettingsGroupTitle("近 7 天专注")
        if (weekTotal == 0) {
            Text(
                "还没开始记录，专注结束后这里会长出柱子",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }
        SettingsGroup {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                week.forEach { (offset, minutes) ->
                    val ratio = if (minutes <= 0) 0f else (minutes.toFloat() / weekMax).coerceIn(0.08f, 1f)
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            if (minutes > 0) "$minutes" else "",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(78.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(ratio)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        when {
                                            minutes <= 0 -> Color.Transparent
                                            offset == 0 -> FishColors.Blue
                                            else -> FishColors.Blue.copy(alpha = 0.42f)
                                        },
                                    ),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (offset == 0) "今天" else weekLabel(offset),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        }

        // ---------------------------------------------------------- 待办
        if (section == "all" || section == "todo") {
        SettingsGroupTitle("待办")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = todoText,
                onValueChange = { todoText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("加一条今天要做的事", fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (todoText.isNotBlank()) {
                        val next = todos + Todo(todoText.trim(), false)
                        todos = next
                        persistTodos(next)
                        todoText = ""
                        Feedback.done(context)
                    }
                }),
            )
            IconButton(onClick = {
                if (todoText.isNotBlank()) {
                    val next = todos + Todo(todoText.trim(), false)
                    todos = next
                    persistTodos(next)
                    todoText = ""
                    Feedback.done(context)
                }
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "添加")
            }
        }
        if (todos.isEmpty()) {
            Text(
                "还没有待办，先把今天最想完成的一件写下来。",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        } else {
            SettingsGroup {
                todos.forEachIndexed { i, item ->
                    Row(
                        Modifier.fillMaxWidth().padding(start = 6.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = item.done,
                            onCheckedChange = { checked ->
                                val next = todos.toMutableList().also { it[i] = item.copy(done = checked) }
                                todos = next
                                persistTodos(next)
                                Feedback.toggle(context, checked)
                            },
                        )
                        Text(
                            item.text,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = {
                            val next = todos.toMutableList().also { it.removeAt(i) }
                            todos = next
                            persistTodos(next)
                            Feedback.tap(context)
                        }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "删除",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "已完成 ${todos.count { it.done }} / ${todos.size}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        val next = todos.filter { !it.done }
                        todos = next
                        persistTodos(next)
                        Feedback.tap(context)
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("清除已完成", fontSize = 12.sp)
                    }
                }
            }
        }
        }

        // ---------------------------------------------------------- 公式
        if (section == "all" || section == "formula") {
        SettingsGroupTitle("公式速查")
        SettingsGroup {
            val shown = if (showAllFormulas) StudyKit.FORMULAS else StudyKit.FORMULAS.take(8)
            shown.forEachIndexed { i, f ->
                if (i > 0) {
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    )
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(f.title, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        f.body,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().clickable { showAllFormulas = !showAllFormulas }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    if (showAllFormulas) "收起" else "展开全部 ${StudyKit.FORMULAS.size} 条",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        }

        // ---------------------------------------------------------- 资源
        if (section == "all" || section == "resources") {
        SettingsGroupTitle("免登录学习资源")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tags = listOf("全部") + StudyKit.RESOURCES.map { it.tag }.distinct()
            tags.forEach { tag ->
                val active = tag == resourceTag
                Surface(
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.clickable {
                        resourceTag = tag
                        Feedback.tap(context)
                    },
                ) {
                    Text(
                        tag,
                        fontSize = 12.sp,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        StudyKit.RESOURCES.filter { resourceTag == "全部" || it.tag == resourceTag }.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { res ->
                    AppCard(
                        modifier = Modifier.weight(1f).clickable {
                            Feedback.tap(context)
                            openRes = res
                        },
                        corner = 14.dp,
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(6.dp).clip(CircleShape).background(FishColors.Blue),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    res.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                res.desc,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "专注记录与待办只存在本机；资源都是公开可访问的站点，链接失效时可在「设置 · 帮助中心」反馈。",
            fontSize = 11.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier, corner = 16.dp) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 10.dp)) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun loadTodos(raw: String): List<Todo> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Todo(o.optString("t"), o.optBoolean("d"))
        }
    }.getOrDefault(emptyList())
}
