package com.dafeiyu.toolsapp.feature.recommend.movie

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy

/** 直播线路加载进度跟踪：记录已收到的字节数与最近一次收到数据的时间，用于区分「慢但在走」与「静默卡死」。 */
internal class LiveLoadTracker {
    @Volatile var bytes: Long = 0L
    @Volatile var lastAt: Long = android.os.SystemClock.elapsedRealtime()

    /** 当前生效的 UA 序号：某条线路成功用某个 UA 后，后续分片直接复用，避免反复 403。 */
    @Volatile var uaIndex: Int = 0

    fun reset() {
        bytes = 0L
        lastAt = 0L
        uaIndex = 0
    }

    fun add(n: Int) {
        bytes += n
        lastAt = android.os.SystemClock.elapsedRealtime()
    }
}

/**
 * 直播 UA 轮询：不少直播源对 PC/手机浏览器 UA 返回 403，只认播放器客户端 UA。
 * 顺序即尝试顺序，前一个被拒（401/403/406/451）就换下一个。
 */
internal val LIVE_USER_AGENTS: List<String> = listOf(
    "ExoPlayerLib/1.5.1",
    "okhttp/4.12.0",
    "Lavf/60.16.100",
    FreeMovieKit.USER_AGENT,
)

private fun isUaRejected(error: Throwable): Boolean {
    if (error !is HttpDataSource.InvalidResponseCodeException) return false
    return error.responseCode in setOf(401, 403, 406, 451)
}

/** 包一层 DataSource，把每次读到的字节数上报给 [LiveLoadTracker]，并在 UA 被拒时自动换 UA 重试。 */
internal class TrackingDataSource(
    private val upstreams: List<DataSource>,
    private val tracker: LiveLoadTracker,
) : DataSource {
    private var active: DataSource? = null
    private var openedSpec: DataSpec? = null

    constructor(upstream: DataSource, tracker: LiveLoadTracker) : this(listOf(upstream), tracker)

    override fun addTransferListener(transferListener: TransferListener) {
        upstreams.forEach { it.addTransferListener(transferListener) }
    }

    override fun open(dataSpec: DataSpec): Long {
        openedSpec = dataSpec
        var index = tracker.uaIndex.coerceIn(0, upstreams.size - 1)
        var lastError: Throwable? = null
        while (index < upstreams.size) {
            val source = upstreams[index]
            try {
                val length = source.open(dataSpec)
                tracker.uaIndex = index
                active = source
                tracker.add(1)
                return length
            } catch (e: Throwable) {
                lastError = e
                if (!isUaRejected(e)) throw e
                runCatching { source.close() }
                index += 1
            }
        }
        throw lastError ?: HttpDataSource.HttpDataSourceException(
            "no data source",
            DataSpec(Uri.EMPTY),
            HttpDataSource.HttpDataSourceException.TYPE_OPEN,
        )
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val source = active ?: return C.RESULT_END_OF_INPUT
        val n = source.read(buffer, offset, length)
        if (n > 0) tracker.add(n)
        return n
    }

    override fun getUri(): Uri? = active?.uri

    override fun close() {
        val current = active
        active = null
        openedSpec = null
        current?.let { runCatching { it.close() } }
    }
}

/** 直播专用的数据源工厂：按 [LIVE_USER_AGENTS] 生成多套 HttpDataSource，供 [TrackingDataSource] 轮询 UA。 */
internal class LiveDataSourceFactory(
    private val tracker: LiveLoadTracker,
    private val connectTimeoutMs: Int = 6_000,
    private val readTimeoutMs: Int = 8_000,
) : DataSource.Factory {
    private val factories: List<DataSource.Factory> = LIVE_USER_AGENTS.map { ua ->
        DefaultHttpDataSource.Factory()
            .setUserAgent(ua)
            .setConnectTimeoutMs(connectTimeoutMs)
            .setReadTimeoutMs(readTimeoutMs)
            .setAllowCrossProtocolRedirects(true)
    }

    override fun createDataSource(): DataSource =
        TrackingDataSource(factories.map { it.createDataSource() }, tracker)
}
