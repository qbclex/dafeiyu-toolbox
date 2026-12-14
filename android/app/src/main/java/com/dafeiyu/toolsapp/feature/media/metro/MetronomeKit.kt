package com.dafeiyu.toolsapp.feature.media.metro

/** 节拍器（y47 证据）：速度·BPM / 拍号·每小节拍数 / 播放 / 反馈。 */
object MetronomeKit {
    const val TITLE = "节拍器"
    const val SETTINGS_TITLE = "节拍器设置"
    const val TEMPO = "速度 · BPM"
    const val BEATS = "拍号 · 每小节拍数"
    const val PLAY = "播放"
    const val STOP = "停止"
    const val FEEDBACK = "反馈"
    const val SOUND = "发声"
    const val VIBRATE = "震动"

    const val MIN_BPM = 30
    const val MAX_BPM = 240
    val BEAT_OPTIONS = listOf(2, 3, 4, 6)

    fun intervalMs(bpm: Int): Long = (60_000.0 / bpm.coerceIn(MIN_BPM, MAX_BPM)).toLong()

    fun tempoText(bpm: Int, beats: Int): String = "$bpm BPM · $beats/4"

    fun isAccent(beatIndex: Int): Boolean = beatIndex == 0

    fun clampBpm(bpm: Int): Int = bpm.coerceIn(MIN_BPM, MAX_BPM)
}
