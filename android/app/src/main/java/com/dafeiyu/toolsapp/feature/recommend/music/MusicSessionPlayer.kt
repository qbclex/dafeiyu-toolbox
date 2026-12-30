package com.dafeiyu.toolsapp.feature.recommend.music

import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * 系统媒体胶囊 / MediaStyle 通知专用的播放器视图。
 *
 * 应用为了「三路播放器轮换 + 预加载邻居」并没有把整个播放队列交给某个 ExoPlayer，
 * 而系统媒体控制（上一首 / 下一首 / 播放列表 / 拖动进度）读取的是 MediaSession 绑定播放器的
 * 播放列表与命令。这里用 [SimpleBasePlayer] 把 [MusicPlaybackCore] 的队列暴露成一份虚拟播放列表，
 * 并把上一首 / 下一首 / 选曲 / 暂停等命令转回 MusicPlaybackCore 的统一控制入口，
 * 保证桌面媒体胶囊的按钮、播放列表与 App 内完全一致。
 */
@OptIn(UnstableApi::class)
internal class MusicSessionPlayer : SimpleBasePlayer(Looper.getMainLooper()) {

    private val commands: Player.Commands = Player.Commands.Builder()
        .add(Player.COMMAND_PLAY_PAUSE)
        .add(Player.COMMAND_STOP)
        .add(Player.COMMAND_SEEK_TO_PREVIOUS)
        .add(Player.COMMAND_SEEK_TO_NEXT)
        .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        .add(Player.COMMAND_SEEK_TO_MEDIA_ITEM)
        .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
        .add(Player.COMMAND_GET_TIMELINE)
        .add(Player.COMMAND_GET_METADATA)
        .add(Player.COMMAND_SET_REPEAT_MODE)
        .add(Player.COMMAND_SET_SHUFFLE_MODE)
        .add(Player.COMMAND_SET_SPEED_AND_PITCH)
        .add(Player.COMMAND_RELEASE)
        .build()

    fun refresh() {
        runCatching { invalidateState() }
    }

    private fun songItem(song: MusicHubKit.Song, index: Int): MediaItemData {
        val meta = MediaMetadata.Builder()
            .setTitle(song.name)
            .setArtist(song.artist)
            .setAlbumTitle(song.album.ifBlank { null })
            .setIsPlayable(true)
            .apply {
                if (song.duration > 0) setDurationMs(song.duration * 1000L)
                if (song.pic.isNotBlank()) {
                    runCatching { setArtworkUri(Uri.parse(song.pic)) }
                }
            }
            .build()
        val item = MediaItem.Builder()
            .setMediaId(song.rid.toString().ifBlank { song.urlId })
            .setMediaMetadata(meta)
            .build()
        return MediaItemData.Builder("${song.rid}|${song.urlId}|$index")
            .setMediaItem(item)
            .setMediaMetadata(meta)
            .setIsSeekable(true)
            .setDurationUs(if (song.duration > 0) song.duration * 1_000_000L else C.TIME_UNSET)
            .setDefaultPositionUs(0L)
            .build()
    }

    override fun getState(): State {
        val core = MusicPlaybackCore
        val q = core.queue.value
        val song = core.nowSong.value
        val main = runCatching { core.mainPlayer() }.getOrNull()
        val playWhenReady = runCatching { main?.playWhenReady == true }.getOrDefault(false) || core.playing.value
        val playbackState = when {
            song == null -> Player.STATE_IDLE
            core.resolving.value -> Player.STATE_BUFFERING
            else -> when (main?.playbackState) {
                Player.STATE_READY -> Player.STATE_READY
                Player.STATE_BUFFERING -> Player.STATE_BUFFERING
                Player.STATE_ENDED -> Player.STATE_ENDED
                else -> if (playWhenReady) Player.STATE_READY else Player.STATE_IDLE
            }
        }
        val playlist = if (q.isEmpty()) emptyList() else q.mapIndexed { i, s -> songItem(s, i) }
        val index = if (q.isEmpty()) 0 else core.queueIndex.intValue.coerceIn(0, q.lastIndex)
        val posSupplier = PositionSupplier {
            runCatching { core.mainPlayer().currentPosition }.getOrDefault(core.positionMs.longValue)
                .coerceAtLeast(0L)
        }
        val builder = State.Builder()
            .setAvailableCommands(commands)
            .setPlayWhenReady(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(playbackState)
            .setPlaybackSuppressionReason(Player.PLAYBACK_SUPPRESSION_REASON_NONE)
            .setRepeatMode(if (core.repeatOne.value) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_ALL)
            .setShuffleModeEnabled(core.shuffle.value)
            .setIsLoading(core.resolving.value || main?.isLoading == true)
            .setSeekBackIncrementMs(15_000L)
            .setSeekForwardIncrementMs(15_000L)
            .setMaxSeekToPreviousPositionMs(Long.MAX_VALUE)
            .setPlaybackParameters(PlaybackParameters(core.speed.value))
            .setAudioAttributes(AudioAttributes.DEFAULT)
            .setAudioSessionId(runCatching { main?.audioSessionId ?: 0 }.getOrDefault(0))
            .setVolume(1f)
            .setPlaylist(playlist)
            .setCurrentMediaItemIndex(index)
            .setContentPositionMs(posSupplier)
        if (q.isEmpty()) {
            builder.setPlaybackState(Player.STATE_IDLE)
        }
        return builder.build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        val core = MusicPlaybackCore
        android.util.Log.d(
            "MusicSessionDbg",
            "handleSetPlayWhenReady($playWhenReady) playing=${core.playing.value} idx=${core.queueIndex.intValue} song=${core.nowSong.value?.name}",
            Throwable("trace"),
        )
        if (core.nowSong.value != null) {
            val playing = core.playing.value || runCatching { core.mainPlayer().playWhenReady }.getOrDefault(false)
            if (playWhenReady != playing) core.togglePlay()
        }
        refresh()
        return Futures.immediateVoidFuture()
    }

    override fun handlePrepare(): ListenableFuture<*> = Futures.immediateVoidFuture()

    override fun handleStop(): ListenableFuture<*> {
        val core = MusicPlaybackCore
        android.util.Log.d("MusicSessionDbg", "handleStop() song=${core.nowSong.value?.name}", Throwable("trace"))
        runCatching { core.mainPlayer().pause() }
        core.refreshSession()
        return Futures.immediateVoidFuture()
    }

    override fun handleRelease(): ListenableFuture<*> = Futures.immediateVoidFuture()

    override fun handleSetRepeatMode(repeatMode: Int): ListenableFuture<*> {
        MusicPlaybackCore.setRepeatMode(repeatMode == Player.REPEAT_MODE_ONE)
        return Futures.immediateVoidFuture()
    }

    override fun handleSetShuffleModeEnabled(shuffleModeEnabled: Boolean): ListenableFuture<*> {
        MusicPlaybackCore.setShuffle(shuffleModeEnabled)
        return Futures.immediateVoidFuture()
    }

    override fun handleSetPlaybackParameters(playbackParameters: PlaybackParameters): ListenableFuture<*> {
        MusicPlaybackCore.setSpeed(playbackParameters.speed)
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val core = MusicPlaybackCore
        val q = core.queue.value
        when (seekCommand) {
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> core.playNext()
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> core.playPrev()
            else -> {
                if (mediaItemIndex in q.indices && mediaItemIndex != core.queueIndex.intValue) {
                    core.switchTo(mediaItemIndex, q, core.sourceMode.value)
                } else if (positionMs != C.TIME_UNSET) {
                    core.seekTo(positionMs)
                }
            }
        }
        refresh()
        return Futures.immediateVoidFuture()
    }
}
