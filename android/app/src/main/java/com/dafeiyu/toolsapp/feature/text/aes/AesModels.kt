package com.dafeiyu.toolsapp.feature.text.aes

import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES 加解密 —— `gc` 还原。
 *
 * 选项表逐条对应：操作 加密/解密；模式 ECB/CBC/CFB/OFB/CTR/GCM；
 * 填充 PKCS7/无填充/零填充；密钥与明文字符编码 UTF-8/Hex；密文 Base64/Hex。
 * 解密输入按“密文格式”解析，解密输出按“明文字符编码”输出（Hex 时小写）。
 */
enum class AesOperation(val code: String, val label: String) {
    ENCRYPT("encrypt", "加密"),
    DECRYPT("decrypt", "解密"),
}

enum class AesMode(val code: String) { ECB("ECB"), CBC("CBC"), CFB("CFB"), OFB("OFB"), CTR("CTR"), GCM("GCM") }

enum class AesPadding(val code: String, val label: String) {
    PKCS7("PKCS7", "PKCS7"),
    NONE("NoPadding", "无填充"),
    ZERO("Zero", "零填充"),
}

enum class AesCharset(val code: String, val label: String) {
    UTF8("utf8", "UTF-8"),
    HEX("hex", "Hex"),
}

enum class AesOutput(val code: String, val label: String) {
    BASE64("base64", "Base64"),
    HEX("hex", "Hex"),
}

data class AesConfig(
    val operation: AesOperation,
    val input: String,
    val mode: AesMode,
    val padding: AesPadding,
    val key: String,
    val keyCharset: AesCharset,
    val iv: String = "",
    val textCharset: AesCharset,
    val cipherCharset: AesOutput,
)

sealed class AesOutcome {
    data class Ok(val value: String) : AesOutcome()
    data class Error(val message: String) : AesOutcome()
}

object AesEngine {

    const val MESSAGE_KEY_LENGTH = "密钥长度必须为 16 / 24 / 32 字节"
    const val MESSAGE_IV = "IV 长度必须为 16 字节"
    const val MESSAGE_GCM_NONCE = "GCM 模式需要 Nonce（推荐 12 字节）"
    const val MESSAGE_HEX_EMPTY = "十六进制内容为空"
    const val MESSAGE_HEX_EVEN = "十六进制长度必须为偶数"

    fun keyLengthMessage(actual: Int) = "$MESSAGE_KEY_LENGTH，当前 $actual 字节"
    fun ivLengthMessage(actual: Int) = "$MESSAGE_IV，当前 $actual 字节"

    sealed class Parsed {
        data class Ok(val bytes: ByteArray) : Parsed()
        data class Error(val message: String) : Parsed()
    }

    fun parse(value: String, charset: AesCharset): Parsed = when (charset) {
        AesCharset.UTF8 -> Parsed.Ok(value.toByteArray(Charsets.UTF_8))
        AesCharset.HEX -> parseHex(value)
    }

    fun parseHex(value: String): Parsed {
        val clean = value.replace(Regex("\\s"), "")
        if (clean.isEmpty()) return Parsed.Error(MESSAGE_HEX_EMPTY)
        if (clean.length % 2 != 0) return Parsed.Error(MESSAGE_HEX_EVEN)
        return try {
            Parsed.Ok(ByteArray(clean.length / 2) { clean.substring(it * 2, it * 2 + 2).toInt(16).toByte() })
        } catch (t: Throwable) {
            Parsed.Error(t.message ?: "十六进制格式不正确")
        }
    }

    fun run(config: AesConfig): AesOutcome {
        val keyBytes = when (val parsed = parse(config.key, config.keyCharset)) {
            is Parsed.Error -> return AesOutcome.Error(parsed.message)
            is Parsed.Ok -> parsed.bytes
        }
        if (keyBytes.size != 16 && keyBytes.size != 24 && keyBytes.size != 32) {
            return AesOutcome.Error(keyLengthMessage(keyBytes.size))
        }

        val ivBytes: ByteArray? = if (config.mode == AesMode.ECB) {
            null
        } else {
            when (val parsed = parse(config.iv, config.keyCharset)) {
                is Parsed.Error -> return AesOutcome.Error(parsed.message)
                is Parsed.Ok -> parsed.bytes
            }
        }
        if (config.mode == AesMode.GCM && ivBytes!!.isEmpty()) {
            return AesOutcome.Error(MESSAGE_GCM_NONCE)
        }
        if (config.mode != AesMode.ECB && config.mode != AesMode.GCM && ivBytes!!.size != 16) {
            return AesOutcome.Error(ivLengthMessage(ivBytes.size))
        }

        return try {
            val javaPadding = if (config.padding == AesPadding.PKCS7) "PKCS5Padding" else "NoPadding"
            val cipher = Cipher.getInstance("AES/${config.mode.code}/$javaPadding")
            val spec = SecretKeySpec(keyBytes, "AES")
            val javaMode = if (config.operation == AesOperation.ENCRYPT) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE
            when {
                config.mode == AesMode.GCM -> cipher.init(javaMode, spec, GCMParameterSpec(128, ivBytes))
                ivBytes != null -> cipher.init(javaMode, spec, IvParameterSpec(ivBytes))
                else -> cipher.init(javaMode, spec)
            }

            when (config.operation) {
                AesOperation.ENCRYPT -> {
                    var data = when (val parsed = parse(config.input, config.textCharset)) {
                        is Parsed.Error -> return AesOutcome.Error(parsed.message)
                        is Parsed.Ok -> parsed.bytes
                    }
                    if (config.padding == AesPadding.ZERO && data.size % 16 != 0) {
                        val padded = ByteArray((data.size / 16 + 1) * 16)
                        data.copyInto(padded)
                        data = padded
                    }
                    AesOutcome.Ok(encodeCipher(cipher.doFinal(data), config.cipherCharset))
                }
                AesOperation.DECRYPT -> {
                    val input = when (config.cipherCharset) {
                        AesOutput.HEX -> when (val parsed = parseHex(config.input)) {
                            is Parsed.Error -> return AesOutcome.Error(parsed.message)
                            is Parsed.Ok -> parsed.bytes
                        }
                        AesOutput.BASE64 -> try {
                            Base64.getMimeDecoder().decode(config.input)
                        } catch (t: Throwable) {
                            return AesOutcome.Error(t.message ?: "Base64 解码失败")
                        }
                    }
                    var out = cipher.doFinal(input)
                    if (config.padding == AesPadding.ZERO) {
                        var end = out.size
                        while (end > 0 && out[end - 1] == 0.toByte()) end--
                        out = out.copyOf(end)
                    }
                    AesOutcome.Ok(
                        if (config.textCharset == AesCharset.HEX) out.joinToString("") { "%02x".format(it) }
                        else String(out, Charsets.UTF_8),
                    )
                }
            }
        } catch (t: Throwable) {
            AesOutcome.Error(t.message ?: t.javaClass.simpleName)
        }
    }

    private fun encodeCipher(bytes: ByteArray, codec: AesOutput): String =
        if (codec == AesOutput.HEX) bytes.joinToString("") { "%02x".format(it) }
        else Base64.getEncoder().encodeToString(bytes)
}
