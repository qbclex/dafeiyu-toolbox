package com.dafeiyu.toolsapp.feature.culture.novel

import android.app.Activity
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.dafeiyu.toolsapp.ui.shell.Feedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 与 v101 NovelReaderActivity 一一对应的 7 套配色。 */
private data class ReaderTheme(
    val name: String,
    val bg: Color,
    val fg: Color,
    val titleFg: Color,
    val statusFg: Color,
    val dark: Boolean,
)

private val READER_THEMES = listOf(
    ReaderTheme("米白", Color(0xFFF6F6F6), Color(0xFF000000), Color(0xFF4A3B28), Color(0xFF949494), false),
    ReaderTheme("米黄", Color(0xFFEFE0BC), Color(0xFF3A2F18), Color(0xFF5A4A28), Color(0xFF8A806F), false),
    ReaderTheme("淡绿", Color(0xFFD8E8C8), Color(0xFF1F2E18), Color(0xFF2A3D28), Color(0xFF6E7A62), false),
    ReaderTheme("墨海青", Color(0xFFEDF3FA), Color(0xFF1A2438), Color(0xFF2B5CE6), Color(0xFF6B7A90), false),
    ReaderTheme("纯黑", Color(0xFF262626), Color(0xFF8C8C8C), Color(0xFF8A8A8A), Color(0xFF8C8C8C), true),
    ReaderTheme("深棕", Color(0xFF302B26), Color(0xFF9A938B), Color(0xFFA8A199), Color(0xFF9A938B), true),
    ReaderTheme("深绿", Color(0xFF2E3A2E), Color(0xFFA8BFA8), Color(0xFF7F9E7F), Color(0xFFA8BFA8), true),
)

private val READER_BACKGROUNDS = listOf("无纹理", "水墨远山", "青竹", "宣纸", "淡云", "竹影", "夜色")

private val TURN_NAMES = listOf("仿真", "覆盖", "平移", "上下", "无动画")

/** 字体名称，与 FontManager.FONTS 一一对应；字体文件改为按需从本站下载。 */
private val FONT_NAMES = listOf(
    "系统默认", "思源宋体", "思源黑体", "霞鹜文楷", "站酷快乐体", "站酷黄油体",
    "站酷小薇体", "马善政楷书", "柳建毛草", "志莽行书", "龙藏体",
)

@Composable
private fun readerFont(index: Int): FontFamily {
    val context = LocalContext.current
    return remember(index) {
        if (index == 0) FontFamily.Default
        else {
            val entry = FontManager.FONTS.firstOrNull { it.index == index }
            val file = entry?.let { FontManager.localFile(context, it) }
            if (file != null && file.exists() && file.length() > 0) {
                runCatching { FontFamily(Font(file = file)) }.getOrDefault(FontFamily.Default)
            } else FontFamily.Default
        }
    }
}

/** 供 Legado 引擎位图渲染使用的 Typeface（与 readerFont 同源，从下载文件加载）。 */
private fun readerTypeface(context: android.content.Context, index: Int): android.graphics.Typeface? {
    if (index == 0) return null
    val entry = FontManager.FONTS.firstOrNull { it.index == index } ?: return null
    val file = FontManager.localFile(context, entry)
    if (!file.exists() || file.length() == 0L) return null
    return runCatching { android.graphics.Typeface.createFromFile(file) }.getOrNull()
}

private fun applyBrightness(context: android.content.Context, value: Float) {
    (context as? Activity)?.let { activity ->
        runCatching {
            val lp = activity.window.attributes
            lp.screenBrightness = value
            activity.window.attributes = lp
        }
    }
}

/**
 * v101 风格阅读器：常驻书名/页码状态条，点中间呼出书架/下载/章节拖动/目录/听书/日间/设置，
 * 设置面板含亮度、字号、字体、颜色、背景、翻页、间距、自动阅读。
 */
@Composable
fun NovelReaderScreen(
    hit: NovelKit.Hit,
    chapters: List<NovelKit.Chapter>,
    startIndex: Int,
    onBack: () -> Unit,
    search: NovelKit.SearchResult? = null,
    onSwitchSource: (NovelKit.Hit) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()

    if (chapters.isEmpty()) {
        Box(Modifier.fillMaxSize().background(Color(0xFFF6F6F6)), contentAlignment = Alignment.Center) {
            Text("章节还没加载好", color = Color(0xFF949494), fontSize = 13.sp)
        }
        return
    }

    var index by remember { mutableIntStateOf(startIndex.coerceIn(0, chapters.lastIndex)) }
    var text by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }

    var menu by remember { mutableStateOf(false) }
    var showCatalog by remember { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showFontPicker by remember { mutableStateOf(false) }
    var fontDownloading by remember { mutableIntStateOf(-1) }
    var fontTick by remember { mutableIntStateOf(0) }
    var fontToast by remember { mutableStateOf("") }
    var showSpacing by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var autoRead by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var onShelf by remember { mutableStateOf(NovelStore.isOnShelf(context, hit.url)) }
    var downloading by remember { mutableStateOf(false) }

    var fontSize by remember { mutableIntStateOf(NovelStore.fontSize(context)) }
    var lineSpacing by remember { mutableFloatStateOf(NovelStore.lineSpacing(context)) }
    var paraSpacing by remember { mutableFloatStateOf(NovelStore.paraSpacing(context)) }
    var themeIndex by remember { mutableIntStateOf(NovelStore.paper(context)) }
    var bgIndex by remember { mutableIntStateOf(NovelStore.backgroundIndex(context)) }
    var fontIndex by remember { mutableIntStateOf(NovelStore.fontIndex(context)) }
    var turnMode by remember { mutableIntStateOf(NovelStore.turnMode(context)) }
    var eyeCare by remember { mutableStateOf(NovelStore.eyeCare(context)) }
    var brightness by remember { mutableFloatStateOf(NovelStore.brightness(context)) }
    var oneHand by remember { mutableStateOf(NovelStore.oneHand(context)) }
    var showProgress by remember { mutableStateOf(NovelStore.showProgress(context)) }

    // legado 阅读页顶部「书源」按钮：同一本书的来源列表，点选即换源重进
    val variants = remember(search, hit) {
        ((search?.outcomes.orEmpty().flatMap { it.hits }) + search?.hits.orEmpty())
            .filter { NovelKit.sameBook(it, hit) && (it.url != hit.url || it.sourceKey != hit.sourceKey) }
            .distinctBy { it.sourceKey + it.url }
            .take(40)
    }

    val theme = READER_THEMES.getOrElse(themeIndex) { READER_THEMES[0] }
    val family = readerFont(fontIndex)
    val textStyle = TextStyle(
        color = theme.fg,
        fontSize = fontSize.sp,
        lineHeight = (fontSize * lineSpacing).sp,
        fontFamily = family,
        textIndent = TextIndent(firstLine = (fontSize * 2).sp),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        ),
    )
    val titleStyle = TextStyle(
        color = theme.titleFg,
        fontSize = (fontSize * 1.75f).sp,
        lineHeight = (fontSize * 2.25f).sp,
        fontFamily = family,
        fontWeight = FontWeight.Bold,
    )

    LaunchedEffect(brightness) {
        applyBrightness(context, brightness)
        NovelStore.setBrightness(context, brightness)
    }

    var restoredIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(index, retry) {
        loading = true
        failed = false
        val savedPage = runCatching {
            (NovelStore.shelf(context) + NovelStore.history(context))
                .firstOrNull { it.url == hit.url && it.chapterIndex == index }?.page ?: 0
        }.getOrDefault(0)
        val loaded = withContext(Dispatchers.IO) { NovelKit.content(context, hit, chapters[index]) }
        if (loaded.isBlank()) failed = true else text = loaded
        loading = false
        restoredIndex = -1
        NovelStore.markRead(
            context,
            NovelStore.Saved(
                hit.title, hit.author, hit.source, hit.url, hit.cover,
                index, chapters[index].title, System.currentTimeMillis(), savedPage,
                sourceKey = hit.sourceKey,
            ),
        )
        // Legado 式相邻章节预取：翻章时正文已在缓存，不等网络
        scope.launch(Dispatchers.IO) { NovelKit.prefetch(context, hit, chapters, index) }
    }

    var pages by remember { mutableStateOf(listOf("")) }
    var pageNow by remember { mutableIntStateOf(0) }
    val paraGap = if (paraSpacing >= 1.2f) "\n\n\n" else if (paraSpacing >= 0.5f) "\n\n" else "\n"

    fun goChapter(delta: Int) {
        val next = index + delta
        if (next in chapters.indices) {
            index = next
            Feedback.tap(context)
        }
    }

    // 回到本章上次读到的页；排版变化导致页数变化时做边界收敛
    LaunchedEffect(index, pages.size) {
        if (pages.size <= 1) {
            pageNow = 0
            restoredIndex = index
            return@LaunchedEffect
        }
        if (restoredIndex != index) {
            val target = runCatching {
                (NovelStore.shelf(context) + NovelStore.history(context))
                    .firstOrNull { it.url == hit.url && it.chapterIndex == index }?.page ?: 0
            }.getOrDefault(0).coerceIn(0, pages.lastIndex)
            pageNow = target
            restoredIndex = index
        }
    }

    // 每翻一页记住位置，重进 App 继续读
    LaunchedEffect(pageNow) {
        if (pages.size > 1 && restoredIndex == index) {
            NovelStore.markRead(
                context,
                NovelStore.Saved(
                    hit.title, hit.author, hit.source, hit.url, hit.cover,
                    index, chapters[index].title, System.currentTimeMillis(), pageNow,
                    sourceKey = hit.sourceKey,
                ),
            )
        }
    }

    LaunchedEffect(autoRead, index, pages.size) {
        while (autoRead) {
            delay(3_200L)
            if (pageNow < pages.lastIndex) {
                pageNow += 1
            } else if (index < chapters.lastIndex) {
                index += 1
            } else autoRead = false
        }
    }

    val tts = remember { arrayOfNulls<TextToSpeech>(1) }
    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { }
        tts[0] = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    fun speakCurrent() {
        val engine = tts[0] ?: return
        engine.language = Locale.CHINA
        engine.stop()
        engine.speak(pages.getOrElse(pageNow) { "" }, TextToSpeech.QUEUE_FLUSH, null, "novel-${index}")
    }

    fun toggleShelf() {
        if (onShelf) NovelStore.removeShelf(context, hit.url)
        else NovelStore.addShelf(
            context,
            NovelStore.Saved(
                hit.title, hit.author, hit.source, hit.url, hit.cover,
                sourceKey = hit.sourceKey,
            ),
        )
        onShelf = !onShelf
        Feedback.done(context)
    }

    fun downloadBook() {
        if (downloading) return
        downloading = true
        scope.launch(Dispatchers.IO) {
            runCatching {
                val sb = StringBuilder()
                chapters.forEach { ch ->
                    sb.append(ch.title).append('\n')
                        .append(NovelKit.content(context, hit, ch))
                        .append("\n\n")
                }
                val dir = File(context.filesDir, "novel")
                dir.mkdirs()
                val file = File(dir, "${hit.title}.txt")
                file.writeText(sb.toString())
                NovelStore.putDownload(
                    context,
                    NovelStore.Download(hit.title, hit.source, hit.url, file.absolutePath, chapters.size, chapters.size),
                )
            }
            withContext(Dispatchers.Main) {
                downloading = false
                Feedback.done(context)
            }
        }
    }

    BackHandler {
        when {
            showMore -> showMore = false
            showFontPicker -> showFontPicker = false
            showSpacing -> showSpacing = false
            showSettings -> showSettings = false
            showCatalog -> showCatalog = false
            showSourceSheet -> showSourceSheet = false
            menu -> menu = false
            else -> onBack()
        }
    }

    val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    BoxWithConstraints(Modifier.fillMaxSize().background(theme.bg)) {
        val padH = 22.dp
        val padTop = 96.dp
        val padBottom = 58.dp
        val boxW = maxWidth
        val boxH = maxHeight
        val titleReserve = with(density) { (fontSize * 3.4f).sp.toPx() }.toInt()

        ReaderBackground(bgIndex, theme)

        LaunchedEffect(text, boxW, boxH, fontSize, lineSpacing, paraSpacing, fontIndex, titleReserve) {
            val w = with(density) { (boxW - padH * 2).toPx() }.toInt()
            val h = with(density) { (boxH - padTop - padBottom).toPx() }.toInt()
            if (w <= 0 || h <= 0) return@LaunchedEffect
            val body = text.split("\n").filter { it.isNotBlank() }.joinToString(paraGap)
            // 用移植自 legado 的中文排版器分页（标点避头尾 + 首行缩进），
            // 页字符串已按 \n 断好行，渲染层直接按行绘制，不再二次 wrap。
            val paint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textSize = with(density) { fontSize.sp.toPx() }
                readerTypeface(context, fontIndex)?.let { setTypeface(it) }
            }
            val lineH = with(density) { (fontSize * lineSpacing).sp.toPx() }
            val firstH = (h - titleReserve).coerceAtLeast(h / 3).toFloat()
            pages = com.dafeiyu.toolsapp.feature.culture.novel.legado.ChineseTypesetter.paginateWithHeight(
                body = body,
                paint = paint,
                width = w.toFloat(),
                pageHeight = h.toFloat(),
                firstPageHeight = firstH,
                lineHeight = lineH,
            )
        }

        Box(
            Modifier
                .fillMaxSize()
                .padding(start = padH, end = padH, top = padTop, bottom = padBottom),
        ) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = theme.fg.copy(alpha = 0.35f),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                }

                failed -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(NovelKit.LOAD_FAIL, color = theme.fg.copy(alpha = 0.7f), fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "点这里重试",
                        color = theme.fg,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, theme.fg.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable { retry++ }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                else -> {
                    // 采用 Legado 原版翻页引擎：0 仿真 / 1 覆盖 / 2 平移 / 3 滚动 / 4 无动画
                    val engineMode = listOf(2, 0, 1, 3, 4).getOrElse(turnMode) { 2 }
                    val rightZone = if (oneHand) 0.86f else 0.76f
                    com.dafeiyu.toolsapp.feature.culture.novel.legado.LegadoReaderBridge(
                        modifier = Modifier.fillMaxSize(),
                        pages = pages,
                        currentPage = pageNow,
                        flipMode = engineMode,
                        chapterTitle = chapters[index].title,
                        textSizeSp = fontSize.toFloat(),
                        lineSpacing = lineSpacing,
                        textColor = android.graphics.Color.rgb(
                            (theme.fg.red * 255).toInt(),
                            (theme.fg.green * 255).toInt(),
                            (theme.fg.blue * 255).toInt(),
                        ),
                        bgColor = android.graphics.Color.rgb(
                            (theme.bg.red * 255).toInt(),
                            (theme.bg.green * 255).toInt(),
                            (theme.bg.blue * 255).toInt(),
                        ),
                        titleColor = android.graphics.Color.rgb(
                            (theme.titleFg.red * 255).toInt(),
                            (theme.titleFg.green * 255).toInt(),
                            (theme.titleFg.blue * 255).toInt(),
                        ),
                        typeface = readerTypeface(context, fontIndex),
                        hasPrevChapter = index > 0,
                        hasNextChapter = index < chapters.lastIndex,
                        onPageChanged = { pageNow = it },
                        onChapterChanged = { goChapter(it) },
                        onTapMenu = {
                            menu = !menu
                            if (!menu) { showSettings = false; showCatalog = false }
                        },
                        onBoundary = { _ -> Feedback.tap(context) },
                    )
                }
            }
        }

        if (eyeCare) {
            Box(Modifier.fillMaxSize().background(Color(0x22D9A441)))
        }

        // 常驻书名（不占菜单）
        Row(
            Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 20.dp, top = 10.dp)
                .clickable { menu = !menu },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("‹", color = theme.titleFg.copy(alpha = 0.55f), fontSize = 20.sp)
            Spacer(Modifier.width(4.dp))
            Text(
                hit.title,
                color = theme.titleFg.copy(alpha = 0.55f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 常驻页码 / 时间
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(theme.bg.copy(alpha = 0.96f))
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showProgress) {
                Text("${pageNow + 1}/${pages.size.coerceAtLeast(1)}", color = theme.statusFg, fontSize = 12.sp)
            } else Spacer(Modifier.width(1.dp))
            Spacer(Modifier.weight(1f))
            if (showProgress) Text(now, color = theme.statusFg, fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
            Canvas(Modifier.size(8.dp)) { drawCircle(Color(0xFF2B5CE6)) }
        }

        if (menu) {
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(theme.bg.copy(alpha = 0.96f))
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = theme.titleFg)
                }
                Text(
                    chapters[index].title,
                    color = theme.titleFg,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(theme.titleFg.copy(alpha = 0.12f))
                        .clickable { if (variants.isNotEmpty()) showSourceSheet = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "书源",
                        color = theme.titleFg,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(Modifier.clickable { toggleShelf() }) {
                    Text(
                        if (onShelf) "已加书架" else "加书架",
                        color = theme.titleFg,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                }
            }

            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(theme.bg.copy(alpha = 0.96f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("上一章", color = theme.statusFg, fontSize = 11.sp, modifier = Modifier.clickable { goChapter(-1) })
                    Slider(
                        value = index.toFloat(),
                        onValueChange = { index = it.toInt().coerceIn(0, chapters.lastIndex) },
                        valueRange = 0f..chapters.lastIndex.coerceAtLeast(1).toFloat(),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    Text("下一章", color = theme.statusFg, fontSize = 11.sp, modifier = Modifier.clickable { goChapter(1) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ReaderBarItem("☰", "目录", theme.titleFg) { showCatalog = true }
                    ReaderBarItem("♪", "听书", theme.titleFg) {
                        speaking = !speaking
                        if (speaking) speakCurrent() else tts[0]?.stop()
                    }
                    ReaderBarItem("☀", if (theme.dark) "夜间" else "日间", theme.titleFg) {
                        val next = (themeIndex + 4) % 7
                        themeIndex = next
                        NovelStore.setPaper(context, next)
                    }
                    ReaderBarItem("⚙", "设置", theme.titleFg) {
                        showSettings = !showSettings
                    }
                }
            }
        }

        if (showSettings) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(theme.bg.copy(alpha = 0.99f))
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                SettingRow("亮度") {
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        valueRange = 0.15f..1f,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "护眼模式 👁",
                        color = if (eyeCare) Color(0xFF6FA84B) else theme.titleFg.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable {
                            eyeCare = !eyeCare
                            NovelStore.setEyeCare(context, eyeCare)
                        },
                    )
                }
                SettingRow("字号") {
                    Text("A-", color = theme.titleFg, fontSize = 15.sp, modifier = Modifier.clickable {
                        fontSize = (fontSize - 1).coerceAtLeast(13)
                        NovelStore.setFontSize(context, fontSize)
                    })
                    Spacer(Modifier.width(14.dp))
                    Text("$fontSize", color = theme.titleFg, fontSize = 14.sp)
                    Spacer(Modifier.width(14.dp))
                    Text("A+", color = theme.titleFg, fontSize = 15.sp, modifier = Modifier.clickable {
                        fontSize = (fontSize + 1).coerceAtMost(38)
                        NovelStore.setFontSize(context, fontSize)
                    })
                    Spacer(Modifier.weight(1f))
                    Text(
                        FONT_NAMES.getOrElse(fontIndex) { FONT_NAMES[0] } + " ›",
                        color = theme.titleFg.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { showFontPicker = true },
                    )
                }
                SettingRow("颜色") {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        READER_THEMES.forEachIndexed { i, t ->
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(t.bg)
                                    .border(
                                        if (i == themeIndex) 2.dp else 1.dp,
                                        if (i == themeIndex) theme.titleFg else theme.titleFg.copy(alpha = 0.25f),
                                        CircleShape,
                                    )
                                    .clickable {
                                        themeIndex = i
                                        NovelStore.setPaper(context, i)
                                    },
                            )
                        }
                    }
                }
                SettingRow("背景") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        READER_BACKGROUNDS.take(6).forEachIndexed { i, name ->
                            Box(
                                Modifier
                                    .size(width = 54.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(theme.bg)
                                    .border(
                                        if (i == bgIndex) 2.dp else 1.dp,
                                        if (i == bgIndex) theme.titleFg else theme.titleFg.copy(alpha = 0.25f),
                                        RoundedCornerShape(6.dp),
                                    )
                                    .clickable {
                                        bgIndex = i
                                        NovelStore.setBackgroundIndex(context, i)
                                    },
                            ) {
                                Text(name.take(2), color = theme.fg.copy(alpha = 0.5f), fontSize = 8.sp)
                            }
                        }
                    }
                }
                SettingRow("翻页") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TURN_NAMES.forEachIndexed { i, name ->
                            val on = turnMode == i
                            Text(
                                name,
                                color = if (on) theme.bg else theme.titleFg,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (on) theme.titleFg.copy(alpha = 0.75f) else theme.titleFg.copy(alpha = 0.1f))
                                    .clickable {
                                        turnMode = i
                                        NovelStore.setTurnMode(context, i)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                SettingRow("其他") {
                    Text(
                        "间距设置",
                        color = theme.titleFg,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(theme.titleFg.copy(alpha = 0.12f))
                            .clickable { showSpacing = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "更多 ›",
                        color = theme.titleFg,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(theme.titleFg.copy(alpha = 0.12f))
                            .clickable { showMore = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.titleFg.copy(alpha = 0.13f))
                        .clickable { autoRead = !autoRead }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (autoRead) "停止自动阅读" else "开启自动阅读 ▷",
                        color = theme.titleFg,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }

    if (showCatalog) {
        Dialog(onDismissRequest = { showCatalog = false }) {
            Surface(color = theme.bg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                CatalogPanel(
                    chapters = chapters,
                    current = index,
                    fg = theme.fg,
                    onClose = { showCatalog = false },
                    onPick = { index = it; showCatalog = false },
                )
            }
        }
    }

    if (showSourceSheet) {
        Dialog(onDismissRequest = { showSourceSheet = false }) {
            Surface(color = theme.bg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    DialogTitle("切换书源（${variants.size}）", theme.fg) { showSourceSheet = false }
                    LazyColumn(Modifier.height(360.dp)) {
                        itemsIndexed(variants) { _, v ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSourceSheet = false
                                        onSwitchSource(v)
                                    }
                                    .padding(vertical = 10.dp),
                            ) {
                                Text(v.source, color = theme.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${v.author.ifBlank { "佚名" }} · ${v.lastChapter.take(30)}",
                                    color = theme.fg.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFontPicker) {
        Dialog(onDismissRequest = { showFontPicker = false }) {
            Surface(color = theme.bg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    DialogTitle("字体", theme.fg) { showFontPicker = false }
                    Text(
                        "字体按需从本站下载，下载后即可使用",
                        color = theme.fg.copy(alpha = 0.6f), fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    if (fontToast.isNotBlank()) {
                        Text(fontToast, color = Color(0xFFC0392B), fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 4.dp))
                    }
                    LazyColumn(Modifier.height(360.dp)) {
                        itemsIndexed(FONT_NAMES) { i, name ->
                            val entry = FontManager.FONTS.firstOrNull { it.index == i }
                            val downloaded = i == 0 || (entry != null && FontManager.isDownloaded(context, entry))
                            val busy = fontDownloading == i
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    name,
                                    color = if (i == fontIndex) Color(0xFF2B5CE6) else theme.fg,
                                    fontFamily = readerFont(i),
                                    fontSize = 16.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (downloaded) Modifier.clickable {
                                                fontIndex = i
                                                NovelStore.setFontIndex(context, i)
                                                showFontPicker = false
                                            } else Modifier
                                        )
                                        .padding(vertical = 12.dp),
                                )
                                if (i > 0 && entry != null) {
                                    if (downloaded) {
                                        Text(
                                            if (i == fontIndex) "使用中" else "使用",
                                            color = if (i == fontIndex) Color(0xFF2B5CE6) else theme.fg.copy(alpha = 0.7f),
                                            fontSize = 12.sp,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(theme.fg.copy(alpha = 0.1f))
                                                .clickable {
                                                    fontIndex = i
                                                    NovelStore.setFontIndex(context, i)
                                                    showFontPicker = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    } else {
                                        Text(
                                            if (busy) "下载中…" else "下载",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (busy) Color(0xFF9AA0A6) else Color(0xFF2B5CE6))
                                                .clickable {
                                                    if (busy) return@clickable
                                                    fontDownloading = i
                                                    fontToast = ""
                                                    scope.launch {
                                                        val r = FontManager.download(context, entry)
                                                        fontDownloading = -1
                                                        fontTick++
                                                        if (r.isSuccess) {
                                                            fontIndex = i
                                                            NovelStore.setFontIndex(context, i)
                                                            fontToast = "已下载，正在使用"
                                                        } else {
                                                            fontToast = "下载失败：${r.exceptionOrNull()?.message ?: "网络异常"}"
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpacing) {
        Dialog(onDismissRequest = { showSpacing = false }) {
            Surface(color = theme.bg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    DialogTitle("间距设置", theme.fg) { showSpacing = false }
                    Text("行距", color = theme.fg, fontSize = 13.sp)
                    Slider(
                        value = lineSpacing,
                        onValueChange = { lineSpacing = it; NovelStore.setLineSpacing(context, it) },
                        valueRange = 1.2f..2.6f,
                    )
                    Text("段间距", color = theme.fg, fontSize = 13.sp)
                    Slider(
                        value = paraSpacing,
                        onValueChange = { paraSpacing = it; NovelStore.setParaSpacing(context, it) },
                        valueRange = 0f..2.2f,
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(theme.fg.copy(alpha = 0.12f))
                            .clickable { downloadBook() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (downloading) "下载中…" else "下载整本小说（txt）", color = theme.fg, fontSize = 13.sp)
                    }
                    Text("保存位置：Download/fish_toolbox/novel", color = theme.fg.copy(alpha = 0.6f), fontSize = 10.sp)
                }
            }
        }
    }

    if (showMore) {
        Dialog(onDismissRequest = { showMore = false }) {
            Surface(color = Color(0xFFF7F1E6), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    DialogTitle("更多设置", Color(0xFF3A342A)) { showMore = false }
                    MoreToggle("单手模式", "右下拇指热区翻页，点两侧翻页", oneHand) {
                        oneHand = it; NovelStore.setOneHand(context, it)
                    }
                    MoreToggle("展示进度、时间和电量", "阅读页底部常驻显示", showProgress) {
                        showProgress = it; NovelStore.setShowProgress(context, it)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderPage(
    page: Int,
    pages: List<String>,
    chapterTitle: String,
    titleStyle: TextStyle,
    textStyle: TextStyle,
    onTap: (androidx.compose.ui.geometry.Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = onTap) }) {
        Column(Modifier.fillMaxSize()) {
            if (page == 0) {
                Text(chapterTitle, style = titleStyle, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(18.dp))
            }
            Text(pages.getOrElse(page) { "" }, style = textStyle, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ReaderBackground(index: Int, theme: ReaderTheme) {
    Canvas(Modifier.fillMaxSize()) {
        when (index) {
            1 -> drawMountains(theme.fg.copy(alpha = 0.06f), theme.fg.copy(alpha = 0.09f))
            2 -> drawBamboo(theme.fg.copy(alpha = 0.05f))
            3 -> drawCircle(
                theme.fg.copy(alpha = 0.035f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.82f, size.height * 0.18f),
            )

            4 -> drawMountains(theme.fg.copy(alpha = 0.025f), theme.fg.copy(alpha = 0.04f))
            5 -> drawBamboo(theme.fg.copy(alpha = 0.035f))
        }
    }
}

private fun DrawScope.drawMountains(c1: Color, c2: Color) {
    val base = size.height
    drawPath(
        Path().apply {
            moveTo(0f, base)
            quadraticBezierTo(size.width * 0.18f, base - 130f, size.width * 0.38f, base - 40f)
            quadraticBezierTo(size.width * 0.58f, base - 180f, size.width * 0.82f, base - 60f)
            quadraticBezierTo(size.width * 0.94f, base - 110f, size.width, base - 70f)
            lineTo(size.width, base)
            close()
        },
        c1,
    )
    drawPath(
        Path().apply {
            moveTo(0f, base)
            quadraticBezierTo(size.width * 0.3f, base - 70f, size.width * 0.55f, base - 20f)
            quadraticBezierTo(size.width * 0.78f, base - 130f, size.width, base - 30f)
            lineTo(size.width, base)
            close()
        },
        c2,
    )
}

private fun DrawScope.drawBamboo(color: Color) {
    val p = Path().apply {
        moveTo(size.width * 0.94f, -10f)
        quadraticBezierTo(size.width * 0.84f, size.height * 0.28f, size.width * 0.9f, size.height * 0.62f)
    }
    drawPath(p, color)
    for (i in 0..5) {
        val y = size.height * (0.08f + i * 0.1f)
        drawCircle(color, radius = 20f, center = Offset(size.width * (0.88f - (i % 2) * 0.06f), y))
    }
}

@Composable
private fun ReaderBarItem(glyph: String, label: String, fg: Color, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(glyph, color = fg, fontSize = 18.sp)
        Text(label, color = fg.copy(alpha = 0.85f), fontSize = 11.sp)
    }
}

@Composable
private fun SettingRow(label: String, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Color(0xFF7C7468), fontSize = 12.sp, modifier = Modifier.width(42.dp))
        content()
    }
}

@Composable
private fun DialogTitle(title: String, fg: Color, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(title, color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = fg.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun MoreToggle(title: String, subtitle: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFF625A50), fontSize = 14.sp)
            Text(subtitle, color = Color(0xFFA69C8F), fontSize = 11.sp)
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (on) Color(0xFF7FA8A0) else Color(0xFF8C8378))
                .clickable { onChange(!on) }
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Text(if (on) "开" else "关", color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CatalogPanel(
    chapters: List<NovelKit.Chapter>,
    current: Int,
    fg: Color,
    onClose: () -> Unit,
    onPick: (Int) -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    var reverse by remember { mutableStateOf(false) }
    val list = remember(filter, chapters, reverse) {
        val indexed = if (reverse) chapters.withIndex().toList().reversed() else chapters.withIndex().toList()
        if (filter.isBlank()) indexed
        else indexed.filter { it.value.title.contains(filter, ignoreCase = true) }
    }
    val state = rememberLazyListState()
    LaunchedEffect(current, reverse) {
        if (filter.isBlank()) {
            val target = if (reverse) chapters.lastIndex - current else current
            state.scrollToItem(target.coerceIn(0, maxOf(0, chapters.size - 1)))
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("目录 · ${chapters.size} 章", color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            Text(
                if (reverse) "倒序 ↑" else "正序 ↓",
                color = fg.copy(alpha = 0.75f),
                fontSize = 11.sp,
                modifier = Modifier.clickable { reverse = !reverse },
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = fg.copy(alpha = 0.7f))
            }
        }
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索章节名", fontSize = 12.sp) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {}),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(state = state, modifier = Modifier.fillMaxWidth().height(420.dp)) {
            itemsIndexed(list) { _, item ->
                val on = item.index == current
                Text(
                    item.value.title,
                    fontSize = 13.sp,
                    color = if (on) Color(0xFF2F5AA8) else fg,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(item.index) }
                        .padding(vertical = 11.dp, horizontal = 4.dp),
                )
            }
        }
    }
}

/** 按测量高度把正文切页：首页预留章节标题空间。 */
private fun paginate(
    body: String,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: TextStyle,
    widthPx: Int,
    heightPx: Int,
    firstPageHeightPx: Int = heightPx,
): List<String> {
    if (body.isBlank() || widthPx <= 0 || heightPx <= 0) return listOf("")
    fun fits(s: String, limit: Int): Boolean {
        if (s.isEmpty()) return true
        val r = measurer.measure(
            AnnotatedString(s),
            style = style,
            constraints = Constraints(maxWidth = widthPx),
            maxLines = Int.MAX_VALUE,
        )
        return r.size.height <= limit
    }

    val pages = ArrayList<String>()
    var cur = StringBuilder()
    fun flush() {
        if (cur.isNotEmpty()) {
            pages.add(cur.toString())
            cur = StringBuilder()
        }
    }

    body.split("\n").filter { it.isNotBlank() }.forEach { para ->
        val limit = if (pages.isEmpty()) firstPageHeightPx else heightPx
        val candidate = if (cur.isEmpty()) para else cur.toString() + "\n" + para
        if (fits(candidate, limit)) {
            cur = StringBuilder(candidate)
            return@forEach
        }
        flush()
        if (fits(para, heightPx)) {
            cur = StringBuilder(para)
        } else {
            var rest = para
            while (rest.isNotEmpty()) {
                var lo = 1
                var hi = rest.length
                var best = 0
                while (lo <= hi) {
                    val mid = (lo + hi) / 2
                    if (fits(rest.substring(0, mid), heightPx)) {
                        best = mid
                        lo = mid + 1
                    } else hi = mid - 1
                }
                if (best <= 0) best = 1
                pages.add(rest.substring(0, best))
                rest = rest.substring(best)
            }
        }
    }
    flush()
    return pages.ifEmpty { listOf("") }
}
