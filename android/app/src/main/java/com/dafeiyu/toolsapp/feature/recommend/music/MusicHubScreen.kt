package com.dafeiyu.toolsapp.feature.recommend.music

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.preloadThumbs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private fun songToJson(s: MusicHubKit.Song): JSONObject = JSONObject().apply {
    put("id", s.rid)
    put("name", s.name)
    put("artist", s.artist)
    put("album", s.album)
    put("duration", s.duration)
    put("pic", s.pic)
    put("urlId", s.urlId)
    put("lyricId", s.lyricId)
    put("picId", s.picId)
}

private fun songFromJson(o: JSONObject): MusicHubKit.Song? {
    val name = o.optString("name")
    if (name.isBlank()) return null
    val id = o.optString("id")
    return MusicHubKit.Song(
        rid = id.toLongOrNull() ?: 0L,
        name = name,
        artist = o.optString("artist"),
        album = o.optString("album"),
        duration = o.optInt("duration", 0),
        pic = o.optString("pic"),
        urlId = o.optString("urlId").ifBlank { id },
        lyricId = o.optString("lyricId").ifBlank { id },
        picId = o.optString("picId"),
    )
}

private fun parseSongList(raw: String?): List<MusicHubKit.Song> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::songFromJson) }
    }.getOrDefault(emptyList())
}

private fun saveSongList(prefs: SharedPreferences, key: String, list: List<MusicHubKit.Song>) {
    val arr = JSONArray()
    list.forEach { arr.put(songToJson(it)) }
    prefs.edit().putString(key, arr.toString()).apply()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun sameSong(a: MusicHubKit.Song, b: MusicHubKit.Song): Boolean = a.rid == b.rid && a.name == b.name

private fun qualityDesc(code: String): String = when (code) {
    "128k" -> "标准 128k · 更省流量"
    "flac" -> "无损 FLAC · 文件较大"
    else -> "高品质 320k · 常用"
}

private fun sourceDesc(code: String): String = when (code) {
    "m1" -> "整首 FLAC"
    "m2" -> "整首 320k，部分会员曲仅试听会自动跳过"
    "cq" -> "128k / 320k 整首"
    else -> ""
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun MusicHubScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("music_hub", 0) }
    val view = LocalView.current
    val backOwner = LocalOnBackPressedDispatcherOwner.current

    // 页面内导航：底部页签 / 榜单与歌单 / 搜索 / 播放页 / 歌词页 / 弹层
    var tab by remember { mutableIntStateOf(0) }
    var chart by remember { mutableStateOf<Chart?>(null) }
    var playlist by remember { mutableStateOf<Playlist?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var keyword by remember { mutableStateOf("") }
    var searchTerm by remember { mutableStateOf("") }
    var searchSongs by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }

    var quality by remember { mutableStateOf(prefs.getString("quality", "320k") ?: "320k") }
    var sourceMode by remember {
        val saved = prefs.getString("source", "auto") ?: "auto"
        mutableStateOf(if (saved == "auto" || MusicHubKit.SOURCES.any { it.code == saved }) saved else "auto")
    }

    // 首页榜单 / 收藏 / 最近播放 / 下载
    var chartTop by remember { mutableStateOf(MusicHubKit.HomeCache.load(context)) }
    var homeLoading by remember { mutableStateOf(chartTop.isEmpty()) }
    var homeTick by remember { mutableIntStateOf(0) }
    var recent by remember { mutableStateOf(parseSongList(prefs.getString("recent", ""))) }
    var favorites by remember { mutableStateOf(parseSongList(prefs.getString("favorites", ""))) }
    var downloads by remember { mutableStateOf(parseSongList(prefs.getString("downloads", ""))) }
    var downloading by remember { mutableStateOf("") }
    var downloadPercent by remember { mutableIntStateOf(-1) }
    var pendingDownload by remember { mutableStateOf<MusicHubKit.Song?>(null) }

    // 榜单 / 歌单歌曲列表
    var collectionSongs by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }
    var collectionLoading by remember { mutableStateOf(false) }
    var collectionError by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }

    // 播放状态
    val player = remember {
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(NewsNet.UA_MOBILE)
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
    }
    var playing by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }
    var queueIndex by remember { mutableIntStateOf(-1) }
    var resolving by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var actualBr by remember { mutableIntStateOf(0) }
    var activeSource by remember { mutableStateOf("") }
    var attempts by remember { mutableIntStateOf(0) }
    var errorTick by remember { mutableIntStateOf(0) }
    var endedTick by remember { mutableIntStateOf(0) }
    var nowSong by remember { mutableStateOf<MusicHubKit.Song?>(null) }
    var shuffle by remember { mutableStateOf(prefs.getBoolean("shuffle", false)) }
    var repeatOne by remember { mutableStateOf(prefs.getBoolean("repeat_one", false)) }
    var coverPic by remember { mutableStateOf("") }
    var lyrics by remember { mutableStateOf<List<MusicHubKit.LrcLine>>(emptyList()) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var playerOpen by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf("") }
    var coverSong by remember { mutableStateOf<MusicHubKit.Song?>(null) }
    var error by remember { mutableStateOf("") }

    fun closeSearch() {
        searchOpen = false
        searchTerm = ""
        keyword = ""
        searchSongs = emptyList()
        searchError = ""
        searchLoading = false
    }

    fun closeCollection() {
        chart = null
        playlist = null
        collectionSongs = emptyList()
        collectionError = ""
        collectionLoading = false
    }

    fun goBack() {
        when {
            coverSong != null -> coverSong = null
            lyricsOpen -> lyricsOpen = false
            playerOpen -> playerOpen = false
            searchOpen -> closeSearch()
            chart != null || playlist != null -> closeCollection()
            else -> backOwner?.onBackPressedDispatcher?.onBackPressed()
        }
    }

    fun withRecent(song: MusicHubKit.Song) {
        val next = (listOf(song) + recent.filter { !sameSong(it, song) }).take(30)
        recent = next
        saveSongList(prefs, "recent", next)
    }

    fun toggleFavorite(song: MusicHubKit.Song) {
        val exists = favorites.any { sameSong(it, song) }
        val next = if (exists) favorites.filterNot { sameSong(it, song) } else listOf(song) + favorites
        favorites = next
        saveSongList(prefs, "favorites", next)
    }

    fun startDownload(song: MusicHubKit.Song) {
        if (downloading.isNotBlank()) {
            error = "正在下载「$downloading」，请稍候"
            return
        }
        scope.launch {
            downloading = song.name
            downloadPercent = -1
            val resolved = withContext(Dispatchers.IO) {
                runCatching { MusicHubKit.resolve(song, quality, sourceMode) }.getOrNull()
            }
            if (resolved == null) {
                downloading = ""
                error = MusicHubKit.RESOLVE_FAIL
                return@launch
            }
            val url = resolved.first
            val ext = MusicDownloader.extFor(url)
            val displayName = MusicDownloader.sanitizeName(
                song.artist + " - " + song.name, "music_${song.rid}",
            ) + "." + ext
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    MusicDownloader.download(
                        context = context,
                        url = url,
                        displayName = displayName,
                        mime = MusicDownloader.mimeFor(ext),
                        title = song.name,
                        artist = song.artist,
                    ) { done, total ->
                        if (total > 0) {
                            val pct = ((done * 100) / total).toInt().coerceIn(0, 100)
                            scope.launch(Dispatchers.Main) { downloadPercent = pct }
                        }
                    }
                }
            }
            downloading = ""
            downloadPercent = -1
            result.onSuccess {
                val next = (listOf(song) + downloads.filterNot { sameSong(it, song) }).take(100)
                downloads = next
                saveSongList(prefs, "downloads", next)
                Toast.makeText(context, "已下载：${song.name}", Toast.LENGTH_SHORT).show()
            }.onFailure {
                error = "下载失败：${it.message ?: "请检查网络后重试"}"
            }
        }
    }

    val storagePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val song = pendingDownload
        pendingDownload = null
        if (granted && song != null) startDownload(song)
        else if (song != null) error = "下载失败：需要存储权限才能保存到 Music"
    }

    fun download(song: MusicHubKit.Song) {
        if (downloading.isNotBlank()) {
            Toast.makeText(context, "正在下载「$downloading」，请稍候", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = song
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        startDownload(song)
    }

    fun runSearch(term: String) {
        val kw = term.trim()
        searchTerm = kw
        if (kw.isEmpty()) {
            searchSongs = emptyList()
            searchError = ""
            searchLoading = false
            return
        }
        searchLoading = true
        searchError = ""
        scope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { MusicHubKit.search(kw, 40) } }
            searchLoading = false
            res.onSuccess { searchSongs = it }.onFailure {
                searchSongs = emptyList()
                searchError = MusicHubKit.CONNECT_FAIL
            }
        }
    }

    suspend fun playAt(index: Int, list: List<MusicHubKit.Song>, only: String) {
        val song = list.getOrNull(index) ?: return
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
        queue = list
        queueIndex = index
        positionMs = 0L
        durationMs = 0L
        actualBr = resolved.second
        activeSource = resolved.third
        attempts = 0
        nowSong = song
        coverPic = song.pic
        withRecent(song)
    }

    fun togglePlay() {
        if (playing) player.pause() else player.play()
    }

    fun randomIndex(): Int {
        if (queue.size <= 1) return queueIndex
        var n = (0 until queue.size).random()
        if (n == queueIndex) n = (n + 1) % queue.size
        return n
    }

    fun playPrev() {
        val target = if (shuffle) randomIndex() else queueIndex - 1
        scope.launch { if (target in queue.indices && target != queueIndex) playAt(target, queue, sourceMode) }
    }

    fun playNext() {
        val target = if (shuffle) randomIndex() else queueIndex + 1
        scope.launch { if (target in queue.indices && target != queueIndex) playAt(target, queue, sourceMode) }
    }

    // ---- 播放器监听 ----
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

    // ---- 状态栏图标颜色：亮色页面深色图标，播放页/歌词页深色背景白色图标 ----
    val darkChrome = playerOpen || lyricsOpen
    DisposableEffect(darkChrome) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = !darkChrome
            controller.isAppearanceLightNavigationBars = !darkChrome
        }
        onDispose {
            if (controller != null && prevStatus != null) controller.isAppearanceLightStatusBars = prevStatus
            if (controller != null && prevNav != null) controller.isAppearanceLightNavigationBars = prevNav
        }
    }

    BackHandler(
        enabled = coverSong != null || lyricsOpen || playerOpen || searchOpen || chart != null || playlist != null,
    ) { goBack() }

    LaunchedEffect(error) {
        if (error.isNotBlank()) {
            delay(3500)
            error = ""
        }
    }

    // 首页榜单：先用缓存立刻展示封面与前三首，过期再后台刷新
    LaunchedEffect(homeTick) {
        if (chartTop.isEmpty()) homeLoading = true
        val map = withContext(Dispatchers.IO) {
            runCatching {
                if (homeTick > 0 || MusicHubKit.HomeCache.needsRefresh(context)) {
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

    // 榜单 / 歌单歌曲
    LaunchedEffect(chart, playlist, reload) {
        val kw = chart?.keyword ?: playlist?.keyword ?: return@LaunchedEffect
        collectionLoading = true
        collectionError = ""
        collectionSongs = emptyList()
        val res = withContext(Dispatchers.IO) { runCatching { MusicHubKit.search(kw, 40) } }
        collectionLoading = false
        res.onSuccess { collectionSongs = it }.onFailure { collectionError = MusicHubKit.CONNECT_FAIL }
    }

    // 当前歌曲的歌词与封面
    LaunchedEffect(nowSong) {
        val song = nowSong ?: return@LaunchedEffect
        lyrics = emptyList()
        lyricsLoading = true
        val found = withContext(Dispatchers.IO) {
            runCatching { MusicHubKit.findLyrics(song) }.getOrDefault(emptyList())
        }
        if (nowSong == song) {
            lyrics = found
            lyricsLoading = false
        }
    }
    LaunchedEffect(nowSong) {
        val song = nowSong ?: return@LaunchedEffect
        if (coverPic.isBlank()) {
            val c = withContext(Dispatchers.IO) {
                runCatching { MusicHubKit.findCover(song) }.getOrDefault("")
            }
            if (coverPic.isBlank() && nowSong == song) coverPic = c
        }
    }

    LaunchedEffect(endedTick) {
        if (endedTick > 0 && queueIndex in queue.indices) {
            if (repeatOne) {
                player.seekTo(0L)
                player.play()
            } else {
                val next = if (shuffle) randomIndex() else (queueIndex + 1) % queue.size
                if (next in queue.indices) playAt(next, queue, sourceMode)
            }
        }
    }

    // 播放出错：自动换下一个音源重试，最多两次
    LaunchedEffect(errorTick) {
        if (errorTick <= 0) return@LaunchedEffect
        val next = MusicHubKit.nextSource(activeSource)
        if (next != null && attempts < 2 && queueIndex >= 0) {
            attempts++
            playAt(queueIndex, queue, next.code)
        } else {
            error = MusicHubKit.RESOLVE_FAIL
        }
    }

    val inCollection = chart != null || playlist != null

    fun openSearch() {
        searchOpen = true
        searchTerm = ""
        keyword = ""
        searchSongs = emptyList()
        searchError = ""
        searchLoading = false
    }

    Box(Modifier.fillMaxSize().background(HubColors.Bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            if (searchOpen) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(searchOpen) {
                    delay(160)
                    runCatching { focus.requestFocus() }
                }
                Row(
                    Modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { closeSearch() }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回",
                            tint = HubColors.Ink, modifier = Modifier.size(23.dp),
                        )
                    }
                    BasicTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        modifier = Modifier.weight(1f).focusRequester(focus),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Medium, color = HubColors.Ink),
                        cursorBrush = SolidColor(HubColors.Leaf),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch(keyword) }),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (keyword.isEmpty()) {
                                    Text("搜索歌曲 / 歌手", fontSize = 18.sp, color = HubColors.InkFaint)
                                }
                                inner()
                            }
                        },
                    )
                    if (keyword.isNotEmpty()) {
                        IconButton(onClick = { keyword = "" }) {
                            Icon(
                                Icons.Rounded.Close, contentDescription = "清空",
                                tint = HubColors.InkSoft, modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    IconButton(onClick = { runSearch(keyword) }) {
                        Icon(
                            Icons.Rounded.Search, contentDescription = "搜索",
                            tint = HubColors.Ink, modifier = Modifier.size(23.dp),
                        )
                    }
                }
            } else {
                val title = when {
                    chart != null -> chart?.title ?: MusicHubKit.TITLE
                    playlist != null -> playlist?.title ?: MusicHubKit.TITLE
                    else -> MusicHubKit.TITLE
                }
                HubTopBar(title = title, onBack = { goBack() }, onSearch = { openSearch() })
            }

            // 内容区
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    searchOpen -> {
                        Column(Modifier.fillMaxSize()) {
                            if (searchTerm.isNotBlank()) {
                                Text(
                                    "“$searchTerm”的搜索结果",
                                    Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                                    fontSize = 13.sp, color = HubColors.InkSoft,
                                )
                            }
                            when {
                                searchTerm.isBlank() -> HubEmptyState(
                                    Icons.Rounded.Search, "搜索音乐", "输入歌名或歌手，按回车或点右侧放大镜开始搜索",
                                )
                                searchLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = HubColors.Leaf)
                                }
                                searchError.isNotBlank() -> Column(
                                    Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(searchError, color = HubColors.InkSoft, fontSize = 13.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "重试",
                                        Modifier.clip(RoundedCornerShape(14.dp)).background(HubColors.LeafSoft)
                                            .clickable { runSearch(searchTerm) }
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        color = HubColors.Leaf, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                searchSongs.isEmpty() -> Box(
                                    Modifier.fillMaxSize(), contentAlignment = Alignment.Center,
                                ) {
                                    Text(MusicHubKit.EMPTY, color = HubColors.InkSoft, fontSize = 13.sp)
                                }
                                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 84.dp)) {
                                    itemsIndexed(searchSongs) { i, s ->
                                        HubSongRow(
                                            song = s,
                                            isCurrent = nowSong?.let { sameSong(it, s) } == true,
                                            isPlaying = playing,
                                            isFavorite = favorites.any { sameSong(it, s) },
                                            onClick = { scope.launch { playAt(i, searchSongs, sourceMode) } },
                                            onToggleFavorite = { toggleFavorite(s) },
                                            onViewCover = { coverSong = s },
                                            onDownload = { download(s) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    inCollection -> {
                        Column(Modifier.fillMaxSize()) {
                            val first = collectionSongs.firstOrNull()
                            val tint = chart?.tint ?: playlist?.tint ?: HubColors.CardBeige
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HubCover(first?.pic.orEmpty(), 84.dp, 18.dp, fallbackTint = tint)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        chart?.title ?: playlist?.title.orEmpty(),
                                        fontSize = 19.sp, fontWeight = FontWeight.Bold, color = HubColors.Ink,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (collectionLoading) "加载中…" else "共 ${collectionSongs.size} 首",
                                        fontSize = 12.sp, color = HubColors.InkSoft,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        Modifier.clip(RoundedCornerShape(16.dp)).background(HubColors.Leaf)
                                            .clickable {
                                                if (collectionSongs.isNotEmpty()) {
                                                    scope.launch { playAt(0, collectionSongs, sourceMode) }
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow, contentDescription = null,
                                            tint = Color.White, modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("播放全部", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            when {
                                collectionLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = HubColors.Leaf)
                                }
                                collectionError.isNotBlank() -> Column(
                                    Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(collectionError, color = HubColors.InkSoft, fontSize = 13.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "重试",
                                        Modifier.clip(RoundedCornerShape(14.dp)).background(HubColors.LeafSoft)
                                            .clickable { reload++ }
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        color = HubColors.Leaf, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                collectionSongs.isEmpty() -> Box(
                                    Modifier.fillMaxSize(), contentAlignment = Alignment.Center,
                                ) {
                                    Text(MusicHubKit.EMPTY, color = HubColors.InkSoft, fontSize = 13.sp)
                                }
                                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 84.dp)) {
                                    itemsIndexed(collectionSongs) { i, s ->
                                        HubSongRow(
                                            song = s,
                                            isCurrent = nowSong?.let { sameSong(it, s) } == true,
                                            isPlaying = playing,
                                            isFavorite = favorites.any { sameSong(it, s) },
                                            onClick = { scope.launch { playAt(i, collectionSongs, sourceMode) } },
                                            onToggleFavorite = { toggleFavorite(s) },
                                            onViewCover = { coverSong = s },
                                            onDownload = { download(s) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    tab == 0 -> {
                        // 推荐：排行榜 + 推荐歌单
                        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 84.dp)) {
                            item {
                                HubSectionHeader("排行榜", Icons.Rounded.BarChart) {
                                    closeCollection()
                                    chart = CHARTS[0]
                                }
                            }
                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(CHARTS) { c ->
                                        HubChartCard(c, chartTop[c.keyword].orEmpty(), homeLoading) {
                                            closeCollection()
                                            chart = c
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(6.dp)) }
                            item {
                                HubSectionHeader("推荐歌单", Icons.AutoMirrored.Rounded.QueueMusic) {
                                    closeCollection()
                                    playlist = PLAYLISTS[0]
                                }
                            }
                            item {
                                Column(Modifier.padding(horizontal = 16.dp)) {
                                    PLAYLISTS.chunked(3).forEach { row ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(bottom = 14.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            row.forEach { p ->
                                                HubPlaylistCard(
                                                    p = p,
                                                    cover = chartTop[p.keyword]?.firstOrNull()?.pic.orEmpty(),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    closeCollection()
                                                    playlist = p
                                                }
                                            }
                                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(10.dp)) }
                        }
                    }
                    tab == 1 -> {
                        if (favorites.isEmpty()) {
                            HubEmptyState(
                                Icons.Rounded.FavoriteBorder, "还没有收藏歌曲",
                                "在歌曲右侧点爱心，或在播放页点收藏，就会出现在这里",
                            )
                        } else {
                            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 84.dp)) {
                                itemsIndexed(favorites) { i, s ->
                                    HubSongRow(
                                        song = s,
                                        isCurrent = nowSong?.let { sameSong(it, s) } == true,
                                        isPlaying = playing,
                                        isFavorite = true,
                                        onClick = { scope.launch { playAt(i, favorites, sourceMode) } },
                                        onToggleFavorite = { toggleFavorite(s) },
                                        onViewCover = { coverSong = s },
                                        onDownload = { download(s) },
                                    )
                                }
                            }
                        }
                    }
                    tab == 2 -> {
                        if (recent.isEmpty()) {
                            HubEmptyState(Icons.Rounded.History, "还没有播放记录", "播放过的歌曲会出现在这里")
                        } else {
                            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 84.dp)) {
                                itemsIndexed(recent) { i, s ->
                                    HubSongRow(
                                        song = s,
                                        isCurrent = nowSong?.let { sameSong(it, s) } == true,
                                        isPlaying = playing,
                                        isFavorite = favorites.any { sameSong(it, s) },
                                        onClick = { scope.launch { playAt(i, recent, sourceMode) } },
                                        onToggleFavorite = { toggleFavorite(s) },
                                        onViewCover = { coverSong = s },
                                        onDownload = { download(s) },
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Column(Modifier.fillMaxSize()) {
                            if (downloading.isNotBlank()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(
                                        Modifier.size(14.dp), color = HubColors.Leaf, strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (downloadPercent >= 0) "正在下载：$downloading · $downloadPercent%"
                                        else "正在解析下载地址：$downloading…",
                                        fontSize = 12.sp, color = HubColors.InkSoft,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (downloads.isEmpty() && downloading.isBlank()) {
                                HubEmptyState(
                                    Icons.Rounded.Download, "暂无下载歌曲",
                                    "在歌曲右侧菜单点「下载歌曲」，文件会保存到 Music/大肥鱼工具箱",
                                )
                            } else if (downloads.isNotEmpty()) {
                                LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 84.dp)) {
                                    item {
                                        Text(
                                            "保存位置：Music/大肥鱼工具箱",
                                            Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                            fontSize = 12.sp, color = HubColors.InkSoft,
                                        )
                                    }
                                    items(downloads) { s ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            HubCover(s.pic, 48.dp, 12.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    s.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold,
                                                    color = HubColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    s.artist, fontSize = 11.5.sp, color = HubColors.InkSoft,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Box(
                                                Modifier.clip(RoundedCornerShape(8.dp)).background(HubColors.LeafSoft)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Text("已下载", fontSize = 10.sp, color = HubColors.Leaf, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 错误提示 / 首次解析提示
            if (error.isNotBlank()) {
                Box(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFE9E6))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(error, color = Color(0xFFB3362C), fontSize = 12.sp)
                }
            }
            if (resolving && nowSong == null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(14.dp), color = HubColors.Leaf, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(MusicHubKit.RESOLVING, color = HubColors.InkSoft, fontSize = 12.sp)
                }
            }

            // 底部迷你播放条
            nowSong?.let { s ->
                HubMiniPlayer(
                    song = s,
                    cover = coverPic,
                    playing = playing,
                    resolving = resolving,
                    onClick = { playerOpen = true },
                    onToggle = { togglePlay() },
                    onNext = { playNext() },
                )
            }

            if (!searchOpen && !inCollection) {
                HubBottomBar(tab) { tab = it }
            } else {
                Spacer(Modifier.navigationBarsPadding())
            }
        }

        // 播放页
        if (playerOpen && nowSong != null) {
            val s = nowSong!!
            MusicPlayerOverlay(
                song = s,
                cover = coverPic,
                sourceLabel = activeSource,
                brLabel = if (actualBr > 0) MusicHubKit.brLabel(actualBr) else "",
                qualityLabel = MusicHubKit.qualityOf(quality).label,
                playing = playing,
                positionMs = positionMs,
                durationMs = durationMs,
                favorite = favorites.any { sameSong(it, s) },
                nextTitle = if (shuffle) "随机播放" else queue.getOrNull(queueIndex + 1)?.name.orEmpty(),
                queueSize = queue.size,
                shuffle = shuffle,
                repeatOne = repeatOne,
                onBack = { playerOpen = false },
                onToggle = { togglePlay() },
                onPrev = { playPrev() },
                onNext = { playNext() },
                onSeek = { fraction ->
                    if (durationMs > 0) {
                        val target = (durationMs * fraction).toLong()
                        player.seekTo(target)
                        positionMs = target
                    }
                },
                onFavorite = { toggleFavorite(s) },
                onCover = { coverSong = s },
                onLyrics = { lyricsOpen = true },
                onQueue = { sheet = "queue" },
                onQuality = { sheet = "quality" },
                onSource = { sheet = "source" },
                onShuffle = {
                    shuffle = !shuffle
                    prefs.edit().putBoolean("shuffle", shuffle).apply()
                },
                onRepeat = {
                    repeatOne = !repeatOne
                    prefs.edit().putBoolean("repeat_one", repeatOne).apply()
                },
            )
        }

        // 歌词页
        if (lyricsOpen && nowSong != null) {
            val s = nowSong!!
            MusicLyricsOverlay(
                song = s,
                cover = coverPic,
                sourceLabel = activeSource,
                lyrics = lyrics,
                loading = lyricsLoading,
                positionMs = positionMs,
                favorite = favorites.any { sameSong(it, s) },
                onFavorite = { toggleFavorite(s) },
                onBack = { lyricsOpen = false },
                onSeekTo = { ms ->
                    player.seekTo(ms)
                    positionMs = ms
                },
            )
        }
    }

    // 底部弹层：音质 / 音源 / 播放列表
    if (sheet == "quality") {
        HubSheet("音质", { sheet = "" }) {
            MusicHubKit.QUALITIES.forEach { q ->
                HubSheetOption(
                    title = q.label,
                    subtitle = qualityDesc(q.code),
                    selected = quality == q.code,
                    onClick = {
                        quality = q.code
                        prefs.edit().putString("quality", q.code).apply()
                        sheet = ""
                    },
                )
            }
        }
    }
    if (sheet == "source") {
        HubSheet("音源", { sheet = "" }) {
            HubSheetOption(
                title = "自动",
                subtitle = "按音质自动挑源：无损优先 Meting 1，标准/高品质优先长青，失败依次降级",
                selected = sourceMode == "auto",
                onClick = {
                    sourceMode = "auto"
                    prefs.edit().putString("source", "auto").apply()
                    sheet = ""
                },
            )
            MusicHubKit.SOURCES.forEach { s ->
                HubSheetOption(
                    title = s.label,
                    subtitle = sourceDesc(s.code),
                    selected = sourceMode == s.code,
                    onClick = {
                        sourceMode = s.code
                        prefs.edit().putString("source", s.code).apply()
                        sheet = ""
                    },
                )
            }
        }
    }
    if (sheet == "queue") {
        HubSheet("播放列表（${queue.size}）", { sheet = "" }) {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                itemsIndexed(queue) { i, s ->
                    val cur = i == queueIndex
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                sheet = ""
                                scope.launch { playAt(i, queue, sourceMode) }
                            }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HubCover(s.pic, 40.dp, 10.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                s.name, fontSize = 14.sp,
                                fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal,
                                color = if (cur) HubColors.Coral else HubColors.Ink,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                s.artist, fontSize = 11.sp, color = HubColors.InkSoft,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (cur) {
                            Text("播放中", fontSize = 10.sp, color = HubColors.Coral)
                        }
                    }
                }
            }
        }
    }

    coverSong?.let { s ->
        HubCoverDialog(
            cover = if (nowSong?.let { sameSong(it, s) } == true) coverPic.ifBlank { s.pic } else s.pic,
            title = s.name,
            artist = listOf(s.artist, s.album).filter { it.isNotBlank() }.joinToString(" · "),
            onDismiss = { coverSong = null },
        )
    }
}
