package com.dafeiyu.toolsapp.feature.platform.account

import android.content.Context
import com.dafeiyu.toolsapp.feature.platform.RNet
import org.json.JSONArray
import org.json.JSONObject

/** 组 R 账号/点数/会员共用：DaFeiYu API 与登录态存储。 */
object AccountKit {
    const val BASE = "https://api.dafeiyu-app.vip"
    const val PREFS = "dafeiyu_auth"
    const val TOKEN_KEY = "token"
    const val USER_KEY = "username"

    const val LOGIN = BASE + "/api/auth/login"
    const val REGISTER = BASE + "/api/auth/register"
    const val PROFILE = BASE + "/api/user/profile"
    const val OVERVIEW = BASE + "/api/user/overview"
    const val HOME_SUMMARY = BASE + "/api/user/home-summary"
    const val HOME_PROFILE = BASE + "/api/user/home-profile"
    const val MEMBERSHIP_PLANS = BASE + "/api/membership/plans"
    const val MEMBERSHIP_PRIVILEGES = BASE + "/api/membership/privileges"
    const val POINTS_LEADERBOARD = BASE + "/api/points/leaderboard"
    const val POINTS_LEDGER = BASE + "/api/points/ledger?limit=100"
    const val EXPERIENCE_LEDGER = BASE + "/api/experience/ledger?limit=20&before="
    const val INVITE_INFO = BASE + "/api/invite/info"
    const val NOTIFICATIONS = BASE + "/api/user/notifications?category="
    const val NOTIFICATIONS_READ_ALL = BASE + "/api/user/notifications/read-all"
    const val CONTRIBUTORS = BASE + "/api/contributors"
    const val MODERATION_AVATARS = BASE + "/api/moderation/avatars?status=pending"
    const val MODERATION_COVERS = BASE + "/api/moderation/profile-covers?status=pending"
    const val CHECKIN_HISTORY = BASE + "/api/checkin/history?month="

    const val LOGIN_TITLE = "欢迎回来"
    const val REGISTER_TITLE = "创建账号"
    const val LOGIN_SUB = "登录以同步点数、签到与个人主页"
    const val REGISTER_SUB = "注册后开启云端同步、壁纸投稿与会员权益"
    const val USERNAME_RULE = "用户名限 2–20 位，只能使用英文字母、数字、点 (.)、下划线 (_) 或短横线 (-)"
    const val NEED_LOGIN = "未登录，请先登录后查看"
    const val AUTH_FAIL = "登录失败，请检查账号或网络"
    const val REGISTER_DONE = "注册成功"
    const val LOGIN_DONE = "已登录"
    const val EMPTY = "暂无数据"
    const val FAIL = "服务器连接失败"
    const val RETRY = "重试"

    fun token(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(TOKEN_KEY, "").orEmpty()

    fun username(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(USER_KEY, "").orEmpty()

    fun saveSession(context: Context, token: String, username: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(TOKEN_KEY, token).putString(USER_KEY, username).apply()
    }

    fun logout(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun authHeaders(context: Context): Map<String, String> {
        val token = token(context)
        return if (token.isBlank()) emptyMap() else mapOf(
            "Authorization" to "Bearer $token",
            "Accept" to "application/json",
        )
    }

    fun validUsername(name: String): Boolean = name.matches(Regex("[A-Za-z0-9._-]{2,20}"))

    fun loginBody(username: String, password: String): String =
        JSONObject().put("username", username).put("password", password).toString()

    fun registerBody(username: String, password: String, email: String, inviteCode: String): String {
        val body = JSONObject().put("username", username).put("password", password)
        if (email.isNotBlank()) body.put("email", email)
        if (inviteCode.isNotBlank()) body.put("inviteCode", inviteCode.uppercase())
        return body.toString()
    }

    fun extractToken(body: String): String? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        fun pick(o: JSONObject, depth: Int = 0): String? {
            for (key in listOf("token", "access_token", "accessToken")) {
                val v = o.optString(key, "")
                if (v.isNotBlank()) return v
            }
            if (depth > 2) return null
            val data = o.optJSONObject("data") ?: o.optJSONObject("result")
            return data?.let { pick(it, depth + 1) }
        }
        return pick(root)
    }

    fun extractMessage(body: String): String {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return ""
        return root.optString("message").ifBlank { root.optString("msg") }.ifBlank {
            root.optJSONObject("data")?.optString("message").orEmpty()
        }
    }

    data class Row(val title: String, val subtitle: String = "", val body: String = "", val link: String = "")

    /** 宽松解析：在 JSON 中寻找对象数组，按常见字段映射成行。 */
    fun parseRows(body: String): List<Row> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val best = ArrayList<JSONObject>()
        fun scan(value: Any?) {
            when (value) {
                is JSONArray -> {
                    val candidates = ArrayList<JSONObject>()
                    for (i in 0 until value.length()) {
                        val o = value.optJSONObject(i)
                        if (o != null && text(o).isNotBlank()) candidates += o
                    }
                    if (candidates.size > best.size) {
                        best.clear()
                        best.addAll(candidates)
                    }
                    for (i in 0 until value.length()) scan(value.opt(i))
                }
                is JSONObject -> {
                    val keys = value.keys()
                    while (keys.hasNext()) scan(value.opt(keys.next()))
                }
            }
        }
        scan(root)
        return best.map { o ->
            Row(
                title = text(o),
                subtitle = firstOf(o, "description", "desc", "content", "role", "reason", "intro", "summary", "privilege"),
                body = firstOf(o, "time", "createdAt", "created_at", "updatedAt", "date", "amount", "points", "experience"),
                link = firstOf(o, "url", "link", "avatar", "avatarUrl", "icon"),
            )
        }
    }

    private fun text(o: JSONObject): String =
        firstOf(o, "title", "name", "nickname", "username", "label", "planName")

    private fun firstOf(o: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = o.opt(k)
            when (v) {
                null, JSONObject.NULL -> {}
                is String -> if (v.isNotBlank() && v != "null") return v
                is Number -> return v.toString()
                is Boolean -> return if (v) "是" else "否"
            }
        }
        return ""
    }

    fun fetchRows(url: String, headers: Map<String, String> = emptyMap()): Result<List<Row>> =
        RNet.get(url, headers, userAgent = RNet.UA).map { parseRows(it) }

    fun fetchRaw(url: String, headers: Map<String, String> = emptyMap()): Result<String> =
        RNet.get(url, headers, userAgent = RNet.UA)
}
