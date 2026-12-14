package com.dafeiyu.toolsapp.feature.media.retro

/** 复古游戏音效（vr5 类缺失；标题/描述取自路由表，波形合成实现为推断）。 */
object RetroKit {
    const val TITLE = "复古游戏音效"
    const val DESC = "本地波形合成 · 试听 · WAV导出"
    const val EXPORT_PERMISSION = "导出音效需要存储权限，用于将 WAV 保存到 Download/大肥鱼 文件夹。"
    const val PLAY = "试听"
    const val SAVE = "WAV导出"
    const val SAMPLE_RATE = 44100

    enum class Wave { SQUARE, NOISE, SWEEP }

    data class Sfx(
        val name: String,
        val wave: Wave,
        val startHz: Double,
        val endHz: Double,
        val durationMs: Int,
        val duty: Double = 0.5,
    )

    val PRESETS = listOf(
        Sfx("金币", Wave.SQUARE, 988.0, 1319.0, 140),
        Sfx("跳跃", Wave.SWEEP, 330.0, 880.0, 180),
        Sfx("受伤", Wave.SQUARE, 440.0, 110.0, 220),
        Sfx("激光", Wave.SWEEP, 1600.0, 220.0, 200),
        Sfx("爆炸", Wave.NOISE, 1.0, 1.0, 450),
        Sfx("胜利", Wave.SQUARE, 523.0, 1047.0, 400),
        Sfx("升级", Wave.SQUARE, 659.0, 1568.0, 320),
        Sfx("拾取", Wave.SQUARE, 784.0, 1047.0, 120),
    )

    fun render(sfx: Sfx, sampleRate: Int = SAMPLE_RATE): ShortArray {
        val count = (sampleRate * sfx.durationMs / 1000.0).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        var noise = 0x2545F491
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = sfx.startHz + (sfx.endHz - sfx.startHz) * progress
            val envelope = (1.0 - progress).coerceIn(0.0, 1.0)
            val sample = when (sfx.wave) {
                Wave.SQUARE -> {
                    phase += freq / sampleRate
                    if (phase >= 1.0) phase -= 1.0
                    if (phase < sfx.duty) 1.0 else -1.0
                }
                Wave.SWEEP -> {
                    phase += freq / sampleRate
                    if (phase >= 1.0) phase -= 1.0
                    if (phase < 0.5) 1.0 else -1.0
                }
                Wave.NOISE -> {
                    noise = noise xor (noise shl 13)
                    noise = noise xor (noise ushr 17)
                    noise = noise xor (noise shl 5)
                    if (noise and 1 == 1) 1.0 else -1.0
                }
            }
            out[i] = (sample * envelope * 0.45 * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun wav(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataSize = samples.size * 2
        val out = ByteArray(44 + dataSize)
        fun putInt(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            out[offset + 2] = ((value ushr 16) and 0xFF).toByte()
            out[offset + 3] = ((value ushr 24) and 0xFF).toByte()
        }
        fun putShort(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        }
        "RIFF".forEachIndexed { i, c -> out[i] = c.code.toByte() }
        putInt(4, 36 + dataSize)
        "WAVE".forEachIndexed { i, c -> out[8 + i] = c.code.toByte() }
        "fmt ".forEachIndexed { i, c -> out[12 + i] = c.code.toByte() }
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, sampleRate)
        putInt(28, sampleRate * 2)
        putShort(32, 2)
        putShort(34, 16)
        "data".forEachIndexed { i, c -> out[36 + i] = c.code.toByte() }
        putInt(40, dataSize)
        for (i in samples.indices) {
            val v = samples[i].toInt()
            out[44 + i * 2] = (v and 0xFF).toByte()
            out[44 + i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
        }
        return out
    }

    fun fileName(name: String): String = "sfx_$name.wav"
}
