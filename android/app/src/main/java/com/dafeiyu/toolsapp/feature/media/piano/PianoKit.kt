package com.dafeiyu.toolsapp.feature.media.piano

import kotlin.math.pow

/** 电子琴（yo8 证据：88键/延音/原声钢琴·电钢琴切换）。 */
object PianoKit {
    const val TITLE = "电子琴"
    const val KEY_COUNT = 88
    const val FIRST_MIDI = 21
    val TIMBRES = listOf("原声钢琴", "电钢琴")
    const val SUSTAIN = "延音"

    private val NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val BLACK = setOf(1, 3, 6, 8, 10)

    data class PianoKey(val midi: Int, val name: String, val black: Boolean, val x: Float, val width: Float)

    fun midiOf(index: Int): Int = FIRST_MIDI + index

    fun noteName(midi: Int): String = NAMES[((midi % 12) + 12) % 12] + ((midi / 12) - 1)

    fun isBlack(midi: Int): Boolean = BLACK.contains(((midi % 12) + 12) % 12)

    fun frequency(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /** x/width 以白键宽度为单位，供 Canvas 按任意宽度绘制。 */
    fun layout(): List<PianoKey> {
        val keys = ArrayList<PianoKey>(KEY_COUNT)
        var whiteBefore = 0
        for (i in 0 until KEY_COUNT) {
            val midi = midiOf(i)
            if (isBlack(midi)) {
                keys.add(PianoKey(midi, noteName(midi), true, whiteBefore - 0.31f, 0.62f))
            } else {
                keys.add(PianoKey(midi, noteName(midi), false, whiteBefore.toFloat(), 1f))
                whiteBefore++
            }
        }
        return keys
    }

    fun whiteCount(): Int = layout().count { !it.black }
}
