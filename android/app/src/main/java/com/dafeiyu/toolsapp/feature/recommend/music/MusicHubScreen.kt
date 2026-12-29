package com.dafeiyu.toolsapp.feature.recommend.music

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.dafeiyu.toolsapp.ui.shell.LocalAppDark
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

// ---------------------------------------------------------------- JSON 小工具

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

private fun parseStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())
}

private fun saveStringList(prefs: SharedPreferences, key: String, list: List<String>) {
    val arr = JSONArray()
    list.forEach { arr.put(it) }
    prefs.edit().putString(key, arr.toString()).apply()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun sameSong(a: MusicHubKit.Song, b: MusicHubKit.Song): Boolean = a.rid == b.rid && a.name == b.name

private fun totalMinutes(songs: List<MusicHubKit.Song>): Int = (songs.sumOf { it.duration } / 60).coerceAtLeast(0)

// ---------------------------------------------------------------- 页面与本地歌单

private sealed interface HubPage {
    object Home : HubPage
    object Charts : HubPage
    data class ChartDetail(val chart: Chart) : HubPage
    object Plaza : HubPage
    data class PlaylistDetail(val pl: Playlist) : HubPage
    object Artists : HubPage
    data class ArtistDetail(val artist: ArtistDirectory.Entry) : HubPage
    object Recent : HubPage
    object Favorites : HubPage
    object MyPlaylists : HubPage
    data class LocalPlaylistPage(val id: String) : HubPage
    object Downloads : HubPage
    object Search : HubPage
    object Sources : HubPage
}

private data class LocalPlaylist(
    val id: String,
    val name: String,
    val songs: List<MusicHubKit.Song>,
)

private fun parseLocalPlaylists(raw: String?): List<LocalPlaylist> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val songs = o.optJSONArray("songs")?.let { sa ->
                (0 until sa.length()).mapNotNull { j -> sa.optJSONObject(j)?.let(::songFromJson) }
            }.orEmpty()
            LocalPlaylist(o.optString("id"), o.optString("name").ifBlank { "我的歌单" }, songs)
        }
    }.getOrDefault(emptyList())
}

private fun localPlaylistsJson(list: List<LocalPlaylist>): String {
    val arr = JSONArray()
    list.forEach { pl ->
        arr.put(
            JSONObject().apply {
                put("id", pl.id)
                put("name", pl.name)
                put("songs", JSONArray().apply { pl.songs.forEach { put(songToJson(it)) } })
            },
        )
    }
    return arr.toString()
}

/** 记录某一路播放器当前预载/装载的曲目，用于切歌时直接复用已缓冲的播放器。 */
private data class LoadedSlot(
    val key: String,
    val quality: String,
    val only: String,
    val br: Int,
    val sourceLabel: String,
    val readyAt: Long,
)

/** 列表页通用的行回调，避免把 5 个 lambda 逐页传递。 */
private class RowHandlers(
    val onPlayAt: (List<MusicHubKit.Song>, Int) -> Unit,
    val onFavorite: (MusicHubKit.Song) -> Unit,
    val onCover: (MusicHubKit.Song) -> Unit,
    val onDownload: (MusicHubKit.Song) -> Unit,
    val onAddPlaylist: (MusicHubKit.Song) -> Unit,
)

// ---------------------------------------------------------------- 主屏幕

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun MusicHubScreen() {
    val context = LocalContext.current
    val appDark = LocalAppDark.current
    androidx.compose.runtime.SideEffect { HubColors.applyLight(!appDark) }
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("music_hub", 0) }
    val view = LocalView.current
    val backOwner = LocalOnBackPressedDispatcherOwner.current

    // 页面栈（首页在栈底）
    val stack = remember { mutableStateListOf<HubPage>(HubPage.Home) }
    val page = stack.last()
    var forward by remember { mutableStateOf(true) }

    var quality by remember { mutableStateOf(prefs.getString("quality", "320k") ?: "320k") }
    var sourceMode by remember {
        val saved = prefs.getString("source", "auto") ?: "auto"
        mutableStateOf(if (saved == "auto" || MusicHubKit.SOURCES.any { it.code == saved } || saved == "lx" || saved == "mf") saved else "auto")
    }
    var lxLabel by remember {
        val has = LxSourceStore.hasScript(context)
        mutableStateOf(if (has) LxSourceStore.label(context) else "")
    }
    var mfLabel by remember {
        val has = MusicFreeSourceStore.hasScript(context)
        mutableStateOf(if (has) MusicFreeSourceStore.label(context) else "")
    }
    // 进入音乐工具时，若已导入洛雪 / MusicFree 脚本则后台加载到运行时
    LaunchedEffect(Unit) {
        if (LxSourceStore.hasScript(context)) {
            withContext(Dispatchers.IO) { LxSourceStore.ensureLoaded(context) }
        }
        if (MusicFreeSourceStore.hasScript(context)) {
            withContext(Dispatchers.IO) { MusicFreeSourceStore.ensureLoaded(context) }
        }
    }
    var showLxImport by remember { mutableStateOf(false) }
    var showMfImport by remember { mutableStateOf(false) }

    // 首页数据 / 个人数据
    var chartTop by remember { mutableStateOf(MusicHubKit.HomeCache.load(context)) }
    var homeLoading by remember { mutableStateOf(chartTop.isEmpty()) }
    var homeTick by remember { mutableIntStateOf(0) }
    var recent by remember { mutableStateOf(parseSongList(prefs.getString("recent", ""))) }
    var favorites by remember { mutableStateOf(parseSongList(prefs.getString("favorites", ""))) }
    var downloads by remember { mutableStateOf(parseSongList(prefs.getString("downloads", ""))) }
    var localPls by remember { mutableStateOf(parseLocalPlaylists(prefs.getString("my_playlists", ""))) }
    var searchHistory by remember { mutableStateOf(parseStringList(prefs.getString("search_history", ""))) }
    var downloading by remember { mutableStateOf("") }
    var downloadPercent by remember { mutableIntStateOf(-1) }
    var pendingDownload by remember { mutableStateOf<MusicHubKit.Song?>(null) }
    var addTarget by remember { mutableStateOf<MusicHubKit.Song?>(null) }

    // 榜单 / 歌单 / 歌手 详情数据
    var colSongs by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }
    var colLoading by remember { mutableStateOf(false) }
    var colError by remember { mutableStateOf("") }
    var colReload by remember { mutableIntStateOf(0) }
    var artistDesc by remember { mutableStateOf("") }

    // 搜索
    var searchKeyword by remember { mutableStateOf("") }
    var searchTerm by remember { mutableStateOf("") }
    var searchSongs by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }

    // 播放状态：三路 ExoPlayer 分别轮转当前曲目 / 上一首预载 / 下一首预载，
    // 点上一首、下一首直接切到已缓冲好的播放器，不再重新解析与等待缓冲。
    val mediaSourceFactory = remember {
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(NewsNet.UA_MOBILE)
            .setAllowCrossProtocolRedirects(true)
        DefaultMediaSourceFactory(dataSource)
    }
    val players = remember {
        List(3) {
            // LoadControl 带状态，必须每一路独立创建
            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(15_000, 30_000, 800, 1_200)
                .build()
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .build()
        }
    }
    var activePlayer by remember { mutableIntStateOf(0) }
    fun mainPlayer(): ExoPlayer = players[activePlayer]
    var playing by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf<List<MusicHubKit.Song>>(emptyList()) }
    var queueIndex by remember { mutableIntStateOf(-1) }
    var resolving by remember { mutableStateOf(false) }
    var switchJob by remember { mutableStateOf<Job?>(null) }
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
    var karaoke by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var sleepMenuOpen by remember { mutableStateOf(false) }
    var coverSong by remember { mutableStateOf<MusicHubKit.Song?>(null) }
    var error by remember { mutableStateOf("") }
    var speed by remember { mutableFloatStateOf(1f) }
    var sleepEndAt by remember { mutableLongStateOf(0L) }
    var sleepNow by remember { mutableLongStateOf(0L) }
    var playToken by remember { mutableIntStateOf(0) }
    var preloadJob by remember { mutableStateOf<Job?>(null) }
    var preloadGen by remember { mutableIntStateOf(0) }
    var plannedNextIndex by remember { mutableIntStateOf(-1) }
    val slotMeta = remember { arrayOfNulls<LoadedSlot>(3) }
    val sleepLabel = if (sleepEndAt > sleepNow) "${((sleepEndAt - sleepNow + 59_999) / 60_000).toInt()}分" else ""
    val speedText = String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.') + "x"

    fun songKey(song: MusicHubKit.Song): String = "${song.rid}|${song.urlId}"
    fun mediaItemFor(song: MusicHubKit.Song, url: String): MediaItem = MediaItem.Builder()
        .setUri(url)
        .setMediaId(song.rid.toString())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(song.name)
                .setArtist(song.artist)
                .build(),
        )
        .build()

    /** 找出已经预载并缓冲好目标曲目的播放器，可直接切换出声。 */
    fun preloadedSlotFor(index: Int, list: List<MusicHubKit.Song>, qualityCode: String, only: String): Int? {
        val song = list.getOrNull(index) ?: return null
        val key = songKey(song)
        return (0 until players.size).firstOrNull { i ->
            if (i == activePlayer) return@firstOrNull false
            val m = slotMeta[i] ?: return@firstOrNull false
            val p = players[i]
            m.key == key && m.quality == qualityCode && m.only == only &&
                System.currentTimeMillis() - m.readyAt < 4 * 60_000L &&
                p.mediaItemCount > 0 && p.playerError == null
        }
    }

    LaunchedEffect(sleepEndAt) {
        if (sleepEndAt <= 0L) return@LaunchedEffect
        while (true) {
            val remain = sleepEndAt - System.currentTimeMillis()
            if (remain <= 0L) {
                mainPlayer().pause()
                playing = false
                sleepEndAt = 0L
                sleepNow = 0L
                Toast.makeText(context, "睡眠定时已到，已暂停播放", Toast.LENGTH_SHORT).show()
                break
            }
            sleepNow = System.currentTimeMillis()
            delay(minOf(10_000L, remain))
        }
    }

    fun push(p: HubPage) {
        forward = true
        stack.add(p)
    }

    fun pop() {
        if (stack.size > 1) {
            forward = false
            stack.removeAt(stack.lastIndex)
        }
    }

    fun resetToHome() {
        if (stack.size > 1) {
            forward = false
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
        }
    }

    fun goBack() {
        when {
            coverSong != null -> coverSong = null
            speedMenuOpen -> speedMenuOpen = false
            sleepMenuOpen -> sleepMenuOpen = false
            lyricsOpen -> lyricsOpen = false
            playerOpen -> playerOpen = false
            queueOpen -> queueOpen = false
            stack.size > 1 -> pop()
            else -> backOwner?.onBackPressedDispatcher?.onBackPressed()
        }
    }

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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

    fun favoriteAll(songs: List<MusicHubKit.Song>) {
        if (songs.isEmpty()) return
        val added = songs.filter { s -> favorites.none { sameSong(it, s) } }
        if (added.isEmpty()) {
            toast("这些歌曲已经都在收藏里了")
            return
        }
        val next = added + favorites
        favorites = next
        saveSongList(prefs, "favorites", next)
        toast("已收藏 ${added.size} 首歌曲")
    }

    fun saveLocalPls(list: List<LocalPlaylist>) {
        localPls = list
        prefs.edit().putString("my_playlists", localPlaylistsJson(list)).apply()
    }

    fun createPlaylist(song: MusicHubKit.Song?): LocalPlaylist {
        var n = localPls.size + 1
        while (localPls.any { it.name == "我的歌单 $n" }) n++
        val pl = LocalPlaylist(
            id = System.currentTimeMillis().toString(),
            name = "我的歌单 $n",
            songs = if (song != null) listOf(song) else emptyList(),
        )
        saveLocalPls(localPls + pl)
        return pl
    }

    fun addToPlaylist(plId: String, song: MusicHubKit.Song) {
        saveLocalPls(
            localPls.map { pl ->
                if (pl.id == plId && pl.songs.none { sameSong(it, song) }) pl.copy(songs = pl.songs + song) else pl
            },
        )
    }

    fun startDownload(song: MusicHubKit.Song) {
        if (downloading.isNotBlank()) {
            toast("正在下载「$downloading」，请稍候")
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
                toast("这首歌暂时没有可用音源，换一首试试")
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
                toast("已下载：${song.name}")
            }.onFailure {
                toast("下载失败：${it.message ?: "请检查网络后重试"}")
            }
        }
    }

    val storagePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val song = pendingDownload
        pendingDownload = null
        if (granted && song != null) startDownload(song)
        else if (song != null) toast("下载失败：需要存储权限才能保存到 Music")
    }

    fun download(song: MusicHubKit.Song) {
        if (downloading.isNotBlank()) {
            toast("正在下载「$downloading」，请稍候")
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

    fun openSearch() {
        searchKeyword = ""
        searchTerm = ""
        searchSongs = emptyList()
        searchError = ""
        searchLoading = false
        push(HubPage.Search)
    }

    fun runSearch(term: String) {
        val kw = term.trim()
        if (kw.isEmpty()) return
        searchKeyword = kw
        searchTerm = kw
        searchLoading = true
        searchError = ""
        val hist = (listOf(kw) + searchHistory.filterNot { it == kw }).take(12)
        searchHistory = hist
        saveStringList(prefs, "search_history", hist)
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    if (sourceMode == "mf" && MusicFreeRuntime.isLoaded()) {
                        MusicHubKit.searchMusicFree(kw, 40)
                    } else {
                        MusicHubKit.search(kw, 40)
                    }
                }
            }
            if (searchTerm != kw) return@launch
            searchLoading = false
            res.onSuccess { searchSongs = it }.onFailure {
                searchSongs = emptyList()
                searchError = MusicHubKit.CONNECT_FAIL
            }
        }
    }

    fun randomIndex(): Int {
        if (queue.size <= 1) return queueIndex
        var n = (0 until queue.size).random()
        if (n == queueIndex) n = (n + 1) % queue.size
        return n
    }

    /** 后台把上一首/下一首预载进另两路播放器并缓冲好，切歌时直接切换出声。 */
    fun warmNeighbors(index: Int, list: List<MusicHubKit.Song>, only: String) {
        preloadJob?.cancel()
        val gen = ++preloadGen
        if (list.size <= 1) return
        val qualityCode = quality
        val targets = mutableListOf<Pair<Int, Int>>()
        val taken = mutableSetOf(activePlayer)
        val candidates = buildList {
            if (shuffle) {
                val nextIdx = plannedNextIndex.takeIf { it in list.indices && it != index }
                    ?: randomIndex()
                plannedNextIndex = nextIdx
                add(nextIdx)
            } else {
                if (index + 1 in list.indices) add(index + 1)
                if (index - 1 in list.indices) add(index - 1)
            }
        }
        for (i in candidates) {
            preloadedSlotFor(i, list, qualityCode, only)?.let { taken.add(it) }
        }
        for (i in candidates) {
            if (preloadedSlotFor(i, list, qualityCode, only) != null) continue
            val slot = (0 until players.size).firstOrNull { it !in taken } ?: continue
            taken.add(slot)
            targets.add(i to slot)
        }
        if (targets.isEmpty()) return
        preloadJob = scope.launch {
            val results = coroutineScope {
                targets.map { (trackIdx, slot) ->
                    val song = list.getOrNull(trackIdx)
                    async<Pair<Pair<Int, Int>, Triple<String, Int, String>?>>(Dispatchers.IO) {
                        val resolved = if (song != null) {
                            runCatching { MusicHubKit.resolveFast(song, qualityCode, only) }.getOrNull()
                        } else null
                        (trackIdx to slot) to resolved
                    }
                }.awaitAll()
            }
            if (gen != preloadGen) return@launch
            results.forEach { (pos, resolved) ->
                val (trackIdx, slot) = pos
                val song = list.getOrNull(trackIdx) ?: return@forEach
                if (resolved == null || slot == activePlayer) return@forEach
                val p = players[slot]
                val ok = runCatching {
                    p.pause()
                    p.stop()
                    p.setMediaItem(mediaItemFor(song, resolved.first), 0L)
                    p.playWhenReady = false
                    p.prepare()
                }.isSuccess
                if (ok) {
                    slotMeta[slot] = LoadedSlot(
                        key = songKey(song),
                        quality = qualityCode,
                        only = only,
                        br = resolved.second,
                        sourceLabel = resolved.third,
                        readyAt = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    suspend fun playAt(index: Int, list: List<MusicHubKit.Song>, only: String) {
        val song = list.getOrNull(index) ?: return
        val token = ++playToken
        val qualityCode = quality
        val oldActive = activePlayer
        val oldSong = nowSong
        val oldMeta = slotMeta[oldActive]
        val oldBr = actualBr
        val oldSource = activeSource
        // 先立即切界面，不把点击阻塞在网络解析或缓冲上
        queue = list
        queueIndex = index
        nowSong = song
        coverPic = song.pic
        positionMs = 0L
        durationMs = song.duration.coerceAtLeast(0) * 1000L
        actualBr = 0
        activeSource = ""
        attempts = 0
        withRecent(song)

        // 命中预载：直接换到已缓冲好的那一路播放器，立刻出声
        val hitSlot = preloadedSlotFor(index, list, qualityCode, only)
        if (hitSlot != null) {
            val hitMeta = slotMeta[hitSlot]
            val oldPlayer = players[oldActive]
            oldPlayer.pause()
            if (oldSong != null && oldPlayer.mediaItemCount > 0 && oldPlayer.playerError == null) {
                slotMeta[oldActive] = LoadedSlot(
                    key = songKey(oldSong),
                    quality = oldMeta?.quality ?: qualityCode,
                    only = oldMeta?.only ?: only,
                    br = oldMeta?.br ?: oldBr,
                    sourceLabel = oldMeta?.sourceLabel ?: oldSource,
                    readyAt = System.currentTimeMillis(),
                )
                // 暂停后立刻回到开头在后台重新缓冲，下次再按“上一首/下一首”回来时可以直接出声
                runCatching { oldPlayer.seekTo(0L) }
            }
            activePlayer = hitSlot
            val target = players[hitSlot]
            runCatching {
                target.seekTo(0L)
                target.setPlaybackSpeed(speed)
                target.playWhenReady = true
                target.play()
            }
            actualBr = hitMeta?.br ?: 0
            activeSource = hitMeta?.sourceLabel.orEmpty()
            resolving = false
            if (shuffle) plannedNextIndex = randomIndex()
            warmNeighbors(index, list, only)
            return
        }

        // 未预载：暂停旧曲（保留在另一路里作为上一首），把新曲解析后装进空闲播放器
        val oldPlayer = players[oldActive]
        oldPlayer.pause()
        if (oldSong != null && oldPlayer.mediaItemCount > 0 && oldPlayer.playerError == null) {
            runCatching { oldPlayer.seekTo(0L) }
        }
        resolving = true
        val resolved = withContext(Dispatchers.IO) { MusicHubKit.resolveFast(song, qualityCode, only) }
        if (token != playToken) return
        resolving = false
        if (resolved == null) {
            toast(MusicHubKit.RESOLVE_FAIL)
            return
        }
        if (nowSong != song || queueIndex != index) return
        val loadSlot = (0 until players.size).firstOrNull { it != oldActive } ?: oldActive
        val p = players[loadSlot]
        runCatching {
            p.pause()
            p.stop()
            p.setMediaItem(mediaItemFor(song, resolved.first), 0L)
            p.prepare()
            p.setPlaybackSpeed(speed)
            p.playWhenReady = true
        }
        activePlayer = loadSlot
        slotMeta[loadSlot] = LoadedSlot(
            key = songKey(song),
            quality = qualityCode,
            only = only,
            br = resolved.second,
            sourceLabel = resolved.third,
            readyAt = System.currentTimeMillis(),
        )
        actualBr = resolved.second
        activeSource = resolved.third
        if (shuffle) plannedNextIndex = randomIndex()
        warmNeighbors(index, list, only)
    }

    /** 切歌：只取消旧任务不等待，旧解析结果由 playToken 丢弃，避免连点卡顿。 */
    fun switchTo(index: Int, list: List<MusicHubKit.Song>, only: String) {
        if (index !in list.indices || index == queueIndex) return
        preloadJob?.cancel()
        switchJob?.cancel()
        switchJob = scope.launch { playAt(index, list, only) }
    }

    fun togglePlay() {
        if (nowSong == null) return
        if (playing) mainPlayer().pause() else mainPlayer().play()
    }

    fun playPrev() {
        val target = if (shuffle) randomIndex() else queueIndex - 1
        switchTo(target, queue, sourceMode)
    }

    fun playNext() {
        val target = if (shuffle) {
            plannedNextIndex.takeIf { it in queue.indices && it != queueIndex } ?: randomIndex()
        } else {
            queueIndex + 1
        }
        switchTo(target, queue, sourceMode)
    }

    /** 搜索一个关键词后直接从第 index 首开始播放（首页歌单大卡的播放按钮用）。 */
    fun playKeyword(kw: String, index: Int = 0, thenPlay: Boolean = true) {
        scope.launch {
            resolving = true
            val list = withContext(Dispatchers.IO) {
                runCatching { MusicHubKit.search(kw, 40) }.getOrDefault(emptyList())
            }
            resolving = false
            if (list.isEmpty()) {
                toast(MusicHubKit.EMPTY)
                return@launch
            }
            if (thenPlay) playAt(index.coerceIn(0, list.lastIndex), list, sourceMode)
        }
    }

    fun removeFromQueue(index: Int) {
        if (index !in queue.indices) return
        val wasCurrent = index == queueIndex
        val next = queue.toMutableList().apply { removeAt(index) }
        queue = next
        queueIndex = when {
            next.isEmpty() -> -1
            wasCurrent -> index.coerceAtMost(next.size - 1)
            index < queueIndex -> queueIndex - 1
            else -> queueIndex
        }
    }

    fun moveQueue(from: Int, to: Int) {
        if (from !in queue.indices || to !in queue.indices || from == to) return
        val m = queue.toMutableList()
        val item = m.removeAt(from)
        m.add(to, item)
        queue = m
        queueIndex = when {
            queueIndex == from -> to
            from < queueIndex && to >= queueIndex -> queueIndex - 1
            from > queueIndex && to <= queueIndex -> queueIndex + 1
            else -> queueIndex
        }
    }

    // ---- 播放器监听（三路播放器共用，只认当前在播那一路的状态） ----
    DisposableEffect(Unit) {
        val listeners = players.mapIndexed { idx, pl ->
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (idx != activePlayer) return
                    playing = isPlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (idx != activePlayer) return
                    durationMs = pl.duration.coerceAtLeast(0L)
                    if (playbackState == Player.STATE_ENDED) endedTick++
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    if (idx == activePlayer) errorTick++
                }
            }
            pl.addListener(listener)
            listener
        }
        onDispose {
            players.forEachIndexed { idx, pl ->
                pl.removeListener(listeners[idx])
                pl.release()
            }
        }
    }
    LaunchedEffect(playing) {
        while (playing) {
            val p = mainPlayer()
            positionMs = p.currentPosition.coerceAtLeast(0L)
            durationMs = p.duration.coerceAtLeast(0L)
            delay(500)
        }
    }

    // ---- 整体深色界面：状态栏 / 导航栏一律白色图标 ----
    DisposableEffect(Unit) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null && prevStatus != null) controller.isAppearanceLightStatusBars = prevStatus
            if (controller != null && prevNav != null) controller.isAppearanceLightNavigationBars = prevNav
        }
    }
    // 宿主主题会在进入页面后按应用浅/深色设置一次状态栏图标色，这里再补一次，确保深色音乐页始终是白色图标
    LaunchedEffect(Unit) {
        delay(150)
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        val c = WindowCompat.getInsetsController(window, view)
        c.isAppearanceLightStatusBars = false
        c.isAppearanceLightNavigationBars = false
    }

    BackHandler(
        enabled = coverSong != null || lyricsOpen || playerOpen || queueOpen || stack.size > 1,
    ) { goBack() }

    LaunchedEffect(error) {
        if (error.isNotBlank()) {
            delay(3500)
            error = ""
        }
    }

    // 首页缓存：先用旧缓存立刻显示，过期再后台刷新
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

    // 榜单 / 歌单 / 歌手歌曲
    val colKeyword: String? = when (val p = page) {
        is HubPage.ChartDetail -> p.chart.keyword
        is HubPage.PlaylistDetail -> p.pl.keyword
        is HubPage.ArtistDetail -> p.artist.name
        else -> null
    }
    LaunchedEffect(colKeyword, colReload) {
        val kw = colKeyword ?: return@LaunchedEffect
        colLoading = true
        colError = ""
        colSongs = emptyList()
        val res = withContext(Dispatchers.IO) { runCatching { MusicHubKit.search(kw, 40) } }
        colLoading = false
        res.onSuccess { colSongs = it }.onFailure { colError = MusicHubKit.CONNECT_FAIL }
    }

    // 歌手简介：先显示目录内置简介，再异步补全完整简介
    val artistInfo = (page as? HubPage.ArtistDetail)?.artist
    LaunchedEffect(artistInfo?.id) {
        val a = artistInfo ?: return@LaunchedEffect
        artistDesc = a.desc
        val full = withContext(Dispatchers.IO) {
            runCatching {
                NewsNet.get(MusicHubKit.artistIntroUrl(a.id), readTimeoutMs = 6_000)
                    .getOrNull()?.let { MusicHubKit.parseArtistIntro(it) }.orEmpty()
            }.getOrDefault("")
        }
        if (full.length > artistDesc.length) artistDesc = full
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
                mainPlayer().seekTo(0L)
                mainPlayer().play()
            } else {
                val next = if (shuffle) {
                    plannedNextIndex.takeIf { it in queue.indices && it != queueIndex } ?: randomIndex()
                } else {
                    (queueIndex + 1) % queue.size
                }
                if (next in queue.indices) switchTo(next, queue, sourceMode)
            }
        }
    }

    // 播放出错：自动换下一个音源重试，最多两次
    LaunchedEffect(errorTick) {
        if (errorTick <= 0) return@LaunchedEffect
        val next = MusicHubKit.nextSource(activeSource)
        if (next != null && attempts < 2 && queueIndex >= 0) {
            attempts++
            queue.getOrNull(queueIndex)?.let { MusicHubKit.invalidateResolve(it, quality, next.code) }
            preloadJob?.cancel()
            switchJob?.cancel()
            switchJob = scope.launch { playAt(queueIndex, queue, next.code) }
        } else {
            error = MusicHubKit.RESOLVE_FAIL
        }
    }

    val handlers = RowHandlers(
        onPlayAt = { list, idx -> scope.launch { playAt(idx, list, sourceMode) } },
        onFavorite = { toggleFavorite(it) },
        onCover = { coverSong = it },
        onDownload = { download(it) },
        onAddPlaylist = { addTarget = it },
    )

    val searchAction: @Composable () -> Unit = {
        IconButton(onClick = { openSearch() }, modifier = Modifier.size(46.dp)) {
            Icon(
                Icons.Rounded.Search, contentDescription = "搜索音乐",
                tint = HubColors.Ink, modifier = Modifier.size(25.dp),
            )
        }
    }

    Box(Modifier.fillMaxSize().background(HubColors.Bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        val slide = tween<androidx.compose.ui.unit.IntOffset>(240, easing = FastOutSlowInEasing)
                        val appear = tween<Float>(200, easing = FastOutSlowInEasing)
                        val disappear = tween<Float>(160)
                        if (forward) {
                            (slideInHorizontally(initialOffsetX = { it / 18 }, animationSpec = slide) + fadeIn(appear)) togetherWith
                                (slideOutHorizontally(targetOffsetX = { -it / 22 }, animationSpec = slide) + fadeOut(disappear))
                        } else {
                            (slideInHorizontally(initialOffsetX = { -it / 22 }, animationSpec = slide) + fadeIn(appear)) togetherWith
                                (slideOutHorizontally(targetOffsetX = { it / 18 }, animationSpec = slide) + fadeOut(disappear))
                        }
                    },
                    label = "musicPage",
                    modifier = Modifier.fillMaxSize(),
                ) { targetPage ->
                when (val p = targetPage) {
                    HubPage.Home -> HomeContent(
                        chartTop = chartTop,
                        homeLoading = homeLoading,
                        recent = recent,
                        favorites = favorites,
                        nowSong = nowSong,
                        playing = playing,
                        onShortcut = { key ->
                            when (key) {
                                "recent" -> push(HubPage.Recent)
                                "favorites" -> push(HubPage.Favorites)
                                "playlists" -> push(HubPage.MyPlaylists)
                                else -> push(HubPage.Downloads)
                            }
                        },
                        onOpenChart = { push(HubPage.ChartDetail(it)) },
                        onOpenCharts = { push(HubPage.Charts) },
                        onOpenPlaza = { push(HubPage.Plaza) },
                        onOpenPlaylist = { push(HubPage.PlaylistDetail(it)) },
                        onPlayPlaylist = { pl -> playKeyword(pl.keyword, 0) },
                        onOpenArtists = { push(HubPage.Artists) },
                        onOpenArtist = { push(HubPage.ArtistDetail(it)) },
                        onOpenRecent = { push(HubPage.Recent) },
                        onOpenFavorites = { push(HubPage.Favorites) },
                        onPlayRecent = { idx -> scope.launch { playAt(idx, recent, sourceMode) } },
                        onPlayFavorite = { idx -> scope.launch { playAt(idx, favorites, sourceMode) } },
                        onToggle = { togglePlay() },
                        onSearch = { openSearch() },
                        onSources = { push(HubPage.Sources) },
                        onRefresh = { homeTick++ },
                        onToast = { toast(it) },
                        onExit = { backOwner?.onBackPressedDispatcher?.onBackPressed() },
                    )

                    HubPage.Charts -> ChartsPage(
                        chartTop = chartTop,
                        onOpen = { push(HubPage.ChartDetail(it)) },
                        onBack = { pop() },
                    )

                    is HubPage.ChartDetail -> {
                        val c = p.chart
                        val cover = colSongs.firstOrNull()?.pic
                            ?: chartTop[c.keyword]?.firstOrNull()?.pic.orEmpty()
                        DetailPage(
                            title = c.title,
                            subtitle = if (colLoading) "正在加载…" else "共 ${colSongs.size} 首 · 已载入",
                            author = "",
                            top = c.top,
                            bottom = c.bottom,
                            cover = cover,
                            songs = colSongs,
                            loading = colLoading,
                            errorMsg = colError,
                            nowSong = nowSong,
                            playing = playing,
                            favorites = favorites,
                            handlers = handlers,
                            ranked = true,
                            favoriteActive = colSongs.isNotEmpty() && colSongs.all { s -> favorites.any { sameSong(it, s) } },
                            onBack = { pop() },
                            onReload = { colReload++ },
                            onPlayAll = {
                                if (colSongs.isNotEmpty()) scope.launch { playAt(0, colSongs, sourceMode) }
                            },
                            onShufflePlay = {
                                if (colSongs.isNotEmpty()) {
                                    scope.launch { playAt((colSongs.indices).random(), colSongs, sourceMode) }
                                }
                            },
                            onFavoriteAll = { favoriteAll(colSongs) },
                        )
                    }

                    HubPage.Plaza -> PlazaPage(
                        chartTop = chartTop,
                        onOpen = { push(HubPage.PlaylistDetail(it)) },
                        onBack = { pop() },
                    )

                    is HubPage.PlaylistDetail -> {
                        val pl = p.pl
                        val cover = colSongs.firstOrNull()?.pic
                            ?: chartTop[pl.keyword]?.firstOrNull()?.pic.orEmpty()
                        DetailPage(
                            title = pl.title,
                            subtitle = if (colLoading) "正在加载…" else "${colSongs.size} 首 · ${pl.plays} 次播放",
                            author = "大肥鱼音乐",
                            top = lightAccent(pl.tint, 0.14f),
                            bottom = shade(pl.tint, 0.34f),
                            cover = cover,
                            songs = colSongs,
                            loading = colLoading,
                            errorMsg = colError,
                            nowSong = nowSong,
                            playing = playing,
                            favorites = favorites,
                            handlers = handlers,
                            ranked = false,
                            favoriteActive = colSongs.isNotEmpty() && colSongs.all { s -> favorites.any { sameSong(it, s) } },
                            onBack = { pop() },
                            onReload = { colReload++ },
                            onPlayAll = {
                                if (colSongs.isNotEmpty()) scope.launch { playAt(0, colSongs, sourceMode) }
                            },
                            onShufflePlay = {
                                if (colSongs.isNotEmpty()) {
                                    scope.launch { playAt((colSongs.indices).random(), colSongs, sourceMode) }
                                }
                            },
                            onFavoriteAll = { favoriteAll(colSongs) },
                        )
                    }

                    HubPage.Artists -> ArtistsPage(
                        onOpenArtist = { push(HubPage.ArtistDetail(it)) },
                        onBack = { pop() },
                    )

                    is HubPage.ArtistDetail -> ArtistDetailPage(
                        artist = p.artist,
                        desc = artistDesc,
                        songs = colSongs,
                        loading = colLoading,
                        errorMsg = colError,
                        nowSong = nowSong,
                        playing = playing,
                        favorites = favorites,
                        handlers = handlers,
                        onBack = { pop() },
                        onReload = { colReload++ },
                        onPlayAll = {
                            if (colSongs.isNotEmpty()) scope.launch { playAt(0, colSongs, sourceMode) }
                        },
                        onShufflePlay = {
                            if (colSongs.isNotEmpty()) {
                                scope.launch { playAt((colSongs.indices).random(), colSongs, sourceMode) }
                            }
                        },
                        onFavoriteAll = { favoriteAll(colSongs) },
                    )

                    HubPage.Recent -> CollectionPage(
                        title = "最近播放",
                        watermark = Icons.Rounded.History,
                        emptyTitle = "还没有播放记录",
                        emptySubtitle = "播放过的歌曲会出现在这里",
                        tabs = listOf(
                            "歌曲记录" to Icons.Rounded.History,
                            "歌单记录" to Icons.AutoMirrored.Rounded.QueueMusic,
                        ),
                        secondEmptyTitle = "还没有播放歌单",
                        secondEmptySubtitle = "从歌单里播放歌曲后，会记录在这里",
                        songs = recent,
                        nowSong = nowSong,
                        playing = playing,
                        favorites = favorites,
                        handlers = handlers,
                        onBack = { pop() },
                        onSearch = { openSearch() },
                        onPlayAll = {
                            if (recent.isNotEmpty()) scope.launch { playAt(0, recent, sourceMode) }
                        },
                        onShufflePlay = {
                            if (recent.isNotEmpty()) {
                                scope.launch { playAt((recent.indices).random(), recent, sourceMode) }
                            }
                        },
                    )

                    HubPage.Favorites -> CollectionPage(
                        title = "收藏",
                        watermark = Icons.Rounded.Favorite,
                        emptyTitle = "还没有收藏",
                        emptySubtitle = "点击歌曲旁的爱心即可收藏",
                        tabs = listOf(
                            "歌曲" to Icons.Rounded.FavoriteBorder,
                            "歌单与榜单" to Icons.AutoMirrored.Rounded.QueueMusic,
                        ),
                        secondEmptyTitle = "还没有收藏的歌单与榜单",
                        secondEmptySubtitle = "把喜欢的歌单和榜单收在一起，随时回来听",
                        songs = favorites,
                        nowSong = nowSong,
                        playing = playing,
                        favorites = favorites,
                        handlers = handlers,
                        onBack = { pop() },
                        onSearch = { openSearch() },
                        onPlayAll = {
                            if (favorites.isNotEmpty()) scope.launch { playAt(0, favorites, sourceMode) }
                        },
                        onShufflePlay = {
                            if (favorites.isNotEmpty()) {
                                scope.launch { playAt((favorites.indices).random(), favorites, sourceMode) }
                            }
                        },
                    )

                    HubPage.MyPlaylists -> MyPlaylistsPage(
                        playlists = localPls,
                        onOpen = { push(HubPage.LocalPlaylistPage(it.id)) },
                        onCreate = { createPlaylist(null); toast("已创建歌单") },
                        onImportHint = { toast("暂不支持从音乐平台导入，可以在歌单里添加喜欢的歌曲") },
                        onSearch = { openSearch() },
                        onBack = { pop() },
                    )

                    is HubPage.LocalPlaylistPage -> {
                        val pl = localPls.firstOrNull { it.id == p.id }
                        if (pl == null) {
                            LaunchedEffect(p.id) { pop() }
                        } else {
                            LocalPlaylistPage(
                                pl = pl,
                                nowSong = nowSong,
                                playing = playing,
                                favorites = favorites,
                                handlers = handlers,
                                onBack = { pop() },
                                onPlayAll = {
                                    if (pl.songs.isNotEmpty()) scope.launch { playAt(0, pl.songs, sourceMode) }
                                },
                            )
                        }
                    }

                    HubPage.Downloads -> DownloadsPage(
                        downloads = downloads,
                        nowSong = nowSong,
                        playing = playing,
                        favorites = favorites,
                        handlers = handlers,
                        downloading = downloading,
                        downloadPercent = downloadPercent,
                        onBack = { pop() },
                        onFolderHint = { toast("文件保存在手机 Music/大肥鱼工具箱 目录") },
                    )

                    HubPage.Search -> SearchPage(
                        keyword = searchKeyword,
                        onKeyword = { searchKeyword = it },
                        onSearch = { runSearch(searchKeyword) },
                        term = searchTerm,
                        songs = searchSongs,
                        loading = searchLoading,
                        errorMsg = searchError,
                        history = searchHistory,
                        onHistory = { kw ->
                            searchKeyword = kw
                            runSearch(kw)
                        },
                        onClearHistory = {
                            searchHistory = emptyList()
                            saveStringList(prefs, "search_history", emptyList())
                        },
                        nowSong = nowSong,
                        playing = playing,
                        favorites = favorites,
                        handlers = handlers,
                        onBack = { pop() },
                    )

                    HubPage.Sources -> SourcesPage(
                        sourceMode = sourceMode,
                        quality = quality,
                        onSource = { code ->
                            sourceMode = code
                            prefs.edit().putString("source", code).apply()
                        },
                        onQuality = { code ->
                            quality = code
                            prefs.edit().putString("quality", code).apply()
                        },
                        onBack = { pop() },
                        lxLabel = lxLabel,
                        onImportLx = { showLxImport = true },
                        onClearLx = {
                            LxSourceStore.clear(context)
                            LxSourceStore.unload()
                            lxLabel = ""
                            if (sourceMode == "lx") {
                                sourceMode = "auto"
                                prefs.edit().putString("source", "auto").apply()
                            }
                        },
                        mfLabel = mfLabel,
                        onImportMf = { showMfImport = true },
                        onClearMf = {
                            MusicFreeSourceStore.clear(context)
                            MusicFreeSourceStore.unload()
                            mfLabel = ""
                            if (sourceMode == "mf") {
                                sourceMode = "auto"
                                prefs.edit().putString("source", "auto").apply()
                            }
                        },
                    )
                }
                }
            }

            // 底部迷你播放条（始终显示，与暮光一致）
            HubMiniPlayer(
                song = nowSong,
                cover = coverPic,
                playing = playing,
                resolving = resolving,
                onClick = { if (nowSong != null) playerOpen = true },
                onToggle = { togglePlay() },
                onNext = { playNext() },
            )
            Spacer(Modifier.navigationBarsPadding())
        }

        // 错误浮层提示
        if (error.isNotBlank()) {
            Box(
                Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp, start = 20.dp, end = 20.dp)
                    .clip(RoundedCornerShape(16.dp)).background(Color(0xE63A1E1B))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(error, color = HubColors.Error, fontSize = 13.sp)
            }
        }

        // 全屏播放页
        if (playerOpen && nowSong != null) {
            val s = nowSong!!
            val brText = when {
                actualBr >= 999 -> "FLAC 无损"
                actualBr >= 320 -> "320K MP3"
                actualBr > 0 -> "128K MP3"
                else -> MusicHubKit.qualityOf(quality).label
            }
            MusicPlayerOverlay(
                song = s,
                cover = coverPic,
                brText = brText,
                qualityLabel = MusicHubKit.qualityOf(quality).label,
                sourceLabel = activeSource,
                playing = playing,
                positionMs = positionMs,
                durationMs = durationMs,
                favorite = favorites.any { sameSong(it, s) },
                nextTitle = if (shuffle) "随机播放" else queue.getOrNull(queueIndex + 1)?.name.orEmpty(),
                queueSize = queue.size,
                shuffle = shuffle,
                repeatOne = repeatOne,
                speedText = speedText,
                sleepLabel = sleepLabel,
                onCollapse = { playerOpen = false },
                onToggle = { togglePlay() },
                onPrev = { playPrev() },
                onNext = { playNext() },
                onSeek = { fraction ->
                    if (durationMs > 0) {
                        val target = (durationMs * fraction).toLong()
                        mainPlayer().seekTo(target)
                        positionMs = target
                    }
                },
                onFavorite = { toggleFavorite(s) },
                onCover = { coverSong = s },
                onDownload = { download(s) },
                onStop = {
                    mainPlayer().pause()
                    mainPlayer().seekTo(0L)
                    positionMs = 0L
                    playerOpen = false
                },
                onLyrics = { karaoke = false; lyricsOpen = true },
                onKaraoke = { karaoke = true; lyricsOpen = true },
                onSleepTimer = { sleepMenuOpen = true },
                onSpeed = { speedMenuOpen = true },
                onQueue = { queueOpen = true },
                onQuality = { playerOpen = false; push(HubPage.Sources) },
                onSource = { playerOpen = false; push(HubPage.Sources) },
                onShuffle = {
                    shuffle = !shuffle
                    prefs.edit().putBoolean("shuffle", shuffle).apply()
                    plannedNextIndex = -1
                    if (queueIndex in queue.indices) warmNeighbors(queueIndex, queue, sourceMode)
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
            val brText = when {
                actualBr >= 999 -> "FLAC 无损"
                actualBr >= 320 -> "320K MP3"
                actualBr > 0 -> "128K MP3"
                else -> MusicHubKit.qualityOf(quality).label
            }
            MusicLyricsOverlay(
                song = s,
                cover = coverPic,
                brText = brText,
                lyrics = lyrics,
                loading = lyricsLoading,
                positionMs = positionMs,
                karaoke = karaoke,
                onToggleKaraoke = { karaoke = !karaoke },
                favorite = favorites.any { sameSong(it, s) },
                onFavorite = { toggleFavorite(s) },
                onCollapse = { lyricsOpen = false },
                onExit = { lyricsOpen = false },
                onSeekTo = { ms ->
                    mainPlayer().seekTo(ms)
                    positionMs = ms
                },
            )
        }
    }

    // 播放速度弹层
    if (speedMenuOpen) {
        PlayerOptionDialog(
            title = "播放速度",
            options = listOf("0.75x" to "0.75", "1.0x" to "1", "1.25x" to "1.25", "1.5x" to "1.5", "2.0x" to "2"),
            selectedValue = String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.'),
            onPick = { _, value ->
                speed = value.toFloatOrNull() ?: 1f
                mainPlayer().setPlaybackSpeed(speed)
                speedMenuOpen = false
            },
            onDismiss = { speedMenuOpen = false },
        )
    }

    // 睡眠定时弹层
    if (sleepMenuOpen) {
        PlayerOptionDialog(
            title = "睡眠定时",
            options = listOf(
                "关闭定时" to "0", "10 分钟" to "10", "20 分钟" to "20",
                "30 分钟" to "30", "45 分钟" to "45", "60 分钟" to "60",
            ),
            selectedValue = if (sleepEndAt <= sleepNow) "0" else
                ((sleepEndAt - sleepNow + 59_999) / 60_000).toString(),
            onPick = { label, value ->
                val minutes = value.toIntOrNull() ?: 0
                sleepEndAt = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
                sleepNow = sleepEndAt
                sleepMenuOpen = false
                toast(if (minutes > 0) "已设置睡眠定时：$label" else "已关闭睡眠定时")
            },
            onDismiss = { sleepMenuOpen = false },
        )
    }

    // 播放列表底部弹层
    if (queueOpen) {
        QueueSheet(
            queue = queue,
            queueIndex = queueIndex,
            cover = coverPic,
            onSelect = { idx -> scope.launch { playAt(idx, queue, sourceMode) } },
            onRemove = { removeFromQueue(it) },
            onMove = { from, to -> moveQueue(from, to) },
            onDismiss = { queueOpen = false },
        )
    }

    // 加入歌单弹层
    addTarget?.let { song ->
        AddToPlaylistDialog(
            song = song,
            playlists = localPls,
            onPick = { pl ->
                addToPlaylist(pl.id, song)
                addTarget = null
                toast("已加入「${pl.name}」")
            },
            onCreate = {
                val pl = createPlaylist(song)
                addTarget = null
                toast("已创建「${pl.name}」并加入")
            },
            onDismiss = { addTarget = null },
        )
    }

    coverSong?.let { s ->
        HubCoverDialog(
            cover = if (nowSong?.let { sameSong(it, s) } == true) coverPic.ifBlank { s.pic } else s.pic,
            title = s.name,
            artist = listOf(s.artist, s.album).filter { it.isNotBlank() }.joinToString(" · "),
            onDismiss = { coverSong = null },
        )
    }

    // 导入洛雪脚本对话框
    if (showLxImport) {
        LxImportDialog(
            onDismiss = { showLxImport = false },
            onConfirm = { input ->
                showLxImport = false
                val trimmed = input.trim()
                if (trimmed.isBlank()) return@LxImportDialog
                scope.launch {
                    val script = if (trimmed.startsWith("http")) {
                        withContext(Dispatchers.IO) {
                            runCatching { NewsNet.get(trimmed, readTimeoutMs = 15_000).getOrNull() }.getOrNull()
                        }
                    } else {
                        trimmed
                    }
                    if (script.isNullOrBlank()) {
                        toast("脚本加载失败，请检查输入")
                    } else {
                        val ok = withContext(Dispatchers.IO) { LxRuntime.load(script).isNotEmpty() }
                        if (ok) {
                            LxSourceStore.save(context, script, "洛雪脚本")
                            lxLabel = "洛雪脚本"
                            toast("洛雪脚本已导入")
                        } else {
                            LxRuntime.close()
                            toast("脚本无效，未能识别音源")
                        }
                    }
                }
            },
        )
    }

    // 导入 MusicFree 音源插件对话框
    if (showMfImport) {
        LxImportDialog(
            title = "导入 MusicFree 音源插件",
            hint = "粘贴插件 URL（http 开头）或直接粘贴 module.exports 插件内容",
            onDismiss = { showMfImport = false },
            onConfirm = { input ->
                showMfImport = false
                val trimmed = input.trim()
                if (trimmed.isBlank()) return@LxImportDialog
                scope.launch {
                    val script = if (trimmed.startsWith("http")) {
                        withContext(Dispatchers.IO) {
                            runCatching { NewsNet.get(trimmed, readTimeoutMs = 15_000).getOrNull() }.getOrNull()
                        }
                    } else {
                        trimmed
                    }
                    if (script.isNullOrBlank()) {
                        toast("插件加载失败，请检查输入")
                    } else {
                        val ok = withContext(Dispatchers.IO) { MusicFreeRuntime.load(script) }
                        if (ok) {
                            MusicFreeSourceStore.save(context, script, "MusicFree 插件")
                            mfLabel = "MusicFree 插件"
                            toast("MusicFree 插件已导入")
                        } else {
                            MusicFreeRuntime.close()
                            toast("插件无效，未能识别音源")
                        }
                    }
                }
            },
        )
    }
}

// ---------------------------------------------------------------- 首页

@Composable
private fun SectionHeaderRow(title: String, more: String, onMore: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubSectionTitle(title, Modifier.weight(1f))
        PillMore(more, onMore)
    }
}

@Composable
private fun HomeContent(
    chartTop: Map<String, List<MusicHubKit.Song>>,
    homeLoading: Boolean,
    recent: List<MusicHubKit.Song>,
    favorites: List<MusicHubKit.Song>,
    nowSong: MusicHubKit.Song?,
    playing: Boolean,
    onShortcut: (String) -> Unit,
    onOpenChart: (Chart) -> Unit,
    onOpenCharts: () -> Unit,
    onOpenPlaza: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onOpenArtists: () -> Unit,
    onOpenArtist: (ArtistDirectory.Entry) -> Unit,
    onOpenRecent: () -> Unit,
    onOpenFavorites: () -> Unit,
    onPlayRecent: (Int) -> Unit,
    onPlayFavorite: (Int) -> Unit,
    onToggle: () -> Unit,
    onSearch: () -> Unit,
    onSources: () -> Unit,
    onRefresh: () -> Unit,
    onToast: (String) -> Unit,
    onExit: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }

    fun coverOf(kw: String): String = chartTop[kw]?.firstOrNull()?.pic.orEmpty()

    Column(Modifier.fillMaxSize()) {
        HubTopBar(
            title = MusicHubKit.TITLE,
            onBack = onExit,
            actions = {
                IconButton(onClick = onSearch, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索音乐", tint = HubColors.Ink, modifier = Modifier.size(25.dp))
                }
                IconButton(onClick = onSources, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Rounded.Layers, contentDescription = "管理音源", tint = HubColors.Ink, modifier = Modifier.size(24.dp))
                }
                Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(46.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "更多", tint = HubColors.Ink, modifier = Modifier.size(24.dp))
                    }
                    DropdownMenu(
                        expanded = menu, onDismissRequest = { menu = false },
                        containerColor = HubColors.SurfaceHi, shape = RoundedCornerShape(18.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text("管理音源", color = HubColors.Ink, fontSize = 15.sp) },
                            onClick = { menu = false; onSources() },
                        )
                        DropdownMenuItem(
                            text = { Text("刷新推荐内容", color = HubColors.Ink, fontSize = 15.sp) },
                            onClick = { menu = false; onRefresh() },
                        )
                        DropdownMenuItem(
                            text = { Text("卡拉 OK 模型管理", color = HubColors.InkSoft, fontSize = 15.sp) },
                            onClick = { menu = false; onToast("当前版本暂未提供卡拉 OK 模型") },
                        )
                    }
                }
            },
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
        ) {
            // 四个圆形快捷入口
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CircleShortcut(
                        Icons.Rounded.History, "最近播放", Color(0xFF8FB2FF), Color(0xFF16233F),
                    ) { onShortcut("recent") }
                    CircleShortcut(
                        Icons.Rounded.FavoriteBorder, "我的收藏", Color(0xFFF27B9B), Color(0xFF3A1C28),
                    ) { onShortcut("favorites") }
                    CircleShortcut(
                        Icons.AutoMirrored.Rounded.QueueMusic, "我的歌单", Color(0xFF7BE0A0), Color(0xFF17352A),
                    ) { onShortcut("playlists") }
                    CircleShortcut(
                        Icons.Rounded.Download, "本地下载", Color(0xFFF2B84B), Color(0xFF3A2E12),
                    ) { onShortcut("downloads") }
                }
            }

            // 排行榜
            item { SectionHeaderRow("排行榜", "全部", onOpenCharts) }
            item {
                if (homeLoading && chartTop.isEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = HubColors.Mint, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("正在加载榜单…", color = HubColors.InkSoft, fontSize = 13.sp)
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(CHARTS) { c ->
                            ChartCard(c, chartTop[c.keyword].orEmpty(), onClick = { onOpenChart(c) })
                        }
                    }
                }
            }

            // 精选歌单
            item { SectionHeaderRow("精选歌单", "广场", onOpenPlaza) }
            item {
                val first = PLAYLISTS[0]
                PlaylistFeatureRow(
                    pl = first,
                    cover = coverOf(first.keyword),
                    onOpen = { onOpenPlaylist(first) },
                    onPlay = { onPlayPlaylist(first) },
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(PLAYLISTS.drop(1)) { p ->
                        PlaylistWideCard(p, coverOf(p.keyword), onClick = { onOpenPlaylist(p) })
                    }
                }
            }

            // 热门歌手
            item { SectionHeaderRow("热门歌手", "全部", onOpenArtists) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(ArtistDirectory.hot(), key = { it.id }) { artist ->
                        ArtistCell(
                            artist = artist, tint = artistTint(artist),
                            onClick = { onOpenArtist(artist) }, modifier = Modifier.width(86.dp),
                        )
                    }
                }
            }

            // 最近播放
            item { SectionHeaderRow("最近播放 (${recent.size} 首)", "全部", onOpenRecent) }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(26.dp))
                        .background(HubColors.Surface).padding(10.dp),
                ) {
                    if (recent.isEmpty()) {
                        Text(
                            "还没有播放记录，随便点一首歌开始听吧",
                            color = HubColors.InkSoft, fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                        )
                    } else {
                        recent.take(4).forEachIndexed { i, s ->
                            val cur = nowSong?.let { sameSong(it, s) } == true
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                    .background(if (cur) HubColors.Selected else Color.Transparent)
                                    .clickable { if (cur) onToggle() else onPlayRecent(i) }
                                    .padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HubCover(s.pic, 46.dp, 12.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        s.name, color = if (cur) HubColors.OnSelected else HubColors.Ink, fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        s.artist, color = if (cur) HubColors.OnSelected.copy(alpha = 0.82f) else HubColors.InkSoft,
                                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (cur) {
                                    Box(
                                        Modifier.size(40.dp).clip(CircleShape).background(HubColors.MintBright),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (playing) MusicHubKit.PAUSE else MusicHubKit.PLAY,
                                            tint = HubColors.ButtonInk, modifier = Modifier.size(23.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 我的收藏
            item { SectionHeaderRow("我的收藏", "全部", onOpenFavorites) }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(26.dp))
                        .background(HubColors.Surface),
                ) {
                    if (favorites.isEmpty()) {
                        EmptyBadge(
                            Icons.Rounded.FavoriteBorder, "还没有收藏歌曲",
                            "点击歌曲旁的爱心，留下你喜欢的音乐",
                        )
                    } else {
                        favorites.take(3).forEachIndexed { i, s ->
                            val cur = nowSong?.let { sameSong(it, s) } == true
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (cur) HubColors.Selected else Color.Transparent)
                                    .clickable { onPlayFavorite(i) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HubCover(s.pic, 46.dp, 12.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        s.name, color = if (cur) HubColors.OnSelected else HubColors.Ink, fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        s.artist, color = if (cur) HubColors.OnSelected.copy(alpha = 0.82f) else HubColors.InkSoft,
                                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 最近播放歌单
            item { SectionHeaderRow("最近播放歌单", "全部", onOpenRecent) }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(26.dp))
                        .background(HubColors.Surface),
                ) {
                    EmptyBadge(
                        Icons.AutoMirrored.Rounded.QueueMusic, "还没有播放歌单",
                        "从歌单或榜单里播放歌曲后，会记录在这里",
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 全部榜单

@Composable
private fun ChartsPage(
    chartTop: Map<String, List<MusicHubKit.Song>>,
    onOpen: (Chart) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        HubTopBar("全部榜单", onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Text(
                    "热门榜单", color = HubColors.InkSoft, fontSize = 13.5.sp,
                    modifier = Modifier.padding(start = 20.dp, top = 6.dp, bottom = 10.dp),
                )
            }
            itemsIndexed(CHARTS) { _, c ->
                ChartCard(
                    chart = c,
                    songs = chartTop[c.keyword].orEmpty(),
                    fullWidth = true,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    onClick = { onOpen(c) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 榜单 / 歌单详情（通用）

@Composable
private fun DetailPage(
    title: String,
    subtitle: String,
    author: String,
    top: Color,
    bottom: Color,
    cover: String,
    songs: List<MusicHubKit.Song>,
    loading: Boolean,
    errorMsg: String,
    nowSong: MusicHubKit.Song?,
    playing: Boolean,
    favorites: List<MusicHubKit.Song>,
    handlers: RowHandlers,
    ranked: Boolean,
    favoriteActive: Boolean,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onFavoriteAll: () -> Unit,
) {
    var sortByName by remember { mutableStateOf(false) }
    val shown = if (sortByName) songs.sortedBy { it.name } else songs

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Box(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(top, bottom)))
                    .padding(horizontal = 18.dp).padding(top = 2.dp, bottom = 22.dp),
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-8).dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回",
                                tint = Color.White, modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.size(176.dp).clip(RoundedCornerShape(24.dp)).background(bottom.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        HubCover(cover, 176.dp, 24.dp, fallback = bottom.copy(alpha = 0.9f))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    if (author.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(author, color = Color.White.copy(alpha = 0.82f), fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(subtitle, color = Color.White.copy(alpha = 0.80f), fontSize = 12.5.sp)
                    Spacer(Modifier.height(18.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                                .clickable(onClick = onShufflePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "随机播放", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(HubColors.PeachStrong)
                                .clickable(onClick = onPlayAll).padding(horizontal = 26.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF3A1B10), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("播放已加载", color = Color(0xFF3A1B10), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                                .clickable(onClick = onFavoriteAll),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (favoriteActive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (favoriteActive) "已收藏全部" else "收藏全部歌曲",
                                tint = Color.White, modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HubSectionTitle("全部歌曲", Modifier.weight(1f))
                if (songs.isNotEmpty()) {
                    Text(
                        if (sortByName) "按默认排序" else "按歌名排序",
                        color = HubColors.Mint, fontSize = 12.5.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { sortByName = !sortByName }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("已载入 ${songs.size} 首", color = HubColors.InkSoft, fontSize = 12.5.sp)
            }
        }
        when {
            loading -> item {
                Box(Modifier.fillMaxWidth().padding(vertical = 46.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HubColors.Mint, strokeWidth = 2.5.dp)
                }
            }
            errorMsg.isNotBlank() -> item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(errorMsg, color = HubColors.InkSoft, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "重试",
                        Modifier.clip(RoundedCornerShape(50)).background(HubColors.MintDeep)
                            .clickable(onClick = onReload).padding(horizontal = 20.dp, vertical = 7.dp),
                        color = HubColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            songs.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                    Text(MusicHubKit.EMPTY, color = HubColors.InkSoft, fontSize = 13.sp)
                }
            }
            else -> itemsIndexed(shown, key = { i, s -> "$i-${s.rid}-${s.name}" }) { i, s ->
                SongRow(
                    song = s,
                    isCurrent = nowSong?.let { sameSong(it, s) } == true,
                    isPlaying = playing,
                    isFavorite = favorites.any { sameSong(it, s) },
                    rank = if (ranked) i + 1 else null,
                    showCard = false,
                    onClick = { handlers.onPlayAt(songs, songs.indexOfFirst { sameSong(it, s) }) },
                    onToggleFavorite = { handlers.onFavorite(s) },
                    onViewCover = { handlers.onCover(s) },
                    onDownload = { handlers.onDownload(s) },
                    onAddToPlaylist = { handlers.onAddPlaylist(s) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 歌单广场

@Composable
private fun PlazaPage(
    chartTop: Map<String, List<MusicHubKit.Song>>,
    onOpen: (Playlist) -> Unit,
    onBack: () -> Unit,
) {
    var cat by remember { mutableStateOf(PLAZA_CATS[0]) }
    val list = if (cat == PLAZA_CATS[0]) PLAYLISTS else PLAYLISTS.filter { it.category == cat }
    val shown = if (list.isEmpty()) PLAYLISTS else list

    Column(Modifier.fillMaxSize()) {
        HubTopBar("歌单广场", onBack)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PLAZA_CATS.forEach { c ->
                val selected = c == cat
                Box(
                    Modifier.clip(RoundedCornerShape(50))
                        .background(if (selected) HubColors.Mint else HubColors.Surface)
                        .clickable { cat = c }.padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        if (c == "最热") "全部" else c,
                        color = if (selected) HubColors.ButtonInk else HubColors.InkSoft,
                        fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)) {
            items(shown.chunked(3)) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { p ->
                        val cover = chartTop[p.keyword]?.firstOrNull()?.pic.orEmpty()
                        PlaylistGridCell(p, cover, onClick = { onOpen(p) }, modifier = Modifier.weight(1f))
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 歌手

@Composable
private fun ArtistsPage(onOpenArtist: (ArtistDirectory.Entry) -> Unit, onBack: () -> Unit) {
    var cat by remember { mutableStateOf(ArtistDirectory.CATEGORIES[0]) }
    var letter by remember { mutableStateOf("热") }
    val list = remember(cat, letter) { ArtistDirectory.byCategory(cat, letter) }
    Column(Modifier.fillMaxSize()) {
        HubTopBar("歌手", onBack)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            ArtistDirectory.CATEGORIES.forEach { c ->
                val selected = c == cat
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { cat = c; letter = "热" }.padding(bottom = 8.dp),
                ) {
                    Text(
                        c, color = if (selected) HubColors.Ink else HubColors.InkSoft,
                        fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier.width(22.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (selected) HubColors.Mint else Color.Transparent),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(HubColors.Divider))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ArtistDirectory.LETTERS.forEach { l ->
                val selected = l == letter
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(if (selected) HubColors.MintDeep else Color.Transparent)
                        .clickable { letter = l }.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        l, color = if (selected) HubColors.Mint else HubColors.InkSoft,
                        fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 80.dp), contentAlignment = Alignment.Center) {
                Text("$cat · $letter 暂无歌手，换个字母试试", color = HubColors.InkSoft, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 16.dp),
            ) {
                items(list.chunked(3), key = { row -> row.joinToString { it.id.toString() } }) { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        row.forEach { artist ->
                            ArtistCell(
                                artist = artist, tint = artistTint(artist),
                                onClick = { onOpenArtist(artist) }, modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistDetailPage(
    artist: ArtistDirectory.Entry,
    desc: String,
    songs: List<MusicHubKit.Song>,
    loading: Boolean,
    errorMsg: String,
    nowSong: MusicHubKit.Song?,
    playing: Boolean,
    favorites: List<MusicHubKit.Song>,
    handlers: RowHandlers,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onFavoriteAll: () -> Unit,
) {
    val (base, _) = rememberBackdrop(artist.pic)
    val tint = artistTint(artist)
    val heroTop = vivid(base, 1.04f, 0.70f, 0.22f)
    Column(Modifier.fillMaxSize()) {
        HubTopBar(artist.name, onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(heroTop, if (HubColors.isLight) Color(0xFF1D2B24) else HubColors.Bg)))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(124.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(lightAccent(tint, 0.18f), shade(tint, 0.62f)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (artist.pic.isNotBlank()) {
                            key(artist.pic) { RemoteThumb(artist.pic, Modifier.fillMaxSize()) }
                        } else {
                            Text(artist.name.take(1), color = Color.White.copy(alpha = 0.94f), fontSize = 40.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(artist.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${artist.songCount} 首歌曲 · ${artist.category}",
                        color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    val fullDesc = desc.ifBlank { artist.desc }
                    if (fullDesc.isNotBlank()) {
                        var expanded by remember { mutableStateOf(false) }
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .clickable { expanded = !expanded }.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(
                                fullDesc, color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp, lineHeight = 19.sp,
                                maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (expanded) "收起" else "展开",
                                color = HubColors.Peach, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.End),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onShufflePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "随机播放", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Box(
                            Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(50))
                                .background(HubColors.PeachStrong).clickable(onClick = onPlayAll),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF3A1B10), modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("播放全部", color = Color(0xFF3A1B10), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onFavoriteAll),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.FavoriteBorder, contentDescription = "收藏全部", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
            item {
                Text(
                    "热门歌曲${if (!loading && songs.isNotEmpty()) " · 已载入 ${songs.size} 首" else ""}",
                    color = HubColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
            when {
                loading -> item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 46.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = HubColors.Mint, strokeWidth = 2.5.dp)
                    }
                }
                errorMsg.isNotBlank() -> item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMsg, color = HubColors.InkSoft, fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "重试",
                            Modifier.clip(RoundedCornerShape(50)).background(HubColors.MintDeep)
                                .clickable(onClick = onReload).padding(horizontal = 20.dp, vertical = 7.dp),
                            color = HubColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                songs.isEmpty() -> item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        Text(MusicHubKit.EMPTY, color = HubColors.InkSoft, fontSize = 13.sp)
                    }
                }
                else -> itemsIndexed(songs, key = { i, s -> "$i-${s.rid}" }) { i, s ->
                    SongRow(
                        song = s,
                        isCurrent = nowSong?.let { sameSong(it, s) } == true,
                        isPlaying = playing,
                        isFavorite = favorites.any { sameSong(it, s) },
                        rank = i + 1,
                        showCard = false,
                        onClick = { handlers.onPlayAt(songs, i) },
                        onToggleFavorite = { handlers.onFavorite(s) },
                        onViewCover = { handlers.onCover(s) },
                        onDownload = { handlers.onDownload(s) },
                        onAddToPlaylist = { handlers.onAddPlaylist(s) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 最近播放 / 收藏

@Composable
private fun CollectionPage(
    title: String,
    watermark: ImageVector,
    emptyTitle: String,
    emptySubtitle: String,
    tabs: List<Pair<String, ImageVector>>,
    secondEmptyTitle: String,
    secondEmptySubtitle: String,
    songs: List<MusicHubKit.Song>,
    nowSong: MusicHubKit.Song?,
    playing: Boolean,
    favorites: List<MusicHubKit.Song>,
    handlers: RowHandlers,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
) {
    var tab by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        HubTopBar(
            title = title,
            onBack = onBack,
            actions = {
                IconButton(onClick = onSearch, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索音乐", tint = HubColors.Ink, modifier = Modifier.size(25.dp))
                }
            },
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            // 分段切换
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    tabs.forEachIndexed { i, pair ->
                        val selected = i == tab
                        Row(
                            Modifier.clip(RoundedCornerShape(16.dp))
                                .background(if (selected) HubColors.MintDeep else Color.Transparent)
                                .then(if (selected) Modifier else Modifier.border(1.dp, HubColors.Divider, RoundedCornerShape(16.dp)))
                                .clickable { tab = i }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = HubColors.Mint, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Icon(pair.second, contentDescription = null, tint = if (selected) HubColors.Mint else HubColors.InkSoft, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                pair.first, color = if (selected) HubColors.Mint else HubColors.Ink,
                                fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            // 渐变头卡
            item {
                Box(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(HubColors.HeroTop, HubColors.HeroBottom)))
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    Icon(
                        watermark, contentDescription = null, tint = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.size(118.dp).align(Alignment.TopStart).offset(x = (-10).dp, y = (-8).dp),
                    )
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(58.dp))
                            Text(
                                title, color = Color(0xFFDCEBE0), fontSize = 27.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.padding(start = 58.dp)) {
                            StatPill("${songs.size} 首")
                            Spacer(Modifier.width(8.dp))
                            StatPill("${totalMinutes(songs)} 分钟", Icons.Rounded.Timer)
                        }
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50))
                                    .background(HubColors.MintBright).clickable(onClick = onPlayAll),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HubColors.ButtonInk, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("全部播放", color = HubColors.ButtonInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Row(
                                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(50))
                                    .background(Color(0xFF16201B)).clickable(onClick = onShufflePlay),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = HubColors.Ink, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("随机播放", color = HubColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            // 在列表中查找
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(50.dp)
                        .clip(RoundedCornerShape(50)).border(1.dp, HubColors.Divider, RoundedCornerShape(50))
                        .clickable(onClick = onSearch).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = HubColors.InkSoft, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("在列表中查找", color = HubColors.InkSoft, fontSize = 15.sp)
                }
            }
            when {
                tab == 1 -> item {
                    EmptyBadge(
                        Icons.AutoMirrored.Rounded.QueueMusic, secondEmptyTitle, secondEmptySubtitle,
                        modifier = Modifier.padding(top = 26.dp),
                    )
                }
                songs.isEmpty() -> item {
                    EmptyBadge(watermark, emptyTitle, emptySubtitle, modifier = Modifier.padding(top = 26.dp))
                }
                else -> itemsIndexed(songs, key = { i, s -> "$i-${s.rid}-${s.name}" }) { i, s ->
                    SongRow(
                        song = s,
                        isCurrent = nowSong?.let { sameSong(it, s) } == true,
                        isPlaying = playing,
                        isFavorite = favorites.any { sameSong(it, s) },
                        showCard = true,
                        onClick = { handlers.onPlayAt(songs, i) },
                        onToggleFavorite = { handlers.onFavorite(s) },
                        onViewCover = { handlers.onCover(s) },
                        onDownload = { handlers.onDownload(s) },
                        onAddToPlaylist = { handlers.onAddPlaylist(s) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 我的歌单

@Composable
private fun MyPlaylistsPage(
    playlists: List<LocalPlaylist>,
    onOpen: (LocalPlaylist) -> Unit,
    onCreate: () -> Unit,
    onImportHint: () -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        HubTopBar(
            title = "歌单",
            onBack = onBack,
            actions = {
                IconButton(onClick = onSearch, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索音乐", tint = HubColors.Ink, modifier = Modifier.size(25.dp))
                }
            },
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onCreate).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = HubColors.Mint, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("创建歌单", color = HubColors.Mint, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (playlists.isEmpty()) {
                item {
                    EmptyBadge(
                        Icons.AutoMirrored.Rounded.QueueMusic, "还没有歌单",
                        "把喜欢的歌曲按自己的顺序收在一起。",
                        modifier = Modifier.padding(top = 20.dp),
                    )
                }
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "创建第一份歌单",
                            Modifier.clip(RoundedCornerShape(50)).background(HubColors.Mint)
                                .clickable(onClick = onCreate).padding(horizontal = 26.dp, vertical = 12.dp),
                            color = HubColors.ButtonInk, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "从音乐平台导入", color = HubColors.InkSoft, fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onImportHint)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            } else {
                itemsIndexed(playlists, key = { _, p -> p.id }) { _, pl ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(20.dp)).clickable { onOpen(pl) }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HubCover(pl.songs.firstOrNull()?.pic.orEmpty(), 58.dp, 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                pl.name, color = HubColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("${pl.songs.size} 首歌曲", color = HubColors.InkSoft, fontSize = 12.sp)
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null,
                            tint = HubColors.InkFaint, modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalPlaylistPage(
    pl: LocalPlaylist,
    nowSong: MusicHubKit.Song?,
    playing: Boolean,
    favorites: List<MusicHubKit.Song>,
    handlers: RowHandlers,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        HubTopBar(pl.name, onBack)
        if (pl.songs.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyBadge(
                    Icons.AutoMirrored.Rounded.QueueMusic, "歌单还是空的",
                    "在歌曲右侧 ⋮ 菜单里选「加入歌单」，把喜欢的歌收进来。",
                    modifier = Modifier.padding(top = 30.dp),
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${pl.songs.size} 首歌曲 · ${totalMinutes(pl.songs)} 分钟", color = HubColors.InkSoft, fontSize = 12.5.sp)
                        }
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(HubColors.Mint).clickable(onClick = onPlayAll)
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HubColors.ButtonInk, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("全部播放", color = HubColors.ButtonInk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                itemsIndexed(pl.songs, key = { i, s -> "$i-${s.rid}-${s.name}" }) { i, s ->
                    SongRow(
                        song = s,
                        isCurrent = nowSong?.let { sameSong(it, s) } == true,
                        isPlaying = playing,
                        isFavorite = favorites.any { sameSong(it, s) },
                        rank = i + 1,
                        showCard = true,
                        onClick = { handlers.onPlayAt(pl.songs, i) },
                        onToggleFavorite = { handlers.onFavorite(s) },
                        onViewCover = { handlers.onCover(s) },
                        onDownload = { handlers.onDownload(s) },
                        onAddToPlaylist = { handlers.onAddPlaylist(s) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AddToPlaylistDialog(
    song: MusicHubKit.Song,
    playlists: List<LocalPlaylist>,
    onPick: (LocalPlaylist) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(26.dp)).background(HubColors.SurfaceHi).padding(18.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text("加入歌单", color = HubColors.Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${song.name} · ${song.artist}", color = HubColors.InkSoft, fontSize = 12.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                    playlists.forEach { pl ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onPick(pl) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HubCover(pl.songs.firstOrNull()?.pic.orEmpty(), 44.dp, 12.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(pl.name, color = HubColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pl.songs.size} 首歌曲", color = HubColors.InkSoft, fontSize = 11.5.sp)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onCreate)
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = HubColors.Mint, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("新建歌单并加入", color = HubColors.Mint, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 本地下载

@Composable
private fun DownloadsPage(
    downloads: List<MusicHubKit.Song>,
    nowSong: MusicHubKit.Song?,
    playing: Boolean,
    favorites: List<MusicHubKit.Song>,
    handlers: RowHandlers,
    downloading: String,
    downloadPercent: Int,
    onBack: () -> Unit,
    onFolderHint: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        HubTopBar(
            title = "下载",
            onBack = onBack,
            actions = {
                IconButton(onClick = onFolderHint, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Rounded.Layers, contentDescription = "保存位置", tint = HubColors.Ink, modifier = Modifier.size(23.dp))
                }
            },
        )
        if (downloading.isNotBlank()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(14.dp), color = HubColors.Mint, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (downloadPercent >= 0) "正在下载：$downloading · $downloadPercent%"
                    else "正在解析下载地址：$downloading…",
                    fontSize = 12.sp, color = HubColors.InkSoft,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (downloads.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyBadge(
                    Icons.Rounded.Download, "还没有本地音乐",
                    "在歌曲右侧 ⋮ 菜单里选「下载歌曲」，文件会保存到手机 Music/大肥鱼工具箱",
                    modifier = Modifier.padding(top = 30.dp),
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Text(
                        "保存位置：Music/大肥鱼工具箱 · 共 ${downloads.size} 首",
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        fontSize = 12.sp, color = HubColors.InkSoft,
                    )
                }
                itemsIndexed(downloads, key = { i, s -> "$i-${s.rid}-${s.name}" }) { i, s ->
                    SongRow(
                        song = s,
                        isCurrent = nowSong?.let { sameSong(it, s) } == true,
                        isPlaying = playing,
                        isFavorite = favorites.any { sameSong(it, s) },
                        showCard = true,
                        onClick = { handlers.onPlayAt(downloads, i) },
                        onToggleFavorite = { handlers.onFavorite(s) },
                        onViewCover = { handlers.onCover(s) },
                        onDownload = { handlers.onDownload(s) },
                        onAddToPlaylist = { handlers.onAddPlaylist(s) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 搜索

@Composable
private fun SearchPage(
    keyword: String,
    onKeyword: (String) -> Unit,
    onSearch: () -> Unit,
    term: String,
    songs: List<MusicHubKit.Song>,
    loading: Boolean,
    errorMsg: String,
    history: List<String>,
    onHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    nowSong: MusicHubKit.Song?,
    playing: Boolean,
    favorites: List<MusicHubKit.Song>,
    handlers: RowHandlers,
    onBack: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(220)
        runCatching { focus.requestFocus() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(46.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回",
                    tint = HubColors.Ink, modifier = Modifier.size(26.dp),
                )
            }
            Box(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp))
                    .background(HubColors.Surface).padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (keyword.isEmpty()) {
                    Text("搜索歌曲或歌手", color = HubColors.InkFaint, fontSize = 15.sp)
                }
                BasicTextField(
                    value = keyword,
                    onValueChange = onKeyword,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.5.sp, fontWeight = FontWeight.Medium, color = HubColors.Ink),
                    cursorBrush = SolidColor(HubColors.Mint),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                )
                if (keyword.isNotEmpty()) {
                    Box(
                        Modifier.align(Alignment.CenterEnd).size(24.dp).clip(CircleShape)
                            .background(HubColors.SurfaceHi).clickable { onKeyword("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "清空", tint = HubColors.InkSoft, modifier = Modifier.size(15.dp))
                    }
                }
            }
            IconButton(onClick = onSearch, modifier = Modifier.size(46.dp)) {
                Icon(Icons.Rounded.Search, contentDescription = "开始搜索", tint = HubColors.Ink, modifier = Modifier.size(25.dp))
            }
        }

        when {
            term.isBlank() -> {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("搜索历史", color = HubColors.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (history.isNotEmpty()) {
                            Text(
                                "清空", color = HubColors.InkSoft, fontSize = 13.sp,
                                modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClearHistory)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    if (history.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            history.forEach { kw ->
                                Text(
                                    kw, color = HubColors.Ink, fontSize = 13.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(HubColors.Surface)
                                        .clickable { onHistory(kw) }.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    Text(
                        "输入歌名或歌手，点击搜索",
                        color = HubColors.InkFaint, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 46.dp), textAlign = TextAlign.Center,
                    )
                }
            }
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HubColors.Mint, strokeWidth = 2.5.dp)
            }
            errorMsg.isNotBlank() -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(errorMsg, color = HubColors.InkSoft, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    "重试",
                    Modifier.clip(RoundedCornerShape(50)).background(HubColors.MintDeep).clickable(onClick = onSearch)
                        .padding(horizontal = 20.dp, vertical = 7.dp),
                    color = HubColors.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            songs.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(MusicHubKit.EMPTY, color = HubColors.InkSoft, fontSize = 13.sp)
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Text(
                        "“$term”的搜索结果", color = HubColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
                itemsIndexed(songs, key = { i, s -> "$i-${s.rid}-${s.name}" }) { i, s ->
                    SongRow(
                        song = s,
                        isCurrent = nowSong?.let { sameSong(it, s) } == true,
                        isPlaying = playing,
                        isFavorite = favorites.any { sameSong(it, s) },
                        showCard = false,
                        onClick = { handlers.onPlayAt(songs, i) },
                        onToggleFavorite = { handlers.onFavorite(s) },
                        onViewCover = { handlers.onCover(s) },
                        onDownload = { handlers.onDownload(s) },
                        onAddToPlaylist = { handlers.onAddPlaylist(s) },
                    )
                }
            }
        }
    }
}

/** 播放速度 / 睡眠定时等播放器选项弹层。 */
@Composable
private fun PlayerOptionDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onPick: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(HubColors.Surface).padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            Text(
                title, color = HubColors.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Spacer(Modifier.height(4.dp))
            options.forEach { (label, value) ->
                val selected = value == selectedValue
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (selected) HubColors.MintDeep else Color.Transparent)
                        .clickable { onPick(label, value) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label, color = if (selected) HubColors.Mint else HubColors.Ink,
                        fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = HubColors.Mint, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
