package com.dafeiyu.toolsapp.feature.tools.media

import android.graphics.Bitmap
import android.graphics.Bitmap.Config

/**
 * LSB 隐形水印 —— 完整还原自 APK。
 *
 * `f(Landroid/graphics/Bitmap;Ljava/lang/String;)Landroid/graphics/Bitmap;`
 * `.array-data 1` 里的 `0x54 0x57 0x4C 0x53` = ASCII `"TWLS"`。
 *
 * ```
 * offset 0..3   "TWLS"                    魔数
 * offset 4..7   正文字节数，大端 int32
 * offset 8..    正文，UTF-8
 * ```
 * 嵌入方式：把载荷按 **MSB-first** 展开成比特流，每像素依次写入
 * **R → G → B** 三个通道的最低位（`ch = (ch and 0xFE) or bit`），
 * **alpha 通道不动**。每像素 3 bit，写满即停。
 *
 * 这里保持同样行为，另用 [canEmbed] 供 UI 预判。
 */
object LsbWatermark {

    private val MAGIC = byteArrayOf(0x54, 0x57, 0x4C, 0x53) // "TWLS"
    private const val HEADER_SIZE = 8

    /** 一份原尺寸 ARGB_8888 能装下的正文字节数 */
    fun capacity(width: Int, height: Int): Int =
        (width.toLong() * height * 3 / 8).toInt() - HEADER_SIZE

    fun canEmbed(width: Int, height: Int, text: String): Boolean =
        text.toByteArray(Charsets.UTF_8).size <= capacity(width, height)

    fun embed(source: Bitmap, text: String): Bitmap {
        val body = text.toByteArray(Charsets.UTF_8)
        val header = ByteArray(HEADER_SIZE)
        System.arraycopy(MAGIC, 0, header, 0, 4)
        val n = body.size
        header[4] = ((n ushr 24) and 0xFF).toByte()
        header[5] = ((n ushr 16) and 0xFF).toByte()
        header[6] = ((n ushr 8) and 0xFF).toByte()
        header[7] = (n and 0xFF).toByte()

        val payload = concat(header, body)
        val totalBits = payload.size * 8

        val w = source.width
        val h = source.height
        val px = IntArray(w * h)
        source.getPixels(px, 0, w, 0, 0, w, h)

        var bit = 0
        var i = 0
        while (i < px.size && bit < totalBits) {
            val c = px[i]
            val a = (c ushr 24) and 0xFF
            var r = (c ushr 16) and 0xFF
            var g = (c ushr 8) and 0xFF
            var b = c and 0xFF

            if (bit < totalBits) {
                r = (r and 0xFE) or bitAt(payload, bit)
                bit++
            }
            if (bit < totalBits) {
                g = (g and 0xFE) or bitAt(payload, bit)
                bit++
            }
            if (bit < totalBits) {
                b = (b and 0xFE) or bitAt(payload, bit)
                bit++
            }
            px[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            i++
        }

        val out = Bitmap.createBitmap(w, h, Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * 加入它是为了让 [embed] 能被自动化测试自证（见 LsbWatermarkTest）。
     *
     * 返回 null 表示没找到 `TWLS` 魔数或长度字段越界。
     */
    fun extract(watermarked: Bitmap): String? {
        val w = watermarked.width
        val h = watermarked.height
        val px = IntArray(w * h)
        watermarked.getPixels(px, 0, w, 0, 0, w, h)

        // 先把整幅图的最低位流解出来（每像素 R,G,B 三比特）
        val bits = IntArray(px.size * 3)
        var k = 0
        for (c in px) {
            bits[k++] = (c ushr 16) and 1
            bits[k++] = (c ushr 8) and 1
            bits[k++] = c and 1
        }

        val header = ByteArray(HEADER_SIZE)
        for (j in header.indices) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[j * 8 + b]
            }
            header[j] = v.toByte()
        }
        if (!header.copyOfRange(0, 4).contentEquals(MAGIC)) return null

        val len = ((header[4].toInt() and 0xFF) shl 24) or
                ((header[5].toInt() and 0xFF) shl 16) or
                ((header[6].toInt() and 0xFF) shl 8) or
                (header[7].toInt() and 0xFF)
        if (len < 0 || (HEADER_SIZE + len) * 8 > bits.size) return null

        val body = ByteArray(len)
        for (j in 0 until len) {
            var v = 0
            val base = (HEADER_SIZE + j) * 8
            for (b in 0 until 8) {
                v = (v shl 1) or bits[base + b]
            }
            body[j] = v.toByte()
        }
        return String(body, Charsets.UTF_8)
    }

    private fun bitAt(payload: ByteArray, bit: Int): Int =
        (payload[bit / 8].toInt() ushr (7 - bit % 8)) and 1

    private fun concat(a: ByteArray, b: ByteArray): ByteArray {
        val out = a.copyOf(a.size + b.size)
        System.arraycopy(b, 0, out, a.size, b.size)
        return out
    }
}
