package com.dafeiyu.toolsapp.feature.recommend.music

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import com.dafeiyu.toolsapp.feature.music.MusicPlaybackService
import com.google.common.util.concurrent.ListenableFuture
import com.dafeiyu.toolsapp.feature.news.NewsNet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 记录某一路播放器当前预载/装载的曲目，用于切歌时直接复用已缓冲的播放器。 */
data class LoadedSlot(
    val key: String,
    val quality: String,
    val only: String,
    val br: Int,
    val sourceLabel: String,
    val readyAt: Long,
)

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

private fun sameSong(a: MusicHubKit.Song, b: MusicHubKit.Song): Boolean = a.rid == b.rid && a.name == b.name

/**
 * 音乐播放核心：把 3 路 ExoPlayer、播放状态与播放控制从 Composable 提升到进程级单例，
 * 使播放不再随音乐页面的离开而停止，并支撑前台服务 + MediaSession + 系统媒体胶囊。
 *
 * MusicHubScreen 通过委托读写这里的响应式状态；MusicPlaybackService（前台服务）通过
 * [mediaSession] 让各厂商系统的媒体胶囊 / 流体云 / 原子岛自动识别。
 */
object MusicPlaybackCore {

    // ---- 播放状态（跨页面持久） ----
    val activePlayer = mutableIntStateOf(0)
    val playing = mutableStateOf(false)
    val nowSong = mutableStateOf<MusicHubKit.Song?>(null)
    val queue = mutableStateOf<List<MusicHubKit.Song>>(emptyList())
    val queueIndex = mutableIntStateOf(-1)
    val positionMs = mutableLongStateOf(0L)
    val durationMs = mutableLongStateOf(0L)
    val coverPic = mutableStateOf("")
    val actualBr = mutableIntStateOf(0)
    val activeSource = mutableStateOf("")
    val speed = mutableFloatStateOf(1f)
    val shuffle = mutableStateOf(false)
    val repeatOne = mutableStateOf(false)
    val plannedNextIndex = mutableIntStateOf(-1)
    val attempts = mutableIntStateOf(0)
    val errorTick = mutableIntStateOf(0)
    val endedTick = mutableIntStateOf(0)

    // ---- 音质 / 音源设置（播放控制需要） ----
    val quality = mutableStateOf("320k")
    val sourceMode = mutableStateOf("auto")

    // ---- 最近播放（playAt 会写入） ----
    val recent = mutableStateOf<List<MusicHubKit.Song>>(emptyList())

    // ---- 播放错误信息（UI 展示 / 自动清空） ----
    val error = mutableStateOf("")

    // ---- 解析中（UI 显示加载态） ----
    val resolving = mutableStateOf(false)

    // ---- 请求打开播放页（点媒体胶囊回播放页时递增，AppNavHost 监听后导航到音乐工具） ----
    val openPlayerRequest = mutableIntStateOf(0)

    /** 三路播放器的槽位元数据，供切歌复用已缓冲播放器。 */
    val slotMeta = arrayOfNulls<LoadedSlot>(3)

    // ---- 基础设施 ----
    private var _players: List<ExoPlayer>? = null
    val players: List<ExoPlayer> get() = _players ?: error("MusicPlaybackCore 未初始化")

    @Volatile
    private var appContext: Context? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    private var preloadJob: Job? = null

    @Volatile
    private var switchJob: Job? = null

    @Volatile
    private var preloadGen = 0

    @Volatile
    private var playToken = 0

    /** 前台服务与媒体胶囊用到的 MediaSession，由 [ensurePlayers] 创建。 */
    @Volatile
    var mediaSession: MediaSession? = null
        private set

    /** MediaSession 绑定的虚拟队列播放器：把 App 播放队列暴露给系统媒体胶囊。 */
    @Volatile
    private var sessionPlayer: MusicSessionPlayer? = null

    // ---- 初始化 ----

    fun mainPlayer(): ExoPlayer = players[activePlayer.intValue]

    fun ensurePlayers(context: Context): List<ExoPlayer> {
        _players?.let { return it }
        appContext = context.applicationContext
        val ctx = context.applicationContext
        prefs = ctx.getSharedPreferences("music_hub", 0)
        val p = prefs!!
        quality.value = p.getString("quality", "320k") ?: "320k"
        val savedSource = p.getString("source", "auto") ?: "auto"
        sourceMode.value =
            if (savedSource == "auto" || MusicHubKit.SOURCES.any { it.code == savedSource } || savedSource == "lx" || savedSource == "mf") savedSource else "auto"
        shuffle.value = p.getBoolean("shuffle", false)
        repeatOne.value = p.getBoolean("repeat_one", false)
        recent.value = parseSongList(p.getString("recent", ""))

        val mediaSourceFactory = DefaultMediaSourceFactory(
            DefaultHttpDataSource.Factory()
                .setUserAgent(NewsNet.UA_MOBILE)
                .setAllowCrossProtocolRedirects(true),
        )
        val list = List(3) {
            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(15_000, 30_000, 800, 1_200)
                .build()
            ExoPlayer.Builder(ctx)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .build()
        }
        _players = list
        attachListeners(list)
        createSession()
        ensureServiceConnected(ctx)
        return list
    }

    private fun attachListeners(list: List<ExoPlayer>) {
        list.forEachIndexed { idx, pl ->
            pl.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (idx != activePlayer.intValue) return
                    playing.value = isPlaying
                    syncSessionPlayer()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (idx != activePlayer.intValue) return
                    durationMs.value = pl.duration.coerceAtLeast(0L)
                    syncSessionPlayer()
                    if (playbackState == Player.STATE_ENDED) {
                        endedTick.intValue++
                        handleEnded()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (idx == activePlayer.intValue) {
                        errorTick.intValue++
                        retryNextSource()
                    }
                }
            })
        }
    }

    /** 一首播完：单曲循环则重播，否则自动下一首（后台播放时同样生效）。 */
    private fun handleEnded() {
        val q = queue.value
        val qi = queueIndex.intValue
        if (qi !in q.indices) return
        if (repeatOne.value) {
            runCatching {
                mainPlayer().seekTo(0L)
                mainPlayer().play()
            }
        } else {
            val next = if (shuffle.value) {
                plannedNextIndex.intValue.takeIf { it in q.indices && it != qi } ?: randomIndex()
            } else {
                (qi + 1) % q.size
            }
            if (next in q.indices) switchTo(next, q, sourceMode.value)
        }
    }

    /** 播放出错：自动换下一个音源重试，音源用尽则置错误信息。 */
    private fun retryNextSource() {
        val next = MusicHubKit.nextSource(activeSource.value)
        if (next != null && attempts.intValue < 2 && queueIndex.intValue >= 0) {
            attempts.intValue++
            queue.value.getOrNull(queueIndex.intValue)?.let {
                MusicHubKit.invalidateResolve(it, quality.value, next.code)
            }
            scope.launch { playAt(queueIndex.intValue, queue.value, next.code) }
        } else {
            error.value = MusicHubKit.RESOLVE_FAIL
        }
    }

    // ---- MediaSession（媒体胶囊） ----

    private fun sessionActivityIntent(): PendingIntent {
        val ctx = appContext ?: throw IllegalStateException("MusicPlaybackCore 未初始化")
        return PendingIntent.getActivity(
            ctx,
            1001,
            Intent(ctx, com.dafeiyu.toolsapp.MainActivity::class.java)
                .apply {
                    action = "com.dafeiyu.toolsapp.OPEN_MUSIC"
                    putExtra("start_route", "MusicHub")
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createSession() {
        val ctx = appContext ?: return
        try {
            val sp = MusicSessionPlayer()
            sessionPlayer = sp
            val session = MediaSession.Builder(ctx, sp).build()
            session.setSessionActivity(sessionActivityIntent())
            mediaSession = session
        } catch (_: Throwable) {
            // 极个别机型上 MediaSession 构建失败不应影响普通播放
        }
    }

    /** 切歌 / 队列变化后刷新系统媒体视图（虚拟播放列表与当前曲目）。 */
    fun syncSessionPlayer() {
        runCatching { sessionPlayer?.refresh() }
    }

    fun refreshSession() = syncSessionPlayer()

    fun setRepeatMode(one: Boolean) {
        repeatOne.value = one
        prefs?.edit()?.putBoolean("repeat_one", one)?.apply()
        refreshSession()
    }

    fun setShuffle(enabled: Boolean) {
        shuffle.value = enabled
        prefs?.edit()?.putBoolean("shuffle", enabled)?.apply()
        plannedNextIndex.intValue = -1
        refreshSession()
    }

    /** 开始/继续播放时确保已连接媒体服务：由 media3 负责前台服务 + MediaStyle 通知 + 系统媒体胶囊。 */
    private fun startPlaybackService() {
        val ctx = appContext ?: return
        ensureServiceConnected(ctx)
    }

    @Volatile
    private var mediaController: MediaController? = null

    @Volatile
    private var controllerFuture: ListenableFuture<MediaController>? = null

    /**
     * 绑定 MediaSessionService（通过 MediaController 连接），让 media3 自行接管
     * 前台服务 + MediaStyle 通知 + 系统媒体胶囊。
     *
     * 不能自己用裸 Intent 调 startForegroundService：media3 的 MediaSessionService.onStartCommand
     * 对没有 action 的 Intent 直接返回、不调 startForeground，5 秒后系统会抛
     * ForegroundServiceDidNotStartInTimeException 导致闪退，通知与系统胶囊也不会出现。
     */
    fun ensureServiceConnected(context: Context) {
        if (mediaController != null || controllerFuture != null) return
        val ctx = context.applicationContext
        try {
            val token = SessionToken(ctx, ComponentName(ctx, MusicPlaybackService::class.java))
            val future = MediaController.Builder(ctx, token).buildAsync()
            controllerFuture = future
            future.addListener({
                try {
                    mediaController = future.get()
                } catch (_: Throwable) {
                    controllerFuture = null
                }
            }, androidx.core.content.ContextCompat.getMainExecutor(ctx))
        } catch (_: Throwable) {
            controllerFuture = null
        }
    }

    // ---- 播放控制（UI 与通知 / 系统胶囊共用） ----

    fun songKey(song: MusicHubKit.Song): String = "${song.rid}|${song.urlId}"

    fun mediaItemFor(song: MusicHubKit.Song, url: String): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(song.name)
            .setArtist(song.artist)
        if (song.pic.isNotBlank()) {
            runCatching { meta.setArtworkUri(Uri.parse(song.pic)) }
        }
        return MediaItem.Builder()
            .setUri(url)
            .setMediaId(song.rid.toString())
            .setMediaMetadata(meta.build())
            .build()
    }

    fun preloadedSlotFor(index: Int, list: List<MusicHubKit.Song>, qualityCode: String, only: String): Int? {
        val song = list.getOrNull(index) ?: return null
        val key = songKey(song)
        return (0 until players.size).firstOrNull { i ->
            if (i == activePlayer.intValue) return@firstOrNull false
            val m = slotMeta[i] ?: return@firstOrNull false
            val p = players[i]
            m.key == key && m.quality == qualityCode && m.only == only &&
                System.currentTimeMillis() - m.readyAt < 4 * 60_000L &&
                p.mediaItemCount > 0 && p.playerError == null
        }
    }

    private fun toast(msg: String) {
        appContext?.let { Toast.makeText(it, msg, Toast.LENGTH_SHORT).show() }
    }

    fun randomIndex(): Int {
        val q = queue.value
        if (q.size <= 1) return queueIndex.intValue
        var n = (0 until q.size).random()
        if (n == queueIndex.intValue) n = (n + 1) % q.size
        return n
    }

    private fun withRecent(song: MusicHubKit.Song) {
        val next = (listOf(song) + recent.value.filter { !sameSong(it, song) }).take(30)
        recent.value = next
        prefs?.let { saveSongList(it, "recent", next) }
    }

    fun warmNeighbors(index: Int, list: List<MusicHubKit.Song>, only: String) {
        preloadJob?.cancel()
        val gen = ++preloadGen
        if (list.size <= 1) return
        val qualityCode = quality.value
        val targets = mutableListOf<Pair<Int, Int>>()
        val taken = mutableSetOf(activePlayer.intValue)
        val candidates = buildList {
            if (shuffle.value) {
                val nextIdx = plannedNextIndex.intValue.takeIf { it in list.indices && it != index }
                    ?: randomIndex()
                plannedNextIndex.intValue = nextIdx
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
                if (resolved == null || slot == activePlayer.intValue) return@forEach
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
        val qualityCode = quality.value
        val oldActive = activePlayer.intValue
        val oldSong = nowSong.value
        val oldMeta = slotMeta[oldActive]
        val oldBr = actualBr.intValue
        val oldSource = activeSource.value
        // 先立即切界面，不把点击阻塞在网络解析或缓冲上
        queue.value = list
        queueIndex.intValue = index
        nowSong.value = song
        coverPic.value = song.pic
        positionMs.value = 0L
        durationMs.value = song.duration.coerceAtLeast(0) * 1000L
        actualBr.intValue = 0
        activeSource.value = ""
        attempts.intValue = 0
        withRecent(song)
        syncSessionPlayer()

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
                runCatching { oldPlayer.seekTo(0L) }
            }
            activePlayer.intValue = hitSlot
            syncSessionPlayer()
            val target = players[hitSlot]
            runCatching {
                target.seekTo(0L)
                target.setPlaybackSpeed(speed.value)
                target.playWhenReady = true
                target.play()
            }
            actualBr.intValue = hitMeta?.br ?: 0
            activeSource.value = hitMeta?.sourceLabel.orEmpty()
            resolving.value = false
            if (shuffle.value) plannedNextIndex.intValue = randomIndex()
            startPlaybackService()
            warmNeighbors(index, list, only)
            return
        }

        // 未预载：暂停旧曲，把新曲解析后装进空闲播放器
        val oldPlayer = players[oldActive]
        oldPlayer.pause()
        if (oldSong != null && oldPlayer.mediaItemCount > 0 && oldPlayer.playerError == null) {
            runCatching { oldPlayer.seekTo(0L) }
        }
        resolving.value = true
        syncSessionPlayer()
        val resolved = withContext(Dispatchers.IO) { MusicHubKit.resolveFast(song, qualityCode, only) }
        if (token != playToken) return
        resolving.value = false
        syncSessionPlayer()
        if (resolved == null) {
            toast(MusicHubKit.RESOLVE_FAIL)
            return
        }
        if (nowSong.value != song || queueIndex.intValue != index) return
        val loadSlot = (0 until players.size).firstOrNull { it != oldActive } ?: oldActive
        val p = players[loadSlot]
        runCatching {
            p.pause()
            p.stop()
            p.setMediaItem(mediaItemFor(song, resolved.first), 0L)
            p.prepare()
            p.setPlaybackSpeed(speed.value)
            p.playWhenReady = true
        }
        activePlayer.intValue = loadSlot
        syncSessionPlayer()
        slotMeta[loadSlot] = LoadedSlot(
            key = songKey(song),
            quality = qualityCode,
            only = only,
            br = resolved.second,
            sourceLabel = resolved.third,
            readyAt = System.currentTimeMillis(),
        )
        actualBr.intValue = resolved.second
        activeSource.value = resolved.third
        if (shuffle.value) plannedNextIndex.intValue = randomIndex()
        startPlaybackService()
        warmNeighbors(index, list, only)
    }

    fun switchTo(index: Int, list: List<MusicHubKit.Song>, only: String) {
        if (index !in list.indices || index == queueIndex.intValue) return
        preloadJob?.cancel()
        switchJob?.cancel()
        switchJob = scope.launch { playAt(index, list, only) }
    }

    fun togglePlay() {
        if (nowSong.value == null) return
        if (playing.value) mainPlayer().pause() else mainPlayer().play()
    }

    fun playPrev() {
        val q = queue.value
        if (q.isEmpty()) return
        val target = if (shuffle.value) randomIndex() else queueIndex.intValue - 1
        switchTo(target, q, sourceMode.value)
    }

    fun playNext() {
        val q = queue.value
        if (q.isEmpty()) return
        val target = if (shuffle.value) {
            plannedNextIndex.intValue.takeIf { it in q.indices && it != queueIndex.intValue } ?: randomIndex()
        } else {
            queueIndex.intValue + 1
        }
        switchTo(target, q, sourceMode.value)
    }

    fun seekTo(ms: Long) {
        runCatching { mainPlayer().seekTo(ms.coerceAtLeast(0L)) }
        syncSessionPlayer()
    }

    /** 停止播放：暂停、回到开头并清空位置（悬浮窗「关闭音乐」等场景使用）。 */
    fun stopPlayback() {
        preloadJob?.cancel()
        switchJob?.cancel()
        runCatching { mainPlayer().pause() }
        runCatching { mainPlayer().seekTo(0L) }
        positionMs.longValue = 0L
        playing.value = false
        syncSessionPlayer()
    }

    fun setSpeed(s: Float) {
        speed.value = s
        players.forEach { runCatching { it.setPlaybackSpeed(s) } }
        syncSessionPlayer()
    }

    /** 搜索关键词后从第 index 首开始播放（首页歌单大卡用）。 */
    fun playKeyword(kw: String, index: Int = 0, thenPlay: Boolean = true) {
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                runCatching { MusicHubKit.search(kw, 40) }.getOrDefault(emptyList())
            }
            if (list.isEmpty()) {
                toast(MusicHubKit.EMPTY)
                return@launch
            }
            if (thenPlay) playAt(index.coerceIn(0, list.lastIndex), list, sourceMode.value)
        }
    }

    /** 释放全部播放器与 MediaSession（进程退出 / 显式停止播放时调用）。 */
    fun releaseAll() {
        preloadJob?.cancel()
        switchJob?.cancel()
        runCatching { controllerFuture?.cancel(true) }
        controllerFuture = null
        runCatching { mediaController?.release() }
        mediaController = null
        runCatching { mediaSession?.release() }
        mediaSession = null
        sessionPlayer = null
        _players?.forEach { runCatching { it.release() } }
        _players = null
    }
}
