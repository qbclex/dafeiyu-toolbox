package com.dafeiyu.toolsapp.feature.recommend.music

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.preloadThumbs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 首页的榜单卡：一个搜索词就是一张榜。 */
private data class Chart(
    val key: String,
    val title: String,
    val keyword: String,
    val tint: Color,
)

/** 推荐歌单：同样是搜索词，封面用渐变色块。 */
private data class Playlist(val title: String, val keyword: String, val tint: Color)

private val CHARTS = listOf(
    Chart("hot", "热歌榜", "热门歌曲", Color(0xFFF3A98C)),
    Chart("rise", "飙升榜", "飙升", Color(0xFF9FB4EE)),
    Chart("new", "新歌榜", "新歌", Color(0xFF9FD0A8)),
    Chart("douyin", "短视频热歌", "抖音 热歌", Color(0xFFEBCB8B)),
    Chart("hua", "华语金曲", "华语 经典", Color(0xFFC3B2E0)),
)

private val PLAYLISTS = listOf(
    Playlist("原来情绪上头了，连听歌也会…", "伤感 情歌", Color(0xFFB8C4E8)),
    Playlist("点首校园歌曲，记关于青春的诗…", "校园 青春", Color(0xFFCBD9C4)),
    Playlist("华语 | 青春是一道明媚的忧伤", "华语 青春", Color(0xFFE3C7B4)),
    Playlist("K-POP | 你的心动狙击就位", "K-POP 热门", Color(0xFFC9C2E6)),
    Playlist("英文耐听BGM | 拒绝焦虑内耗", "英文 放松", Color(0xFFB9D2DB)),
    Playlist("粤语 | 那些年的老歌", "粤语 经典", Color(0xFFD8C3C0)),
)

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicHubScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("music_hub", 0) }

    // 导航：首页 / 榜单或歌单列表 / 搜索结果
    var keyword by remember { mutableStateOf("") }
    var searchTerm by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var chart by remember { mutableStateOf<Chart?>(null) }
    var playlist by remember { mutableStateOf<Playlist?>(null) }

    var quality by remember { mutableStateOf(prefs.getString("quality", "320k") ?: "320k") }
    var sourceMode by remember {
        val saved = prefs.getString("source", "auto") ?: "auto"
        mutableStateOf(if (saved == "auto" || MusicHubKit.SOURCES.any { it.code == saved }) saved else "auto")
    }

    var songs by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }

    // 首页：先用本地缓存的榜单（进工具就能看到名次与封面），后台再刷新
    var chartTop by remember { mutableStateOf(MusicHubKit.HomeCache.load(context)) }
    var homeLoading by remember { mutableStateOf(chartTop.isEmpty()) }
    var recent by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }

    var playing by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(-1) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var resolving by remember { mutableStateOf(false) }
    var actualBr by remember { mutableIntStateOf(0) }
    var activeSource by remember { mutableStateOf("") }
    var attempts by remember { mutableIntStateOf(0) }
    var errorTick by remember { mutableIntStateOf(0) }

    var nowPlaying by remember { mutableStateOf(false) }
    var nowSong by remember { mutableStateOf<MusicHubKit.Song?>(null) }
    var nowRid by remember { mutableLongStateOf(0L) }
    var nowTitle by remember { mutableStateOf("") }
    var nowArtist by remember { mutableStateOf("") }
    var coverPic by remember { mutableStateOf("") }
    var lyrics by remember { mutableStateOf<List<MusicHubKit.LrcLine>>(emptyList()) }

    val player = remember {
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(NewsNet.UA_MOBILE)
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
    }
    var endedTick by remember { mutableIntStateOf(0) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = player.duration.coerceAtLeast(0L)
                if (playbackState == Player.STATE_ENDED) endedTick++
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                errorTick++
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(playing) {
        while (playing) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            delay(500)
        }
    }

    fun withRecent(song: MusicHubKit.Song): List<MusicHubKit.Song> {
        val next = (listOf(song) + recent.filter { it.rid != song.rid }).take(20)
        val arr = JSONArray()
        next.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.rid)
                    put("name", s.name)
                    put("artist", s.artist)
                    put("album", s.album)
                    put("urlId", s.urlId)
                    put("lyricId", s.lyricId)
                    put("picId", s.picId)
                    put("pic", s.pic.ifBlank { MusicHubKit.cachedCover(s.rid) })
                },
            )
        }
        prefs.edit().putString("recent", arr.toString()).apply()
        return next
    }

    /** 播放时按 lyric_id 取歌词、按 pic_id 取封面；失败就留空，不影响播放。 */
    LaunchedEffect(nowRid) {
        val song = nowSong ?: return@LaunchedEffect
        lyrics = if (nowRid <= 0) emptyList() else withContext(Dispatchers.IO) { MusicHubKit.findLyrics(song) }
    }
    LaunchedEffect(nowRid) {
        val song = nowSong ?: return@LaunchedEffect
        if (coverPic.isBlank()) coverPic = withContext(Dispatchers.IO) { MusicHubKit.findCover(song) }
        // 封面拿到后回写最近播放，下次进首页就有图
        if (coverPic.isNotBlank()) recent = withRecent(song)
    }

    /** 解析直链后播放：换歌、切歌、换源都走这里。 */
    suspend fun playIndex(index: Int, only: String = "auto") {
        val song = songs.getOrNull(index) ?: return
        resolving = true
        error = ""
        val resolved = withContext(Dispatchers.IO) { MusicHubKit.resolve(song, quality, only) }
        resolving = false
        if (resolved == null) {
            actualBr = 0
            error = MusicHubKit.RESOLVE_FAIL
            return
        }
        val item = MediaItem.Builder()
            .setUri(resolved.first)
            .setMediaId(song.rid.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.name)
                    .setArtist(song.artist)
                    .build(),
            )
            .build()
        player.setMediaItem(item, 0L)
        player.prepare()
        player.playWhenReady = true
        currentIndex = index
        positionMs = 0L
        actualBr = resolved.second
        activeSource = resolved.third
        attempts = 0
        nowRid = song.rid
        nowSong = song
        nowTitle = song.name
        nowArtist = song.artist
        coverPic = song.pic
        recent = withRecent(song)
    }

    LaunchedEffect(endedTick) {
        if (endedTick > 0) {
            val next = currentIndex + 1
            if (next in songs.indices) playIndex(next, sourceMode)
        }
    }

    /** 播放出错：往后换一个音源再试，最多两次。 */
    LaunchedEffect(errorTick) {
        if (errorTick <= 0) return@LaunchedEffect
        val next = MusicHubKit.nextSource(activeSource)
        if (next != null && attempts < 2 && currentIndex >= 0) {
            attempts++
            playIndex(currentIndex, next.code)
        } else {
            error = MusicHubKit.RESOLVE_FAIL
        }
    }

    // 首页榜单：并发取每张榜/歌单的前三首（含首图），写回本地缓存并预热封面
    LaunchedEffect(reload) {
        if (chartTop.isEmpty()) homeLoading = true
        val map = withContext(Dispatchers.IO) {
            runCatching {
                if (reload > 0 || MusicHubKit.HomeCache.needsRefresh(context)) {
                    MusicHubKit.HomeCache.refresh(context, MusicHubKit.HOME_KEYWORDS)
                } else {
                    MusicHubKit.HomeCache.load(context)
                }
            }.getOrDefault(emptyMap())
        }
        if (map.isNotEmpty()) {
            chartTop = map
            withContext(Dispatchers.IO) {
                MusicHubKit.HomeCache.save(context, map)
                preloadThumbs(context, map.values.mapNotNull { it.firstOrNull()?.pic })
            }
        }
        homeLoading = false
    }

    LaunchedEffect(Unit) {
        val raw = prefs.getString("recent", "") ?: ""
        if (raw.isNotBlank()) {
            recent = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id")
                    MusicHubKit.Song(
                        rid = id.toLongOrNull() ?: 0L,
                        name = o.optString("name"),
                        artist = o.optString("artist"),
                        album = o.optString("album"),
                        urlId = o.optString("urlId").ifBlank { id },
                        lyricId = o.optString("lyricId").ifBlank { id },
                        picId = o.optString("picId"),
                        pic = o.optString("pic"),
                    )
                }
            }.getOrDefault(emptyList())
        }
    }

    // 进榜 / 进歌单 / 搜索时拉列表
    LaunchedEffect(chart, playlist, searchTerm, reload) {
        val kw = when {
            searchTerm.isNotBlank() -> searchTerm
            playlist != null -> playlist?.keyword
            chart != null -> chart?.keyword
            else -> null
        } ?: return@LaunchedEffect
        loading = true
        error = ""
        songs = emptyList()
        val result = withContext(Dispatchers.IO) {
            runCatching { MusicHubKit.search(kw, 40) }
        }
        loading = false
        result.onSuccess { songs = it }.onFailure { error = MusicHubKit.CONNECT_FAIL }
    }

    fun closeList() {
        chart = null
        playlist = null
        searchTerm = ""
        searchOpen = false
        keyword = ""
    }

    val inList = searchTerm.isNotBlank() || chart != null || playlist != null
    val title = when {
        searchTerm.isNotBlank() -> "搜索结果"
        playlist != null -> "歌单"
        chart != null -> chart?.title ?: MusicHubKit.TITLE
        else -> MusicHubKit.TITLE
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (inList) {
                        IconButton(onClick = { closeList() }) {
                            Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "返回")
                        }
                    }
                },
                title = {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = MaterialTheme.colorScheme.onSurface)
                },
                actions = {
                    IconButton(onClick = { searchOpen = !searchOpen }) {
                        Icon(Icons.Rounded.Search, contentDescription = "搜索", tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
            )
        },
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            if (searchOpen) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(MusicHubKit.SEARCH_HINT, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        trailingIcon = {
                            if (keyword.isNotBlank()) {
                                IconButton(onClick = { keyword = ""; searchTerm = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "清空")
                                }
                            }
                        },
                    )
                    IconButton(onClick = {
                        searchTerm = keyword.trim()
                        chart = null
                        playlist = null
                    }) {
                        Icon(Icons.Rounded.Search, contentDescription = "搜索")
                    }
                }
            }

            if (!inList) {
                HomeBody(
                    tops = chartTop,
                    loading = homeLoading,
                    recent = recent,
                    onOpenChart = { chart = it; searchTerm = ""; playlist = null },
                    onOpenPlaylist = { playlist = it; searchTerm = ""; chart = null },
                    onOpenRecent = { song ->
                        val list = recent
                        val idx = list.indexOf(song)
                        if (idx >= 0) {
                            songs = list
                            scope.launch { playIndex(idx, sourceMode) }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("音源", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilterChip(
                        selected = sourceMode == "auto",
                        onClick = { sourceMode = "auto"; prefs.edit().putString("source", "auto").apply() },
                        label = { Text("自动", fontSize = 11.sp) },
                    )
                    MusicHubKit.SOURCES.forEach { s ->
                        FilterChip(
                            selected = sourceMode == s.code,
                            onClick = { sourceMode = s.code; prefs.edit().putString("source", s.code).apply() },
                            label = { Text(s.label, fontSize = 11.sp) },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        buildString {
                            append(MusicHubKit.PLATFORM_DESC)
                            if (actualBr > 0) append(" · ${MusicHubKit.brLabel(actualBr)}")
                            if (activeSource.isNotBlank()) append(" · $activeSource")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    MusicHubKit.QUALITIES.forEach { q ->
                        FilterChip(
                            selected = quality == q.code,
                            onClick = {
                                quality = q.code
                                prefs.edit().putString("quality", q.code).apply()
                            },
                            label = { Text(q.label, fontSize = 11.sp) },
                        )
                    }
                }

                if (resolving) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(MusicHubKit.RESOLVING, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (error.isNotBlank()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            error, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = { reload++ }) { Text("重试") }
                    }
                }
                if (loading) {
                    Row(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) { CircularProgressIndicator() }
                }
                if (!loading && error.isBlank() && songs.isEmpty()) {
                    Text(
                        MusicHubKit.EMPTY, Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    items(songs, key = { "${it.rid}-${it.name}" }) { song ->
                        val index = songs.indexOf(song)
                        val isCurrent = index == currentIndex
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { scope.launch { playIndex(index, sourceMode) } }
                                .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SongCover(song, 48.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    song.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    listOf(song.artist, song.album).filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                if (isCurrent && playing) "播放中" else MusicHubKit.durationText(song.duration),
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            if (nowTitle.isNotBlank()) {
                PlayerBar(
                    title = nowTitle,
                    subtitle = nowArtist,
                    cover = coverPic,
                    playing = playing,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onOpen = { nowPlaying = true },
                    onSeek = { fraction ->
                        if (durationMs > 0) {
                            val target = (durationMs * fraction).toLong()
                            player.seekTo(target)
                            positionMs = target
                        }
                    },
                    onToggle = { if (playing) player.pause() else player.play() },
                    onPrev = {
                        scope.launch { if (currentIndex > 0) playIndex(currentIndex - 1, sourceMode) }
                    },
                    onNext = {
                        scope.launch {
                            if (currentIndex + 1 in songs.indices) playIndex(currentIndex + 1, sourceMode)
                        }
                    },
                )
            }
        }
    }

    if (nowPlaying && nowTitle.isNotBlank()) {
        NowPlayingDialog(
            title = nowTitle,
            artist = nowArtist,
            cover = coverPic,
            lyrics = lyrics,
            playing = playing,
            positionMs = positionMs,
            durationMs = durationMs,
            onClose = { nowPlaying = false },
            onToggle = { if (playing) player.pause() else player.play() },
            onPrev = { scope.launch { if (currentIndex > 0) playIndex(currentIndex - 1, sourceMode) } },
            onNext = {
                scope.launch { if (currentIndex + 1 in songs.indices) playIndex(currentIndex + 1, sourceMode) }
            },
            onSeek = { fraction ->
                if (durationMs > 0) {
                    val target = (durationMs * fraction).toLong()
                    player.seekTo(target)
                    positionMs = target
                }
            },
        )
    }
}

/** 首页：排行榜 + 推荐歌单 + 最近播放。封面都用榜单首曲的专辑图。 */
@Composable
private fun HomeBody(
    tops: Map<String, List<MusicHubKit.Song>>,
    loading: Boolean,
    recent: List<MusicHubKit.Song>,
    onOpenChart: (Chart) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenRecent: (MusicHubKit.Song) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxWidth()) {
        item {
            SectionHeader("排行榜", Icons.Rounded.Timer, Color(0xFF6F86C4)) { onOpenChart(CHARTS[0]) }
        }
        item {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(CHARTS) { c ->
                    ChartCard(c, tops[c.keyword].orEmpty(), loading) { onOpenChart(c) }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item {
            SectionHeader("推荐歌单", Icons.Rounded.MusicNote, Color(0xFF7FA37F)) {
                onOpenPlaylist(PLAYLISTS[0])
            }
        }
        item {
            Column(Modifier.padding(horizontal = 14.dp)) {
                PLAYLISTS.chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { p ->
                            PlaylistCard(
                                p = p,
                                cover = tops[p.keyword]?.firstOrNull()?.pic.orEmpty(),
                                modifier = Modifier.weight(1f),
                            ) { onOpenPlaylist(p) }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item { SectionHeader("最近播放", Icons.Rounded.PlayArrow, Color(0xFF9A86C4), null) }
            item {
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(recent) { s -> RecentCard(s) { onOpenRecent(s) } }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector, tint: Color, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            title, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.weight(1f))
        if (onClick != null) {
            Box(
                Modifier.size(30.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowRight, contentDescription = "更多",
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ChartCard(
    chart: Chart,
    songs: List<MusicHubKit.Song>,
    loading: Boolean,
    onClick: () -> Unit,
) {
    val cover = songs.firstOrNull()?.pic.orEmpty()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.width(318.dp).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(12.dp)) {
            Box(
                Modifier.size(78.dp).clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(chart.tint.copy(alpha = 0.95f), chart.tint.copy(alpha = 0.45f)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (cover.isNotBlank()) {
                    RemoteThumb(cover, Modifier.fillMaxSize())
                } else {
                    Icon(
                        Icons.Rounded.MusicNote, contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(34.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    chart.title, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                if (songs.isEmpty()) {
                    repeat(3) {
                        Text(
                            if (loading) "加载中…" else "暂无数据",
                            fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                } else {
                    songs.take(3).forEachIndexed { i, s ->
                        Row(Modifier.padding(bottom = 4.dp)) {
                            Text(
                                "${i + 1}", fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(16.dp),
                            )
                            Text(
                                "${s.name} · ${s.artist}",
                                fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistCard(
    p: Playlist,
    cover: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(p.tint, p.tint.copy(alpha = 0.55f)))),
        ) {
            if (cover.isNotBlank()) RemoteThumb(cover, Modifier.fillMaxSize())
            Box(
                Modifier.align(Alignment.TopStart).padding(8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x66000000))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.MusicNote, contentDescription = null,
                        tint = Color.White, modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("精选", color = Color.White, fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            p.title,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun RecentCard(song: MusicHubKit.Song, onClick: () -> Unit) {
    Column(Modifier.width(96.dp).clickable(onClick = onClick)) {
        SongCover(song, 96.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            song.name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SongCover(song: MusicHubKit.Song, size: Dp) {
    val shape = RoundedCornerShape(10.dp)
    if (song.pic.isNotBlank()) {
        RemoteThumb(song.pic, Modifier.size(size).clip(shape))
    } else {
        Box(
            Modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.45f),
            )
        }
    }
}

@Composable
private fun PlayerBar(
    title: String,
    subtitle: String,
    cover: String,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOpen: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clickable(onClick = onOpen).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (cover.isNotBlank()) {
                        RemoteThumb(cover, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                    } else {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            title, style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            subtitle, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "打开播放页",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = MusicHubKit.PREV)
                }
                IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) MusicHubKit.PAUSE else MusicHubKit.PLAY,
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = MusicHubKit.NEXT)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    MusicHubKit.durationText((positionMs / 1000).toInt()),
                    style = MaterialTheme.typography.labelSmall,
                )
                Slider(
                    value = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                    onValueChange = onSeek,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text(
                    MusicHubKit.durationText((durationMs / 1000).toInt()),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun NowPlayingDialog(
    title: String,
    artist: String,
    cover: String,
    lyrics: List<MusicHubKit.LrcLine>,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
) {
    BackHandler(onBack = onClose)
    val currentLine = if (lyrics.isEmpty()) -1
    else lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val listState = rememberLazyListState()
    LaunchedEffect(currentLine) {
        if (currentLine >= 0) {
            listState.animateScrollToItem((currentLine - 2).coerceAtLeast(0))
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "收起")
                    }
                    Text(
                        "正在播放",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.size(48.dp))
                }

                Spacer(Modifier.height(12.dp))
                if (cover.isNotBlank()) {
                    RemoteThumb(cover, Modifier.size(250.dp).clip(RoundedCornerShape(24.dp)))
                } else {
                    Box(
                        Modifier.size(250.dp).clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(84.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(10.dp))
                if (lyrics.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "正在加载歌词…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 40.dp),
                    ) {
                        items(lyrics.size) { i ->
                            val line = lyrics[i]
                            val active = i == currentLine
                            Text(
                                line.text,
                                style = if (active) MaterialTheme.typography.titleMedium
                                else MaterialTheme.typography.bodyMedium,
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        MusicHubKit.durationText((positionMs / 1000).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Slider(
                        value = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                        onValueChange = onSeek,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    Text(
                        MusicHubKit.durationText((durationMs / 1000).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPrev, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Rounded.SkipPrevious, contentDescription = MusicHubKit.PREV,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggle,
                        modifier = Modifier.size(68.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)),
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) MusicHubKit.PAUSE else MusicHubKit.PLAY,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Rounded.SkipNext, contentDescription = MusicHubKit.NEXT,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
            }
        }
    }
}
