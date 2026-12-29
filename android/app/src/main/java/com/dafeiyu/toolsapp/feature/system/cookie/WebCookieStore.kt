package com.dafeiyu.toolsapp.feature.system.cookie

import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage

/**
 * 通用 WebView Cookie 管理。
 *
 * 工具箱里有大量工具用内嵌 WebView 打开站点（网盘搜索、小游戏、壁纸、学习资源、
 * 网页工具、影视/音乐站等），它们的登录态与偏好都落在系统 [CookieManager] 里。
 * 这里负责：
 *  - 记录内嵌网页访问过的域名（由 [com.dafeiyu.toolsapp.feature.platform.web.WebViewBody] 回调）
 *  - 读取各域名的 Cookie 数量
 *  - 按域名过期 Cookie / 清除全部 Cookie 与站点数据
 *  - 「是否允许网站保存 Cookie」开关
 */
object WebCookieStore {

    private const val PREFS = "web_cookie_registry"

    data class DomainEntry(val domain: String, val cookieCount: Int, val lastVisit: Long)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 内嵌网页加载时记录访问过的域名（只记 host，跳过 localhost）。 */
    fun record(context: Context, url: String) {
        val host = runCatching { Uri.parse(url).host }.getOrNull() ?: return
        if (host.isBlank() || host == "localhost") return
        prefs(context).edit().putLong(host, System.currentTimeMillis()).apply()
    }

    /** 列出访问过的域名，并按当前 CookieManager 里的实际 Cookie 统计条数。 */
    fun domains(context: Context): List<DomainEntry> {
        val p = prefs(context)
        val cm = CookieManager.getInstance()
        return p.all.keys
            .mapNotNull { domain ->
                val cookie = runCatching { cm.getCookie("https://$domain") }.getOrNull() ?: ""
                val count = cookie.split(";").count {
                    val part = it.trim()
                    part.isNotEmpty() && !part.contains("Max-Age=0", ignoreCase = true)
                }
                DomainEntry(domain, count, p.getLong(domain, 0L))
            }
            .sortedByDescending { it.lastVisit }
    }

    fun isAccepting(): Boolean =
        runCatching { CookieManager.getInstance().acceptCookie() }.getOrDefault(true)

    fun setAccepting(accept: Boolean) {
        CookieManager.getInstance().setAcceptCookie(accept)
    }

    /** 清除单个域名：把该域名下每一条 Cookie 都置为立即过期，并移除记录。 */
    fun clearDomain(context: Context, domain: String) {
        val cm = CookieManager.getInstance()
        val url = "https://$domain"
        val cookie = runCatching { cm.getCookie(url) }.getOrNull() ?: ""
        cookie.split(";").forEach { part ->
            val key = part.trim().substringBefore("=")
            if (key.isNotBlank()) {
                cm.setCookie(url, "$key=; Max-Age=0; Path=/")
            }
        }
        cm.flush()
        prefs(context).edit().remove(domain).apply()
    }

    /** 清除全部 Cookie 与站点数据（localStorage / IndexedDB 等）。 */
    fun clearAll(context: Context) {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
        runCatching { WebStorage.getInstance().deleteAllData() }
        prefs(context).edit().clear().apply()
    }
}
