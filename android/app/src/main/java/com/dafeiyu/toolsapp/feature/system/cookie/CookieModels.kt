package com.dafeiyu.toolsapp.feature.system.cookie

/**
 * 站点登录态 —— `fya` 字段与 `zx5` 持久化协议的还原。
 *
 * `fya`: a=siteId, b=displayName, c=cookies, d=userName, e=userFace, f=updatedAt。
 * 存储：SharedPreferences `site_cookies` / 模式 0 / key `accounts`，值为 JSON 数组；
 * 每个对象键为 siteId/displayName/cookies/userName/userFace/updatedAt。
 * `zx5.r0` 将空串归一为 null。
 */
data class SiteCookieAccount(
    val siteId: String,
    val displayName: String,
    val cookies: String,
    val userName: String? = null,
    val userFace: String? = null,
    val updatedAt: Long = 0L,
) {
    val hasSession: Boolean get() = cookies.contains(SESSION_COOKIE)

    companion object {
        const val SESSION_COOKIE = "SESSDATA="
        const val BILIBILI_ID = "bilibili"
        const val BILIBILI_NAME = "哔哩哔哩"

        fun bilibili(cookies: String, userName: String?, userFace: String?, updatedAt: Long) =
            SiteCookieAccount(BILIBILI_ID, BILIBILI_NAME, cookies, userName, userFace, updatedAt)
    }
}

/** 状态文案分支与 `z9d.g` 的 `if/else` 完全一致。 */
object CookieStatus {
    fun of(account: SiteCookieAccount?): String = when {
        account != null && account.hasSession ->
            account.userName?.let { "已登录 · $it" } ?: "已登录"
        account != null -> "仅访客 Cookie"
        else -> "未登录，解析高清晰度需要登录"
    }

    fun loggedIn(account: SiteCookieAccount?): Boolean =
        account != null && account.hasSession
}

object CookieAccounts {
    fun findBilibili(accounts: List<SiteCookieAccount>): SiteCookieAccount? =
        accounts.firstOrNull { it.siteId == SiteCookieAccount.BILIBILI_ID }

    /** `zx5.m0`：同 siteId 先替换，不存在则追加。 */
    fun upsert(accounts: List<SiteCookieAccount>, account: SiteCookieAccount): List<SiteCookieAccount> {
        val replaced = accounts.map { if (it.siteId == account.siteId) account else it }
        return if (accounts.any { it.siteId == account.siteId }) replaced else replaced + account
    }

    /** `zx5.w`：按 siteId 移除。 */
    fun remove(accounts: List<SiteCookieAccount>, siteId: String): List<SiteCookieAccount> =
        accounts.filterNot { it.siteId == siteId }
}

object CookieAccountsCodec {

    fun encode(accounts: List<SiteCookieAccount>): String = buildString {
        append('[')
        accounts.forEachIndexed { index, a ->
            if (index > 0) append(',')
            append('{')
            appendField("siteId", a.siteId); append(',')
            appendField("displayName", a.displayName); append(',')
            appendField("cookies", a.cookies); append(',')
            appendField("userName", a.userName); append(',')
            appendField("userFace", a.userFace); append(',')
            append("\"updatedAt\":").append(a.updatedAt)
            append('}')
        }
        append(']')
    }

    fun decode(raw: String?): List<SiteCookieAccount> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val parser = Parser(raw)
            parser.parseArray()
        }.getOrDefault(emptyList())
    }

    private fun StringBuilder.appendField(name: String, value: String?) {
        append('"').append(name).append("\":")
        if (value == null) append("null") else appendQuoted(value)
    }

    private fun StringBuilder.appendQuoted(value: String) {
        append('"')
        for (c in value) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }

    private class Parser(private val s: String) {
        private var i = 0

        fun parseArray(): List<SiteCookieAccount> {
            expect('[')
            val out = ArrayList<SiteCookieAccount>()
            skipWs()
            if (peek() == ']') { i++; return out }
            while (true) {
                out += parseObject()
                skipWs()
                when (next()) {
                    ',' -> continue
                    ']' -> return out
                    else -> error("bad array")
                }
            }
        }

        private fun parseObject(): SiteCookieAccount {
            expect('{')
            var siteId = ""
            var displayName = ""
            var cookies = ""
            var userName: String? = null
            var userFace: String? = null
            var updatedAt = 0L
            skipWs()
            if (peek() == '}') { i++; return SiteCookieAccount(siteId, displayName, cookies) }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs(); expect(':')
                skipWs()
                if (peek() == '"') {
                    val v = parseString()
                    when (key) {
                        "siteId" -> siteId = v
                        "displayName" -> displayName = v
                        "cookies" -> cookies = v
                        "userName" -> userName = v.ifBlank { null }
                        "userFace" -> userFace = v.ifBlank { null }
                    }
                } else {
                    val token = readToken()
                    if (key == "updatedAt") updatedAt = token.toLongOrNull() ?: 0L
                }
                skipWs()
                when (next()) {
                    ',' -> continue
                    '}' -> return SiteCookieAccount(siteId, displayName, cookies, userName, userFace, updatedAt)
                    else -> error("bad object")
                }
            }
        }

        private fun readToken(): String {
            val start = i
            while (i < s.length && s[i] !in ",}]") i++
            return s.substring(start, i).trim()
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                val c = next()
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> when (val e = next()) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = s.substring(i, i + 4)
                            i += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> sb.append(e)
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun skipWs() { while (i < s.length && s[i].isWhitespace()) i++ }
        private fun peek(): Char = s[i]
        private fun expect(c: Char) { skipWs(); require(next() == c) { "expected $c" } }
        private fun next(): Char = s[i++]
    }
}

interface CookieBackend {
    fun read(): String?
    fun write(raw: String)
}

/** 会话内缓存 + 持久化，对应 `zx5` 的读取/写回。 */
class CookieIo(private val backend: CookieBackend) {
    private var cache: List<SiteCookieAccount>? = null

    fun load(): List<SiteCookieAccount> =
        cache ?: CookieAccountsCodec.decode(backend.read()).also { cache = it }

    fun save(accounts: List<SiteCookieAccount>) {
        cache = accounts
        backend.write(CookieAccountsCodec.encode(accounts))
    }

    fun clear(siteId: String = SiteCookieAccount.BILIBILI_ID): List<SiteCookieAccount> {
        val next = CookieAccounts.remove(load(), siteId)
        save(next)
        return next
    }
}

object CookieCopy {
    const val TITLE = "Cookie 管理"
    const val LOADING = "正在读取本地授权…"
    const val CLEAR_DIALOG_TITLE = "清除 Cookie"
    const val CLEAR_CONFIRM = "清除"
    const val CLEAR_CANCEL = "取消"
    const val CLEARED = "已清除"

    fun clearDialogBody(displayName: String) = "确定清除「$displayName」的登录状态？"
}
