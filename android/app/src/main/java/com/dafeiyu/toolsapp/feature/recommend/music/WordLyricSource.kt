package com.dafeiyu.toolsapp.feature.recommend.music

import android.util.Base64
import com.dafeiyu.toolsapp.feature.news.NewsNet
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.zip.Inflater

/**
 * 逐字歌词的第二数据源（网易云没有 yrc 时使用）：
 *   1) 酷狗 KRC：先按「歌名 + 歌手 + 时长」匹配到正确的歌曲版本，再取逐字 KRC；
 *   2) QQ 音乐 QRC：同样按歌名 / 歌手 / 时长筛候选，再用魔改 DES 解密 QRC。
 * 两个源拿到的逐字歌词都会和网易云的行级 LRC 做文本相似度校验，防止匹配到翻唱 / DJ 版本；
 * 校验通过后直接使用其逐字时间轴（行文本、行时间均来自逐字源本身）。
 */
internal object WordLyricSource {
    private const val UA_DESKTOP =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    private const val UA_MOBILE =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    /** 去掉括号里的补充说明（如「BIGBANG (빅뱅)」「G.E.M. 邓紫棋」的标点空格），只保留字母数字做严格比较。 */
    private fun normKey(s: String): String {
        val core = s.replace(Regex("[（(\\[【].*?[)）\\]】]"), " ")
        return core.filter { it.isLetterOrDigit() }.lowercase()
    }

    private fun normAny(s: String): String = s.filter { it.isLetterOrDigit() }.lowercase()

    private fun artists(s: String): List<String> =
        s.split('/', '、', '&', ',', '，', ';', '；').map { normAny(it) }.filter { it.isNotEmpty() }

    private fun mainArtist(s: String): String =
        s.split('/', '、', '&', ',', '，').map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()

    /** 候选歌曲打分：歌名必须相近，歌手命中加分，时长接近加分（防止选到翻唱 / 加速版）。 */
    private fun score(song: MusicHubKit.Song, candName: String, candArtist: String, candDur: Int): Int {
        val sn = normKey(song.name)
        val cn = normKey(candName)
        if (sn.isEmpty() || cn.isEmpty()) return -1
        var total = when {
            sn == cn -> 60
            cn.contains(sn) || sn.contains(cn) -> 38
            else -> {
                val sn2 = normAny(song.name)
                val cn2 = normAny(candName)
                if (sn2.isNotEmpty() && (cn2 == sn2 || cn2.contains(sn2) || sn2.contains(cn2))) 45 else return -1
            }
        }
        val sa = artists(song.artist)
        val ca = artists(candArtist)
        if (sa.any { a -> ca.any { c -> c.contains(a) || a.contains(c) } }) {
            total += 45
        } else if (sa.any { a -> ca.any { c -> a.length >= 2 && c.length >= 2 && a.take(2) == c.take(2) } }) {
            total += 8
        }
        if (song.duration > 0 && candDur > 0) {
            val dd = kotlin.math.abs(song.duration - candDur)
            total += when {
                dd <= 2 -> 50
                dd <= 6 -> 35
                dd <= 12 -> 10
                else -> -35
            }
        }
        return total
    }

    private fun bag(s: String): Map<Char, Int> {
        val m = HashMap<Char, Int>(128)
        for (c in s) if (c.isLetterOrDigit()) m[c] = (m[c] ?: 0) + 1
        return m
    }

    /** 逐字源文本与网易云 LRC 文本的字袋重合度，确认是同一首歌的同一版歌词。 */
    private fun textSimilar(src: List<MusicHubKit.LrcLine>, base: List<MusicHubKit.LrcLine>): Boolean {
        if (base.isEmpty()) return true
        val a = bag(src.joinToString("") { it.text })
        val b = bag(base.joinToString("") { it.text })
        val la = a.values.sum()
        val lb = b.values.sum()
        if (la == 0 || lb == 0) return false
        if (la < lb * 0.55 || la > lb * 1.9) return false
        var inter = 0
        for ((k, v) in a) {
            val o = b[k] ?: 0
            if (o > 0) inter += minOf(v, o)
        }
        return inter.toDouble() / minOf(la, lb) >= 0.72
    }

    /** 过滤署名 / 版权行与源站自带的「歌名 - 歌手」合成标题行。 */
    private fun clean(song: MusicHubKit.Song, raw: List<MusicHubKit.LrcLine>): List<MusicHubKit.LrcLine> {
        val sn = normKey(song.name)
        val out = ArrayList<MusicHubKit.LrcLine>(raw.size)
        for (l in raw) {
            val t = l.text.trim()
            if (t.isEmpty() || MusicHubKit.isCreditText(t)) continue
            if (l.timeMs <= 400L) {
                val ws = l.words
                val synthetic = ws.isNotEmpty() && ws.all { it.durationMs == ws[0].durationMs } && ws[0].durationMs < 1200
                if (t.contains(" - ") || synthetic) continue
                if (sn.isNotEmpty() && normKey(t).contains(sn) && (t.contains("-") || t.contains("—"))) continue
            }
            out.add(l)
        }
        return out.sortedBy { it.timeMs }
    }

    private fun normText(s: String): String = s.filter { it.isLetterOrDigit() }.lowercase()

    /**
     * 用网易云行级 LRC 的行时间做锚点，校准逐字源的整体时间偏移：
     * 同一首歌在不同平台可能是不同母带（前奏长短不同），逐字时间会整体提前/滞后。
     * 顺序匹配两边的行文本，取「网易云行时间 - 逐字源行时间」的中位数作为整体偏移；
     * 只有偏移明显（≥200ms）且多数行偏差一致（±600ms 内）时才平移，避免误伤。
     */
    private fun alignToBase(
        src: List<MusicHubKit.LrcLine>,
        base: List<MusicHubKit.LrcLine>,
    ): List<MusicHubKit.LrcLine> {
        if (base.isEmpty() || src.isEmpty()) return src
        val deltas = ArrayList<Long>()
        var j = 0
        for (b in base) {
            val bn = normText(b.text)
            if (bn.isEmpty()) continue
            var found = -1
            var k = j
            val limit = minOf(src.size, j + 14)
            while (k < limit) {
                val sn = normText(src[k].text)
                if (sn == bn || (bn.length >= 4 && (sn.contains(bn) || bn.contains(sn)))) {
                    found = k
                    break
                }
                k++
            }
            if (found >= 0) {
                deltas.add(b.timeMs - src[found].timeMs)
                j = found + 1
            }
        }
        if (deltas.size < maxOf(5, base.size / 4)) return src
        val sorted = deltas.sorted()
        val med = sorted[sorted.size / 2]
        val near = deltas.count { kotlin.math.abs(it - med) <= 600L }
        if (near.toDouble() / deltas.size < 0.6 || kotlin.math.abs(med) < 200L) return src
        return src.map { l ->
            l.copy(
                timeMs = (l.timeMs + med).coerceAtLeast(0L),
                words = l.words.map { w -> w.copy(timeMs = (w.timeMs + med).coerceAtLeast(0L)) },
            )
        }
    }

    fun fetch(song: MusicHubKit.Song, base: List<MusicHubKit.LrcLine>): List<MusicHubKit.LrcLine>? {
        if (song.name.isBlank()) return null
        runCatching { kugou(song, base) }.getOrNull()?.takeIf { it.size >= 4 }?.let { return it }
        runCatching { qq(song, base) }.getOrNull()?.takeIf { it.size >= 4 }?.let { return it }
        return null
    }

    // ------------------------------------------------------------ 酷狗 KRC

    private val KRC_LINE = Regex("^\\[(\\d+),(\\d+)](.*)$")
    private val KRC_TAG = Regex("<(\\d+),(\\d+)(?:,[-\\d]+)?>")
    private val KRC_KEY = intArrayOf(
        0x40, 0x47, 0x61, 0x77, 0x5e, 0x32, 0x74, 0x47,
        0x51, 0x36, 0x31, 0x2d, 0xce, 0xd2, 0x6e, 0x69,
    )

    /** KRC：`[行开始ms,行时长]<相对开始,时长,0>文字...`，文字在时间标记之前、时间相对行首。 */
    fun parseKrc(text: String): List<MusicHubKit.LrcLine> {
        val out = ArrayList<MusicHubKit.LrcLine>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            val m = KRC_LINE.find(line) ?: continue
            val start = m.groupValues[1].toLongOrNull() ?: continue
            val dur = m.groupValues[2].toLongOrNull() ?: 0L
            val words = tokensAfter(m.groupValues[3], start, KRC_TAG)
            if (words.isEmpty()) continue
            val txt = words.joinToString("") { it.text }.trim()
            if (txt.isNotEmpty()) out.add(MusicHubKit.LrcLine(start, txt, dur, words))
        }
        return out.sortedBy { it.timeMs }
    }

    private fun decryptKrc(raw: ByteArray): String {
        require(raw.size > 8)
        val body = ByteArray(raw.size - 4)
        for (i in 4 until raw.size) body[i - 4] = (raw[i].toInt() xor KRC_KEY[(i - 4) % 16]).toByte()
        return String(inflateZlib(body), Charsets.UTF_8).trimStart('\uFEFF')
    }

    private fun kugou(song: MusicHubKit.Song, base: List<MusicHubKit.LrcLine>): List<MusicHubKit.LrcLine>? {
        val kw = (song.name + " " + mainArtist(song.artist)).trim()
        val body = NewsNet.get(
            "http://mobilecdn.kugou.com/api/v3/search/song?format=json&keyword=${enc(kw)}&page=1&pagesize=10&showtype=1",
            userAgent = UA_MOBILE, readTimeoutMs = 6_000, connectTimeoutMs = 4_000,
        ).getOrNull() ?: return null
        val info = runCatching { JSONObject(body).optJSONObject("data")?.optJSONArray("info") }.getOrNull() ?: return null
        data class Cand(val hash: String, val score: Int)
        val cands = ArrayList<Cand>()
        for (i in 0 until info.length()) {
            val o = info.optJSONObject(i) ?: continue
            val hash = o.optString("hash")
            if (hash.isEmpty()) continue
            val file = o.optString("filename")
            val name = if (file.contains(" - ")) file.substringAfter(" - ") else file
            val artist = o.optString("singername").ifBlank { file.substringBefore(" - ") }
            val sc = score(song, name, artist, o.optInt("duration", 0))
            if (sc >= 60) cands.add(Cand(hash, sc))
        }
        cands.sortByDescending { it.score }
        for (c in cands.take(2)) {
            val durMs = if (song.duration > 0) song.duration * 1000 else 0
            val sBody = NewsNet.get(
                "https://krcs.kugou.com/search?ver=1&man=yes&client=mobi&keyword=${enc(kw)}&duration=$durMs&hash=${c.hash}",
                userAgent = UA_MOBILE, readTimeoutMs = 6_000, connectTimeoutMs = 4_000,
            ).getOrNull() ?: continue
            val arr = runCatching { JSONObject(sBody).optJSONArray("candidates") }.getOrNull() ?: continue
            for (j in 0 until minOf(arr.length(), 3)) {
                val o = arr.optJSONObject(j) ?: continue
                val cDur = o.optInt("duration", 0)
                if (song.duration > 0 && cDur > 0 && kotlin.math.abs(cDur - song.duration * 1000) > 8_000) continue
                val id = o.optString("id")
                val key = o.optString("accesskey")
                if (id.isEmpty() || key.isEmpty()) continue
                val dBody = NewsNet.get(
                    "https://krcs.kugou.com/download?ver=1&client=mobi&id=${enc(id)}&accesskey=${enc(key)}&fmt=krc&charset=utf8",
                    userAgent = UA_MOBILE, readTimeoutMs = 7_000, connectTimeoutMs = 4_000,
                ).getOrNull() ?: continue
                val b64 = runCatching { JSONObject(dBody).optString("content") }.getOrNull().orEmpty()
                if (b64.length < 64) continue
                val raw = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull() ?: continue
                val text = runCatching { decryptKrc(raw) }.getOrNull() ?: continue
                val parsed = clean(song, parseKrc(text))
                if (parsed.size >= 4 && textSimilar(parsed, base)) return alignToBase(parsed, base)
            }
        }
        return null
    }

    // ------------------------------------------------------------ QQ 音乐 QRC

    private const val QRC_LINE = "^\\[(\\d+),(\\d+)](.*)$"
    private const val QRC_TAG = "\\((\\d+),(\\d+)(?:,[-\\d]+)?\\)"

    /** QRC：`[行开始ms,行时长]文字(绝对开始,时长,0)文字(绝对开始,时长,0)...`，文字在标记之前、时间是绝对毫秒。 */
    fun parseQrc(xml: String): List<MusicHubKit.LrcLine> {
        val key = "LyricContent=\""
        val i = xml.indexOf(key)
        if (i < 0) return emptyList()
        val from = i + key.length
        var end = -1
        var p = from
        while (p < xml.length) {
            val q = xml.indexOf('"', p)
            if (q < 0) break
            var r = q + 1
            while (r < xml.length && xml[r].isWhitespace()) r++
            if (r >= xml.length || xml[r] == '/' || xml[r] == '>') {
                end = q
                break
            }
            p = q + 1
        }
        if (end < 0) return emptyList()
        val content = xml.substring(from, end)
        val lineRe = Regex(QRC_LINE)
        val tagRe = Regex(QRC_TAG)
        val out = ArrayList<MusicHubKit.LrcLine>()
        for (raw in content.lineSequence()) {
            val line = raw.trim()
            val m = lineRe.find(line) ?: continue
            val start = m.groupValues[1].toLongOrNull() ?: continue
            val dur = m.groupValues[2].toLongOrNull() ?: 0L
            val words = tokensBefore(m.groupValues[3], 0L, tagRe)
            if (words.isEmpty()) continue
            val txt = words.joinToString("") { it.text }.trim()
            if (txt.isNotEmpty()) out.add(MusicHubKit.LrcLine(start, txt, dur, words))
        }
        return out.sortedBy { it.timeMs }
    }

    private fun qq(song: MusicHubKit.Song, base: List<MusicHubKit.LrcLine>): List<MusicHubKit.LrcLine>? {
        val kw = (song.name + " " + mainArtist(song.artist)).trim()
        val body = NewsNet.get(
            "https://c.y.qq.com/soso/fcgi-bin/client_search_cp?p=1&n=10&w=${enc(kw)}&format=json&cr=1&new_json=1",
            headers = mapOf("Referer" to "https://y.qq.com/"),
            userAgent = UA_DESKTOP, readTimeoutMs = 6_000, connectTimeoutMs = 4_000,
        ).getOrNull() ?: return null
        val list = runCatching {
            JSONObject(body).optJSONObject("data")?.optJSONObject("song")?.optJSONArray("list")
        }.getOrNull() ?: return null
        data class Cand(val mid: String, val score: Int)
        val cands = ArrayList<Cand>()
        for (i in 0 until list.length()) {
            val o = list.optJSONObject(i) ?: continue
            val mid = o.optString("mid")
            if (mid.isEmpty()) continue
            val sg = o.optJSONArray("singer")
            val artist = buildString {
                if (sg != null) {
                    for (k in 0 until sg.length()) {
                        if (k > 0) append('/')
                        append(sg.optJSONObject(k)?.optString("name").orEmpty())
                    }
                }
            }
            val sc = score(song, o.optString("name"), artist, o.optInt("interval", 0))
            if (sc >= 60) cands.add(Cand(mid, sc))
        }
        cands.sortByDescending { it.score }
        for (c in cands.take(3)) {
            val payload = JSONObject().apply {
                put("comm", JSONObject().apply { put("ct", 19); put("cv", 1859); put("uin", "0") })
                put("req", JSONObject().apply {
                    put("module", "music.musichallSong.PlayLyricInfo")
                    put("method", "GetPlayLyricInfo")
                    put("param", JSONObject().apply {
                        put("songMID", c.mid)
                        put("songID", 0)
                        put("qrc", 1)
                        put("trans", 0)
                        put("roma", 0)
                        put("crypt", 0)
                    })
                })
            }.toString()
            val resp = NewsNet.postJson(
                "https://u.y.qq.com/cgi-bin/musicu.fcg",
                payload,
                mapOf("Referer" to "https://y.qq.com/", "User-Agent" to UA_DESKTOP),
            ).getOrNull() ?: continue
            val hex = runCatching {
                JSONObject(resp).optJSONObject("req")?.optJSONObject("data")?.optString("lyric")
            }.getOrNull().orEmpty()
            if (hex.length < 64) continue
            val xml = runCatching { QqQrc.decryptHex(hex) }.getOrNull() ?: continue
            val parsed = clean(song, parseQrc(xml))
            if (parsed.size >= 4 && textSimilar(parsed, base)) return alignToBase(parsed, base)
        }
        return null
    }

    // ------------------------------------------------------------ 公共解析

    /** 解析「文字在时间标记之前」的逐字行（QRC）：取每段标记前的文字作为该词片内容。 */
    private fun tokensBefore(body: String, baseMs: Long, tag: Regex): List<MusicHubKit.LrcWord> {
        val marks = tag.findAll(body).toList()
        if (marks.isEmpty()) return emptyList()
        val words = ArrayList<MusicHubKit.LrcWord>(marks.size)
        var prev = 0
        for (m in marks) {
            val text = body.substring(prev, m.range.first)
            prev = m.range.last + 1
            val st = m.groupValues[1].toLongOrNull() ?: continue
            val du = m.groupValues[2].toLongOrNull() ?: 0L
            if (text.isNotEmpty()) words.add(MusicHubKit.LrcWord(baseMs + st, du, text))
        }
        return words
    }

    /** 解析「时间标记在文字之前」的逐字行（KRC）：`<开始,时长,0>文字<开始,时长,0>文字...`。 */
    private fun tokensAfter(body: String, baseMs: Long, tag: Regex): List<MusicHubKit.LrcWord> {
        val marks = tag.findAll(body).toList()
        if (marks.isEmpty()) return emptyList()
        val words = ArrayList<MusicHubKit.LrcWord>(marks.size)
        for (i in marks.indices) {
            val m = marks[i]
            val st = m.groupValues[1].toLongOrNull() ?: continue
            val du = m.groupValues[2].toLongOrNull() ?: 0L
            val end = if (i + 1 < marks.size) marks[i + 1].range.first else body.length
            val text = body.substring(m.range.last + 1, end)
            if (text.isNotEmpty()) words.add(MusicHubKit.LrcWord(baseMs + st, du, text))
        }
        return words
    }
}

private fun inflateZlib(bytes: ByteArray): ByteArray {
    val inf = Inflater()
    inf.setInput(bytes)
    val out = ByteArrayOutputStream(bytes.size * 4)
    val buf = ByteArray(8192)
    try {
        while (!inf.finished()) {
            val n = runCatching { inf.inflate(buf) }.getOrDefault(0)
            if (n > 0) out.write(buf, 0, n)
            else if (inf.needsInput() || inf.needsDictionary()) break
        }
    } finally {
        inf.end()
    }
    return out.toByteArray()
}

/** QQ 音乐 QRC 的魔改 DES 解密（公开实现移植：小端密钥位序、0 基 PC-2、专用 IP/FP 表、15 轮 + 末轮不交换）。 */
private object QqQrc {
        private val SBOXES = arrayOf(
            intArrayOf(
                14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
                0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
                4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
                15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13
            ),
            intArrayOf(
                15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
                3, 13, 4, 7, 15, 2, 8, 15, 12, 0, 1, 10, 6, 9, 11, 5,
                0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
                13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9
            ),
            intArrayOf(
                10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
                13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
                13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
                1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12
            ),
            intArrayOf(
                7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
                13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
                10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
                3, 15, 0, 6, 10, 10, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14
            ),
            intArrayOf(
                2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
                14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
                4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
                11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3
            ),
            intArrayOf(
                12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
                10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
                9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
                4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13
            ),
            intArrayOf(
                4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
                13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
                1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
                6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12
            ),
            intArrayOf(
                13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
                1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
                7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
                2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11
            )
        )

        private val E_TABLE = intArrayOf(
            32, 1, 2, 3, 4, 5, 4, 5, 6, 7, 8, 9, 8, 9, 10, 11, 12, 13, 12, 13, 14, 15, 16, 17,
            16, 17, 18, 19, 20, 21, 20, 21, 22, 23, 24, 25, 24, 25, 26, 27, 28, 29, 28, 29, 30, 31, 32, 1
        )

        private val P_TABLE = intArrayOf(
            16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10,
            2, 8, 24, 14, 32, 27, 3, 9, 19, 13, 30, 6, 22, 11, 4, 25
        )

        private val PC1_C = intArrayOf(
            56, 48, 40, 32, 24, 16, 8, 0, 57, 49, 41, 33, 25, 17,
            9, 1, 58, 50, 42, 34, 26, 18, 10, 2, 59, 51, 43, 35
        )

        private val PC1_D = intArrayOf(
            62, 54, 46, 38, 30, 22, 14, 6, 61, 53, 45, 37, 29, 21,
            13, 5, 60, 52, 44, 36, 28, 20, 12, 4, 27, 19, 11, 3
        )

        private val SHIFT = intArrayOf(
            1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1
        )

        private val PC2 = intArrayOf(
            13, 16, 10, 23, 0, 4, 2, 27, 14, 5, 20, 9, 22, 18, 11, 3, 25, 7, 15, 6, 26, 19, 12, 1,
            40, 51, 30, 36, 46, 54, 29, 39, 50, 44, 32, 47, 43, 48, 38, 55, 33, 52, 45, 41, 49, 35, 28, 31
        )

        private val BLOCK_IP = intArrayOf(
            34, 42, 50, 58, 2, 10, 18, 26, 36, 44, 52, 60, 4, 12, 20, 28, 38, 46, 54, 62, 6, 14, 22, 30, 40, 48, 56, 64, 8, 16, 24, 32,
            33, 41, 49, 57, 1, 9, 17, 25, 35, 43, 51, 59, 3, 11, 19, 27, 37, 45, 53, 61, 5, 13, 21, 29, 39, 47, 55, 63, 7, 15, 23, 31
        )

        private val BLOCK_INV_IP = intArrayOf(
            37, 5, 45, 13, 53, 21, 61, 29, 38, 6, 46, 14, 54, 22, 62, 30, 39, 7, 47, 15, 55, 23, 63, 31, 40, 8, 48, 16, 56, 24, 64, 32,
            33, 1, 41, 9, 49, 17, 57, 25, 34, 2, 42, 10, 50, 18, 58, 26, 35, 3, 43, 11, 51, 19, 59, 27, 36, 4, 44, 12, 52, 20, 60, 28
        )
    private const val M = 0xffffffffL

    private fun applyP(inp: Long): Long {
        var out = 0L
        for (i in 0 until 32) {
            if (inp and (1L shl (32 - P_TABLE[i])) != 0L) out = out or (1L shl (31 - i))
        }
        return out and M
    }

    private val SP: Array<LongArray> = Array(8) { g ->
        LongArray(64) { six ->
            val row = ((six and 0x20) shr 4) or (six and 1)
            val col = (six shr 1) and 0xf
            applyP(SBOXES[g][row * 16 + col].toLong() shl (28 - g * 4))
        }
    }

    private fun keyBit(key: ByteArray, pos: Int): Int {
        val wi = pos shr 5
        val bw = pos and 31
        return ((key[wi * 4 + 3 - (bw shr 3)].toInt() and 0xff) shr (7 - (bw and 7))) and 1
    }

    private fun rot28(v: Long, sh: Int): Long {
        val m = v and 0xfffffff0L
        return ((m shl sh) or (m ushr (28 - sh))) and 0xfffffff0L
    }

    private fun makeRoundKeys(key: ByteArray, mode: Char): Array<LongArray> {
        var c = 0L
        var d = 0L
        var cm = 1L shl 27
        var dm = 1L shl 27
        for (i in 0 until 28) {
            if (keyBit(key, PC1_C[i]) == 1) c = c or cm
            if (keyBit(key, PC1_D[i]) == 1) d = d or dm
            cm = cm ushr 1
            dm = dm ushr 1
        }
        c = (c shl 4) and M
        d = (d shl 4) and M
        val keys = Array(16) { LongArray(2) }
        for (rnd in 0 until 16) {
            c = rot28(c, SHIFT[rnd])
            d = rot28(d, SHIFT[rnd])
            val slot = if (mode == 'd') 15 - rnd else rnd
            var hi = 0L
            var lo = 0L
            for (k in 0 until 48) {
                val p = PC2[k]
                val bit = if (p < 28) ((c ushr (31 - p)) and 1L) else ((d ushr (31 - (p - 27))) and 1L)
                if (bit == 1L) {
                    if (k < 24) hi = hi or (1L shl (23 - k)) else lo = lo or (1L shl (47 - k))
                }
            }
            keys[slot][0] = hi
            keys[slot][1] = lo
        }
        return keys
    }

    private fun blockBit(hi: Long, lo: Long, idx: Int): Int =
        if (idx <= 32) ((hi ushr (32 - idx)) and 1L).toInt() else ((lo ushr (64 - idx)) and 1L).toInt()

    private fun fF(r32: Long, sk: LongArray): Long {
        var exHi = 0L
        var exLo = 0L
        var hm = 1L shl 23
        var lm = 1L shl 23
        for (i in 0 until 24) {
            if ((r32 ushr (32 - E_TABLE[i])) and 1L != 0L) exHi = exHi or hm
            if ((r32 ushr (32 - E_TABLE[i + 24])) and 1L != 0L) exLo = exLo or lm
            hm = hm ushr 1
            lm = lm ushr 1
        }
        exHi = (exHi xor sk[0]) and M
        exLo = (exLo xor sk[1]) and M
        return (SP[0][((exHi ushr 18) and 0x3f).toInt()] or
            SP[1][((exHi ushr 12) and 0x3f).toInt()] or
            SP[2][((exHi ushr 6) and 0x3f).toInt()] or
            SP[3][(exHi and 0x3f).toInt()] or
            SP[4][((exLo ushr 18) and 0x3f).toInt()] or
            SP[5][((exLo ushr 12) and 0x3f).toInt()] or
            SP[6][((exLo ushr 6) and 0x3f).toInt()] or
            SP[7][(exLo and 0x3f).toInt()]) and M
    }

    private fun cryptBlock(inp: ByteArray, keys: Array<LongArray>): ByteArray {
        var hi = 0L
        var lo = 0L
        for (i in 0 until 4) hi = ((hi shl 8) or (inp[i].toLong() and 0xff)) and M
        for (i in 4 until 8) lo = ((lo shl 8) or (inp[i].toLong() and 0xff)) and M
        var l = 0L
        var r = 0L
        var lm = 1L shl 31
        var rm = 1L shl 31
        for (i in 0 until 64) {
            if (blockBit(hi, lo, BLOCK_IP[i]) == 1) {
                if (i < 32) l = l or lm else r = r or rm
            }
            if (i == 31) {
                lm = 1L shl 31
                rm = 1L shl 31
            } else {
                lm = lm ushr 1
                rm = rm ushr 1
            }
        }
        for (rnd in 0 until 15) {
            val nl = r
            val nr = (l xor fF(r, keys[rnd])) and M
            l = nl
            r = nr
        }
        l = (l xor fF(r, keys[15])) and M
        var oh = 0L
        var ol = 0L
        lm = 1L shl 31
        rm = 1L shl 31
        for (i in 0 until 64) {
            if (blockBit(l, r, BLOCK_INV_IP[i]) == 1) {
                if (i < 32) oh = oh or lm else ol = ol or rm
            }
            if (i == 31) {
                lm = 1L shl 31
                rm = 1L shl 31
            } else {
                lm = lm ushr 1
                rm = rm ushr 1
            }
        }
        val out = ByteArray(8)
        for (i in 0 until 4) {
            out[i] = ((oh ushr (24 - i * 8)) and 0xff).toByte()
            out[4 + i] = ((ol ushr (24 - i * 8)) and 0xff).toByte()
        }
        return out
    }

    private val KS: Array<Array<LongArray>> = arrayOf(
        makeRoundKeys("!@#)(NHL".toByteArray(Charsets.UTF_8), 'd'),
        makeRoundKeys("123ZXC!@".toByteArray(Charsets.UTF_8), 'e'),
        makeRoundKeys("!@#)(*$%".toByteArray(Charsets.UTF_8), 'd'),
    )

    fun decryptHex(hex: String): String {
        val h = hex.trim()
        if (h.length < 64 || h.length % 2 != 0) return ""
        for (c in h) if (Character.digit(c, 16) < 0) return ""
        val enc = ByteArray(h.length / 2) { i ->
            ((Character.digit(h[i * 2], 16) shl 4) or Character.digit(h[i * 2 + 1], 16)).toByte()
        }
        val dec = ByteArrayOutputStream(enc.size)
        var off = 0
        while (off + 8 <= enc.size) {
            val block = enc.copyOfRange(off, off + 8)
            val t1 = cryptBlock(block, KS[0])
            val t2 = cryptBlock(t1, KS[1])
            dec.write(cryptBlock(t2, KS[2]))
            off += 8
        }
        return String(inflateZlib(dec.toByteArray()), Charsets.UTF_8).trimStart('\uFEFF')
    }
}
