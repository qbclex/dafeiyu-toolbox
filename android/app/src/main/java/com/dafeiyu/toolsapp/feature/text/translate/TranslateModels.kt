package com.dafeiyu.toolsapp.feature.text.translate

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** 翻译 —— `kgc` / `v7` / `wv5`：语言表与腾讯云 TMT（TC3-HMAC-SHA256）签名。 */
data class TranslateLanguage(val label: String, val code: String)

object TranslateLanguages {
    val SOURCE: List<TranslateLanguage> = listOf(
        TranslateLanguage("自动检测", "auto"),
        TranslateLanguage("简体中文", "zh"),
        TranslateLanguage("繁体中文", "zh-TW"),
        TranslateLanguage("英语", "en"),
        TranslateLanguage("日语", "ja"),
        TranslateLanguage("韩语", "ko"),
        TranslateLanguage("法语", "fr"),
        TranslateLanguage("德语", "de"),
        TranslateLanguage("西班牙语", "es"),
        TranslateLanguage("葡萄牙语", "pt"),
        TranslateLanguage("俄语", "ru"),
        TranslateLanguage("阿拉伯语", "ar"),
        TranslateLanguage("泰语", "th"),
        TranslateLanguage("越南语", "vi"),
        TranslateLanguage("印尼语", "id"),
        TranslateLanguage("马来语", "ms"),
        TranslateLanguage("土耳其语", "tr"),
        TranslateLanguage("印地语", "hi"),
        TranslateLanguage("意大利语", "it"),
    )

    val TARGET: List<TranslateLanguage> = SOURCE.filter { it.code != "auto" }

    const val MESSAGE_EMPTY = "请输入需要翻译的内容"
    const val MESSAGE_SAME = "源语言与目标语言不能相同"
    const val MESSAGE_FAILED = "翻译请求失败"
    const val MESSAGE_NO_SECRET = "未配置腾讯云密钥：请在 local.properties 填写 TENCENT_SECRET_ID / TENCENT_SECRET_KEY"
    const val HINT = "支持多行文本 · 单次最长约 6000 字"
}

/** TC3-HMAC-SHA256 请求签名（腾讯云 API 3.0）。 */
object Tc3Signer {

    const val HOST = "tmt.tencentcloudapi.com"
    const val SERVICE = "tmt"
    const val ACTION = "TextTranslate"
    const val VERSION = "2018-03-21"
    const val REGION = "ap-guangzhou"
    const val CONTENT_TYPE = "application/json; charset=utf-8"

    fun payload(text: String, source: String, target: String): String =
        """{"SourceText":"${escape(text)}","Source":"$source","Target":"$target","ProjectId":0}"""

    fun authorization(secretId: String, secretKey: String, timestamp: Long, payload: String): String {
        val date = dateOf(timestamp)
        val signedHeaders = "content-type;host;x-tc-action"
        val canonicalHeaders = "content-type:${CONTENT_TYPE.lowercase()}\nhost:$HOST\nx-tc-action:${ACTION.lowercase()}\n"
        val canonicalRequest = "POST\n/\n\n$canonicalHeaders\n$signedHeaders\n${sha256Hex(payload)}"
        val credentialScope = "$date/$SERVICE/tc3_request"
        val stringToSign = "TC3-HMAC-SHA256\n$timestamp\n$credentialScope\n${sha256Hex(canonicalRequest)}"

        val secretDate = hmac("TC3$secretKey".toByteArray(), date)
        val secretService = hmac(secretDate, SERVICE)
        val secretSigning = hmac(secretService, "tc3_request")
        val signature = hmac(secretSigning, stringToSign).joinToString("") { "%02x".format(it) }

        return "TC3-HMAC-SHA256 Credential=$secretId/$credentialScope, SignedHeaders=$signedHeaders, Signature=$signature"
    }

    fun dateOf(timestamp: Long): String {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date(timestamp * 1000))
    }

    private fun hmac(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
    }

    private fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun escape(text: String): String {
        val builder = StringBuilder()
        for (c in text) {
            when (c) {
                '"' -> builder.append("\\\"")
                '\\' -> builder.append("\\\\")
                '\n' -> builder.append("\\n")
                '\r' -> builder.append("\\r")
                '\t' -> builder.append("\\t")
                else -> if (c < ' ') builder.append("\\u%04x".format(c.code)) else builder.append(c)
            }
        }
        return builder.toString()
    }
}
