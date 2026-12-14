package com.dafeiyu.toolsapp.feature.files.imageformat

import java.io.ByteArrayOutputStream
import java.util.Base64

/**
 * 格式与 ICO —— `kj8` 预览区 + `si2` 目标格式表 + `ay5` 编码实现。
 * 六种目标：PNG 无损 / JPEG 高清 / WebP 有损 / WebP 无损 / Windows .ico / Telegram 512px 贴纸，
 * 另带 Base64 文本双向互转。JPEG / 有损 WebP 默认质量 90。
 */

enum class TargetFormat(val key: String, val label: String, val mime: String, val extension: String) {
    PNG("PNG", "PNG 无损", "image/png", "png"),
    JPEG("JPEG", "JPEG 高清", "image/jpeg", "jpg"),
    WEBP_LOSSY("WEBP_LOSSY", "WebP 有损", "image/webp", "webp"),
    WEBP_LOSSLESS("WEBP_LOSSLESS", "WebP 无损", "image/webp", "webp"),
    ICO_MULTI("ICO_MULTI", "Windows .ico 图标", "image/x-icon", "ico"),
    STICKER_512("STICKER_512", "Telegram 512px 贴纸", "image/png", "png");

    val lossy: Boolean get() = this == JPEG || this == WEBP_LOSSY
}

data class ConvertSummary(val outputName: String, val mime: String, val byteCount: Int, val frameCount: Int)

object ImageFormatKit {
    const val TITLE = "格式与ICO"
    const val PREVIEW = "预览"
    const val PREVIEW_EMPTY = "预览不可用"
    const val PICK = "选择图片"
    const val PICK_HINT = "点击选择图片转换格式或封装 .ico 图标"
    const val SUPPORT = "支持多帧复合 Windows .ico · Telegram 512px 贴纸 · Base64 双向互转"
    const val ORIGINAL_INFO = "保留原像素尺寸；格式转换会重编码，元数据/色彩非全格式保留。JPEG / 有损 WebP 默认质量 90%；ICO / 512px 贴纸按所选规格缩放。原图最多 1600 万像素，超限明确报错，不自动缩小。"
    const val FORMAT_SECTION = "目标格式"
    const val QUALITY = "质量"
    const val ICO_SECTION = "图标尺寸（多帧复合）"
    const val STICKER_INFO = "Telegram 贴纸固定 512 × 512，透明背景保留。"
    const val BASE64_SECTION = "Base64 双向互转"
    const val BASE64_ENCODE = "图片 → Base64"
    const val BASE64_DECODE = "Base64 → 图片"
    const val BASE64_INPUT = "粘贴 Base64 文本"
    const val BASE64_EMPTY = "Base64 内容为空"
    const val BASE64_INVALID = "Base64 内容无法解码为图片"
    const val BASE64_TOO_LONG = "Base64 文本超过 24 Mi 字符，请改用文件导入"
    const val SAVE_PERMISSION = "保存转换后的文件需要存储权限。"
    const val SAVE_OK = "已保存到 Download/大肥鱼"
    const val MAX_PIXELS = 16_000_000
    const val MAX_BASE64_CHARS = 24 * 1024 * 1024
    const val QUALITY_DEFAULT = 90

    /** Windows ICO 常用帧规格；原图小于某档时该档跳过。 */
    val ICO_SIZES = listOf(16, 32, 48, 64, 128, 256)

    fun outputName(sourceName: String, format: TargetFormat): String {
        val base = sourceName.substringBeforeLast('.', sourceName).ifEmpty { "image" }
        return if (format == TargetFormat.STICKER_512) "${base}_512.png" else "$base.${format.extension}"
    }

    fun sizesFor(format: TargetFormat, shortSide: Int): List<Int> = when (format) {
        TargetFormat.STICKER_512 -> listOf(512)
        TargetFormat.ICO_MULTI -> ICO_SIZES.filter { it <= shortSide }.ifEmpty { listOf(minOf(ICO_SIZES.first(), shortSide)) }
        else -> listOf(shortSide)
    }

    fun overPixelLimit(width: Int, height: Int): Boolean = width.toLong() * height > MAX_PIXELS

    fun base64Encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    fun base64Decode(text: String): ByteArray? = runCatching {
        val cleaned = text.filterNot { it.isWhitespace() }
        Base64.getDecoder().decode(cleaned)
    }.getOrNull()

    fun decodePayload(text: String): ByteArray? {
        if (text.isBlank()) return null
        val raw = base64Decode(text) ?: return null
        return if (raw.size > 8 && raw[0] == 0x89.toByte() && raw[1] == 0x50.toByte()) raw else raw.takeIf { it.isNotEmpty() }
    }

    /** 多帧 ICO 容器：6 字节目录头 + 每帧 16 字节目录项 + PNG 帧数据。 */
    fun buildIco(frames: List<ByteArray>, sizes: List<Int>): ByteArray {
        require(frames.isNotEmpty() && frames.size == sizes.size) { "帧数量与尺寸不匹配" }
        val out = ByteArrayOutputStream()
        fun le16(v: Int) { out.write(v and 0xFF); out.write((v ushr 8) and 0xFF) }
        fun le32(v: Int) { le16(v and 0xFFFF); le16((v ushr 16) and 0xFFFF) }
        le16(0); le16(1); le16(frames.size)
        var offset = 6 + 16 * frames.size
        for (i in frames.indices) {
            val s = sizes[i].coerceIn(1, 256)
            out.write(if (s >= 256) 0 else s)
            out.write(if (s >= 256) 0 else s)
            out.write(0); out.write(0)
            le16(1); le16(32)
            le32(frames[i].size)
            le32(offset)
            offset += frames[i].size
        }
        for (frame in frames) out.write(frame)
        return out.toByteArray()
    }
}
