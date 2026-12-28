package com.dafeiyu.toolsapp.feature.culture.novel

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.media.MediaNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun NovelHotListScreen() {
    val context = LocalContext.current
    var male by remember { mutableStateOf(true) }
    var category by remember { mutableStateOf(NovelHotListKit.ALL) }
    var rankIndex by remember { mutableStateOf(0) }
    var books by remember { mutableStateOf<List<NovelHotListKit.Book>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    val categories = if (male) NovelHotListKit.MALE_CATEGORIES else NovelHotListKit.FEMALE_CATEGORIES

    LaunchedEffect(male, category, rankIndex, reload) {
        loading = true
        error = null
        val gender = if (male) NovelHotListKit.GENDER_MALE else NovelHotListKit.GENDER_FEMALE
        val rankCode = NovelHotListKit.RANKS[rankIndex].second
        val url = NovelHotListKit.url(gender, category, rankCode)
        val result = withContext(Dispatchers.IO) { MediaNet.getBytes(url) }
        result.onSuccess { books = NovelHotListKit.parse(String(it, Charsets.UTF_8)) }
            .onFailure { books = emptyList(); error = NovelHotListKit.FAIL }
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(NovelHotListKit.TITLE) },
                actions = { TextButton(onClick = { reload += 1 }) { Text(NovelHotListKit.REFRESH) } },
            )
        },
    ) { inner ->
    Column(Modifier.fillMaxSize().padding(inner)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = male, onClick = { male = true; category = NovelHotListKit.ALL }, label = { Text(NovelHotListKit.GENDER_MALE) })
            FilterChip(selected = !male, onClick = { male = false; category = NovelHotListKit.ALL }, label = { Text(NovelHotListKit.GENDER_FEMALE) })
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            categories.forEach { item ->
                FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NovelHotListKit.RANKS.forEachIndexed { index, pair ->
                FilterChip(selected = rankIndex == index, onClick = { rankIndex = index }, label = { Text(pair.first) })
            }
        }
        Box(Modifier.fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text(NovelHotListKit.RETRY) }
                }
                books.isEmpty() -> Text(NovelHotListKit.EMPTY, Modifier.align(Alignment.Center))
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(books) { index, book ->
                        Row(
                            Modifier.fillMaxWidth().clickable { if (book.url.isNotBlank()) openLink(context, book.url) }
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text("${index + 1}", Modifier.width(28.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            NovelCoverImage(
                                book.icon,
                                book.title,
                                book.author,
                                Modifier.size(width = 48.dp, height = 64.dp),
                                corner = 8.dp,
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(book.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                if (book.author.isNotBlank()) {
                                    Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (book.description.isNotBlank()) {
                                    Text(book.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                                val labels = buildList {
                                    add(if (book.status.isBlank()) NovelHotListKit.STATUS_DEFAULT else book.status)
                                    if (book.score.isNotBlank()) add("评分 ${book.score}")
                                    if (book.tagLabel.isNotBlank()) add(book.tagLabel)
                                    if (book.hotLabel.isNotBlank()) add(book.hotLabel)
                                    if (book.hhHot.isNotBlank()) add(book.hhHot)
                                }
                                Text(labels.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
    }
}
