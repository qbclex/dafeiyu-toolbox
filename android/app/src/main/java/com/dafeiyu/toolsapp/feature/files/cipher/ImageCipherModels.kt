package com.dafeiyu.toolsapp.feature.files.cipher

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * 图片加密 —— `by5.d` 屏 + `q48` 动作区。原文案给出的算法声明：
 * AES-256-GCM · PBKDF2-HMAC-SHA256 210,000 次；随机 16 字节盐、12 字节 nonce；
 * 128 位认证标签，文件头参与认证。容器魔数为 `TWLTENC1`。
 */

data class CipherOutcome(val fileName: String, val bytes: ByteArray, val previewable: Boolean)

object ImageCipherKit {
    const val TITLE = "图片加密"
    const val MODE_IMAGE = "图片"
    const val MODE_FILE = "文件"
    const val SELECT = "选择"
    const val SELECTED = "文件已选择 · 重新选择"
    const val ENCRYPT = "加密"
    const val ENCRYPT_IMAGE = "加密图片"
    const val ENCRYPT_FILE = "加密文件"
    const val DECRYPT = "验证并解密"
    const val DECRYPT_FILE = "解密加密文件"
    const val SAVE_COPY = "保存加密副本"
    const val SAVE_RESTORED = "保存恢复副本"
    const val SAVING = "正在保存…"
    const val WORKING = "正在执行 PBKDF2 与 AES-GCM 运算…"
    const val READY = "文件已就绪 · 请在下方输入密码"
    const val NO_FILE = "先选择需要处理的文件"
    const val PASSWORD = "密码"
    const val CONFIRM = "确认密码"
    const val PASSWORD_MISMATCH = "两次输入的密码不一致"
    const val SPEC = "AES-256-GCM · PBKDF2-HMAC-SHA256 210,000 次；随机 16 字节盐、12 字节 nonce；128 位认证标签，文件头参与认证。"
    const val IMAGE_NOTE = "离线 AES-256-GCM 认证加密，不重编码图片、不修改原图。"
    const val DECRYPT_NOTE = "认证通过后恢复原始字节并预览图片，篡改文件零明文输出。"
    const val FORMAT_NOTE = "仅支持 TWLTENC1 加密格式，不兼容 ImageToolbox 文件。密码无法找回，请使用独立强密码；删除原图前务必验证解密副本。"
    const val WRONG_PASSWORD = "密码错误或文件已损坏"
    const val BAD_FORMAT = "不是 TWLTENC1 加密文件"

    const val MAGIC = "TWLTENC1"
    const val ITERATIONS = 210_000
    const val SALT_BYTES = 16
    const val NONCE_BYTES = 12
    const val TAG_BITS = 128
    const val KEY_BITS = 256

    fun strength(password: String): String {
        if (password.isEmpty()) return "未输入密码"
        if (password.length < 8) return "长度不足 (<8位)"
        val longEnough = password.length >= 14
        if (longEnough) {
            for (ch in password) {
                if (!ch.isLetterOrDigit()) return "密钥强度：极高"
            }
        }
        return if (password.length >= 12) "密钥强度：高" else "密钥强度：达标"
    }

    fun isAcceptable(password: String, confirm: String): Boolean =
        password.length >= 8 && password == confirm

    fun encryptedName(sourceName: String): String = "$sourceName.$MAGIC_EXT"

    fun restoredName(sourceName: String): String {
        val base = sourceName.removeSuffix(".$MAGIC_EXT")
        val dot = base.lastIndexOf('.')
        return if (dot > 0) {
            base.substring(0, dot) + ".restored" + base.substring(dot)
        } else {
            "$base.restored"
        }
    }

    const val MAGIC_EXT = "twltenc"

    fun encrypt(plain: ByteArray, password: CharArray, random: SecureRandom = SecureRandom()): ByteArray {
        require(password.size >= 8) { "密码至少 8 位" }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt)
        val header = MAGIC.toByteArray(Charsets.US_ASCII) + salt + nonce
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(header)
        return header + cipher.doFinal(plain)
    }

    fun decrypt(data: ByteArray, password: CharArray): ByteArray {
        val magic = MAGIC.toByteArray(Charsets.US_ASCII)
        val minimum = magic.size + SALT_BYTES + NONCE_BYTES + TAG_BITS / 8
        require(data.size >= minimum) { BAD_FORMAT }
        require(data.copyOfRange(0, magic.size).contentEquals(magic)) { BAD_FORMAT }
        val salt = data.copyOfRange(magic.size, magic.size + SALT_BYTES)
        val nonce = data.copyOfRange(magic.size + SALT_BYTES, magic.size + SALT_BYTES + NONCE_BYTES)
        val body = data.copyOfRange(magic.size + SALT_BYTES + NONCE_BYTES, data.size)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(data.copyOfRange(0, magic.size + SALT_BYTES + NONCE_BYTES))
        return cipher.doFinal(body)
    }

    fun isCipherFile(data: ByteArray): Boolean {
        val magic = MAGIC.toByteArray(Charsets.US_ASCII)
        return data.size > magic.size && data.copyOfRange(0, magic.size).contentEquals(magic)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}
