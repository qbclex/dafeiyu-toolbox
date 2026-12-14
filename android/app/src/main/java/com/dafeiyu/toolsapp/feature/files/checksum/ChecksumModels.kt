package com.dafeiyu.toolsapp.feature.files.checksum

import java.security.MessageDigest
import java.util.zip.CRC32

/**
 * 文件哈希校验 —— `vv1.c` 屏 + `u34` 结果区。
 * CRC32 8 位 / MD5 32 位 / SHA-1 40 位 / SHA-256 64 位 / SHA-512 128 位，
 * 一次流式计算五套摘要；输入框可粘贴官方哈希按长度自动识别并比对。
 */

enum class ChecksumAlgorithm(val label: String, val jca: String, val hexLength: Int) {
    CRC32("CRC32", "CRC32", 8),
    MD5("MD5", "MD5", 32),
    SHA1("SHA-1", "SHA-1", 40),
    SHA256("SHA-256", "SHA-256", 64),
    SHA512("SHA-512", "SHA-512", 128),
}

data class ChecksumRow(val algorithm: ChecksumAlgorithm, val hex: String)

object ChecksumKit {
    const val TITLE = "文件哈希校验"
    const val RESULT = "校验结果"
    const val COMPARE_TITLE = "官方哈希比对与格式切换"
    const val COPY_ALL = "一键复制全套 5 算法校验报告"
    const val PASTE_COMPARE = "粘贴比对"
    const val LOWER_LABEL = "小写 hex (a-f)"
    const val UPPER_LABEL = "大写 HEX (A-F)"
    const val EMPTY_HINT = "支持自动识别 8/32/40/64/128 位哈希"
    const val NO_FILE = "请选择需要校验的文件"
    const val READING = "正在读取文件…"
    const val MATCH = "与官方哈希一致"
    const val MISMATCH = "与官方哈希不一致"
    const val NOT_PROVIDED = "未粘贴官方哈希"

    fun detectedKind(text: String): String {
        val length = text.trim().length
        return when (length) {
            0 -> EMPTY_HINT
            8 -> "识别为 CRC32 (8位)"
            32 -> "识别为 MD5 (32位)"
            40 -> "识别为 SHA-1 (40位)"
            64 -> "识别为 SHA-256 (64位)"
            128 -> "识别为 SHA-512 (128位)"
            else -> "当前输入 $length 字符"
        }
    }

    fun compute(bytes: ByteArray): List<ChecksumRow> = ChecksumAlgorithm.entries.map { algorithm ->
        ChecksumRow(algorithm, hexOf(algorithm, bytes))
    }

    fun hexOf(algorithm: ChecksumAlgorithm, bytes: ByteArray): String {
        if (algorithm == ChecksumAlgorithm.CRC32) {
            val crc = CRC32()
            crc.update(bytes)
            return java.lang.Long.toHexString(crc.value).padStart(8, '0')
        }
        val digest = MessageDigest.getInstance(algorithm.jca).digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    private val HEX = "0123456789abcdef".toCharArray()

    fun normalizeHex(text: String): String = text.trim().replace(" ", "").lowercase()

    fun format(hex: String, upper: Boolean): String = if (upper) hex.uppercase() else hex.lowercase()

    fun verdict(expected: String, rows: List<ChecksumRow>): String {
        val normalized = normalizeHex(expected)
        if (normalized.isEmpty()) return NOT_PROVIDED
        val hit = rows.any { it.hex.equals(normalized, ignoreCase = true) }
        return if (hit) MATCH else MISMATCH
    }

    fun report(rows: List<ChecksumRow>, upper: Boolean): String = buildString {
        for (row in rows) {
            append(row.algorithm.label).append(": ").append(format(row.hex, upper)).append('\n')
        }
    }.trimEnd()
}
