package com.dafeiyu.toolsapp.feature.culture.wordbook

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.SettingsGroup
import com.dafeiyu.toolsapp.ui.shell.SettingsGroupTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * 单词本界面 —— 还原 v101 `WordActivity`：词库列表 → 卡片背词。
 *
 * 背词交互按主流背词软件来：先只看单词与音标，点卡片翻出释义，
 * 认识 / 不认识分别记进「已掌握」「生词本」，进度本地保存。
 */
@Composable
fun WordBookScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var bookId by remember { mutableStateOf<String?>(null) }

    val book = bookId?.let { WordBookKit.bookOf(it) }
    if (book != null) {
        WordStudy(
            book = book,
            onBack = {
                Feedback.tap(context)
                bookId = null
            },
        )
        return
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable {
                    Feedback.tap(context)
                    onBack()
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(WordBookKit.TITLE, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    "12 本词库 · 离线可背 · 进度本地保存",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SettingsGroupTitle("选择词库")
            }
            items(WordBookKit.BOOKS, key = { it.id }) { item ->
                BookRow(
                    book = item,
                    mastered = WordBookKit.mastered(context, item.id).size,
                    marked = WordBookKit.marked(context, item.id).size,
                    onClick = {
                        Feedback.tap(context)
                        bookId = item.id
                    },
                )
            }
        }
    }
}

/** 词库一行：标题 / 副标题 / 已掌握进度。 */
@Composable
private fun BookRow(
    book: WordBookKit.Book,
    mastered: Int,
    marked: Int,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(book.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${book.total} 词",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    book.subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (mastered > 0 || marked > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "已掌握 $mastered" + if (marked > 0) " · 生词 $marked" else "",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 背词页。 */
@Composable
private fun WordStudy(book: WordBookKit.Book, onBack: () -> Unit) {
    val context = LocalContext.current

    var words by remember(book.id) { mutableStateOf<List<WordBookKit.Word>>(emptyList()) }
    var loading by remember(book.id) { mutableStateOf(true) }
    var mastered by remember(book.id) { mutableStateOf(WordBookKit.mastered(context, book.id)) }
    var marked by remember(book.id) { mutableStateOf(WordBookKit.marked(context, book.id)) }
    var onlyMarked by remember(book.id) { mutableStateOf(false) }
    var pos by remember(book.id) { mutableIntStateOf(WordBookKit.index(context, book.id)) }
    var revealed by remember(book.id) { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember {
        TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { tts.stop() }
            runCatching { tts.shutdown() }
        }
    }

    LaunchedEffect(book.id) {
        loading = true
        words = withContext(Dispatchers.IO) { WordBookKit.load(context, book.id) }
        loading = false
    }

    val list = remember(words, onlyMarked, marked) {
        if (onlyMarked) words.filter { marked.contains(it.word) } else words
    }
    LaunchedEffect(book.id, onlyMarked) {
        // 切到生词本时位置会越界，回到最近一条
        if (pos > list.lastIndex) pos = if (list.isEmpty()) 0 else list.lastIndex
    }

    fun speak(word: String) {
        if (!ttsReady) return
        runCatching {
            tts.language = Locale.US
            tts.speak(word, TextToSpeech.QUEUE_FLUSH, null, "wordbook")
        }
    }

    fun step(delta: Int) {
        if (list.isEmpty()) return
        pos = (pos + delta).coerceIn(0, list.lastIndex)
        revealed = false
        if (!onlyMarked) WordBookKit.setIndex(context, book.id, pos)
    }

    fun markMastered(word: String) {
        mastered = mastered + word
        WordBookKit.setMastered(context, book.id, mastered)
        // 已掌握就不必再挂在生词本里
        if (marked.contains(word)) {
            marked = marked - word
            WordBookKit.setMarked(context, book.id, marked)
        }
        step(1)
    }

    fun markUnknown(word: String) {
        marked = marked + word
        WordBookKit.setMarked(context, book.id, marked)
        step(1)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(book.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (list.isEmpty()) "0 / 0" else "${pos + 1} / ${list.size}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = {
                    Feedback.tap(context)
                    WordBookKit.clearProgress(context, book.id)
                    mastered = emptySet()
                    marked = emptySet()
                    pos = 0
                    revealed = false
                },
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "重置进度",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // 进度条
        val ratio = if (words.isEmpty()) 0f else mastered.size.toFloat() / words.size
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModeChip("全部 ${words.size}", !onlyMarked) {
                Feedback.tap(context)
                onlyMarked = false
                pos = 0
                revealed = false
            }
            ModeChip("生词本 ${marked.size}", onlyMarked) {
                Feedback.tap(context)
                onlyMarked = true
                pos = 0
                revealed = false
            }
            ModeChip("已掌握 ${mastered.size}", false) {
                Feedback.tap(context)
                onlyMarked = false
                // 定位到第一个未掌握的词，方便继续背
                pos = words.indexOfFirst { !mastered.contains(it.word) }.coerceAtLeast(0)
                revealed = false
            }
        }

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            }

            list.isEmpty() -> Box(
                Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (onlyMarked) "生词本是空的，背词时点「不认识」收进来" else WordBookKit.EMPTY,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            else -> {
                val word = list[pos.coerceIn(0, list.lastIndex)]
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(Modifier.height(8.dp))
                    WordCard(
                        word = word,
                        revealed = revealed,
                        isMarked = marked.contains(word.word),
                        isMastered = mastered.contains(word.word),
                        onReveal = {
                            Feedback.tap(context)
                            revealed = !revealed
                        },
                        onSpeak = { speak(word.word) },
                        onToggleMark = {
                            Feedback.tap(context)
                            marked = if (marked.contains(word.word)) marked - word.word else marked + word.word
                            WordBookKit.setMarked(context, book.id, marked)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ActionButton(
                            text = "不认识",
                            icon = Icons.Rounded.Close,
                            filled = false,
                            modifier = Modifier.weight(1f),
                        ) {
                            Feedback.tap(context)
                            markUnknown(word.word)
                        }
                        ActionButton(
                            text = "认识",
                            icon = Icons.Rounded.Check,
                            filled = true,
                            modifier = Modifier.weight(1f),
                        ) {
                            Feedback.tap(context)
                            markMastered(word.word)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { step(-1) }, enabled = pos > 0) {
                            Text("上一个", fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${pos + 1} / ${list.size}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { step(1) }, enabled = pos < list.lastIndex) {
                            Text("下一个", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

/** 单词卡：点一下翻出释义（背词软件的标准交互）。 */
@Composable
private fun WordCard(
    word: WordBookKit.Word,
    revealed: Boolean,
    isMarked: Boolean,
    isMastered: Boolean,
    onReveal: () -> Unit,
    onSpeak: () -> Unit,
    onToggleMark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.fillMaxWidth().clickable(onClick = onReveal),
    ) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (isMastered) {
                    Text(
                        "已掌握",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onToggleMark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isMarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isMarked) "移出生词本" else "加入生词本",
                        tint = if (isMarked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    word.word,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        word.phonetic,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onSpeak),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.VolumeUp,
                            contentDescription = "发音",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (revealed) {
                    Text(
                        word.meaning,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    Text(
                        "点击卡片显示释义",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(text: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (active) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (filled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(50.dp).clickable(onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (filled) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (filled) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
