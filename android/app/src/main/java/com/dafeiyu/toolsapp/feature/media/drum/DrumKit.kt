package com.dafeiyu.toolsapp.feature.media.drum

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** 打击垫（gl3 证据）：8×8 网格、16 音色名、发声/震动/音量设置。 */
object DrumKit {
    const val TITLE = "打击垫"
    const val GRID = 8
    const val PAD_COUNT = GRID * GRID
    const val SAMPLE_RATE = 44100

    val NAMES = listOf(
        "镲", "叮", "开", "闭", "沙", "高嗵", "中嗵", "康",
        "击", "低嗵", "铃", "特", "边", "拍", "底", "军",
    )

    const val SETTINGS_TITLE = "打击垫设置"
    const val SETTINGS_SUB = "发声、震动与音量仅影响本页打击垫"
    const val SOUND = "发声"
    const val SOUND_SUB = "点击垫片播放合成音色"
    const val MUTE_SUB = "已静音，仅保留视觉反馈"
    const val VIBRATE = "震动"
    const val VIBRATE_SUB = "点击垫片触发触觉反馈"
    const val VIBRATE_OFF = "已关闭，不会震动"
    const val VOLUME = "音量"

    enum class Kind {
        CRASH, RIDE, HAT_OPEN, HAT_CLOSED, SHAKER, TOM_HIGH, TOM_MID, CONGA,
        CLICK, TOM_LOW, COWBELL, RIM, SIDE, CLAP, KICK, SNARE,
    }

    fun nameOf(index: Int): String = NAMES[((index % NAMES.size) + NAMES.size) % NAMES.size]

    fun kindOf(index: Int): Kind = Kind.entries[((index % NAMES.size) + NAMES.size) % NAMES.size]

    fun render(kind: Kind, sampleRate: Int = SAMPLE_RATE, volume: Float = 0.8f): ShortArray {
        fun synth(ms: Int, amp: Float = 0.7f, body: (Double) -> Double): ShortArray {
            val count = (sampleRate * ms / 1000.0).toInt().coerceAtLeast(1)
            val out = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / count
                out[i] = (body(t) * exp(-3.2 * progress) * amp * volume * Short.MAX_VALUE)
                    .toInt().coerceIn(-32767, 32767).toShort()
            }
            return out
        }
        var noise = 0x9E3779B9.toInt()
        fun nextNoise(): Double {
            noise = noise xor (noise shl 13)
            noise = noise xor (noise ushr 17)
            noise = noise xor (noise shl 5)
            return if (noise and 1 == 1) 1.0 else -1.0
        }
        return when (kind) {
            Kind.KICK -> synth(300, 0.85f) { t ->
                val f = 150.0 * exp(-18.0 * t) + 48.0
                sin(2 * PI * f * t)
            }
            Kind.SNARE -> synth(200, 0.65f) { t -> nextNoise() * 0.7 + sin(2 * PI * 185 * t) * 0.3 }
            Kind.HAT_CLOSED -> synth(60, 0.45f) { nextNoise() }
            Kind.HAT_OPEN -> synth(350, 0.45f) { nextNoise() }
            Kind.CRASH -> synth(900, 0.5f) { nextNoise() }
            Kind.RIDE -> synth(600, 0.35f) { t -> nextNoise() * 0.4 + (if (sin(2 * PI * 5200 * t) >= 0) 1.0 else -1.0) * 0.3 }
            Kind.SHAKER -> synth(120, 0.35f) { nextNoise() }
            Kind.TOM_HIGH -> synth(250, 0.7f) { t -> sin(2 * PI * (220 * exp(-8 * t) + 90) * t) }
            Kind.TOM_MID -> synth(260, 0.7f) { t -> sin(2 * PI * (165 * exp(-8 * t) + 75) * t) }
            Kind.TOM_LOW -> synth(300, 0.75f) { t -> sin(2 * PI * (110 * exp(-7 * t) + 55) * t) }
            Kind.CONGA -> synth(180, 0.7f) { t -> sin(2 * PI * (300 * exp(-12 * t) + 160) * t) }
            Kind.CLICK -> synth(30, 0.4f) { t -> if (sin(2 * PI * 2000 * t) >= 0) 1.0 else -1.0 }
            Kind.COWBELL -> synth(250, 0.4f) { t ->
                ((if (sin(2 * PI * 800 * t) >= 0) 1.0 else -1.0) + (if (sin(2 * PI * 1200 * t) >= 0) 1.0 else -1.0)) * 0.5
            }
            Kind.RIM -> synth(60, 0.5f) { t -> nextNoise() * 0.5 + sin(2 * PI * 800 * t) * 0.5 }
            Kind.SIDE -> synth(50, 0.45f) { t -> if (sin(2 * PI * 1000 * t) >= 0) 1.0 else -1.0 }
            Kind.CLAP -> synth(150, 0.5f) { t ->
                val gate = if (t < 0.03 || (t in 0.05..0.08) || (t in 0.10..0.14)) 1.0 else 0.2
                nextNoise() * gate
            }
        }
    }
}
