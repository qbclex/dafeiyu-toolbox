package com.dafeiyu.toolsapp.feature.system.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.dafeiyu.toolsapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/**
 * 工具箱版本检查：从国内下载站的同步接口读取 GitHub 最新发布版本。
 * 站点接口会自动同步 GitHub Release，App 不需要直连 GitHub。
 */
object AppUpdate {
    /** 用户看到的下载页（同时提供 ZZUPocket 与大肥鱼工具箱安装包）。 */
    const val DOWNLOAD_PAGE =
        "https://via-it-to-download.app.workbuddy.host/?sharecode=7UVTPGOSX7"

    /** 版本信息接口：返回 tag / name / size / publishedAt。 */
    private const val RELEASE_API =
        "https://via-it-to-download.app.workbuddy.host/api/release?sharecode=7UVTPGOSX7&app=toolbox"

    private const val PREFS = "dafeiyu_update"
    private const val KEY_LAST_CHECK_DAY = "last_check_day"

    data class Info(
        val version: String,
        val name: String,
        val size: Long,
        val publishedAt: String,
        val source: String,
    )

    sealed interface Result {
        data object UpToDate : Result
        data class Available(val info: Info) : Result
        data class Failed(val message: String) : Result
    }

    /** 今天是否还没有在后台自动检查过。检查前先落盘，失败也不重复请求。 */
    fun shouldCheckToday(context: Context): Boolean {
        val today = LocalDate.now().toString()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_CHECK_DAY, null) == today) return false
        prefs.edit().putString(KEY_LAST_CHECK_DAY, today).apply()
        return true
    }

    /** 每天首次打开时用：未检查过且确有新版才返回信息。 */
    suspend fun checkIfDue(context: Context): Info? {
        if (!shouldCheckToday(context)) return null
        return when (val result = check(context)) {
            is Result.Available -> result.info
            else -> null
        }
    }

    /** 主动检查（设置页按钮），也不改变「今天已检查」的既有记录。 */
    suspend fun check(context: Context): Result = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0 dafeiyu-toolbox")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.Failed("下载站返回 $code")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            val json = JSONObject(body)
            val tag = json.optString("tag").orEmpty().trim()
            val version = tag.removePrefix("v").trim()
            if (version.isBlank()) {
                return@withContext Result.Failed("下载站未返回版本信息")
            }
            if (!isNewer(version, BuildConfig.VERSION_NAME)) {
                Result.UpToDate
            } else {
                Result.Available(
                    Info(
                        version = version,
                        name = json.optString("name").orEmpty(),
                        size = json.optLong("size", 0L),
                        publishedAt = json.optString("publishedAt").orEmpty(),
                        source = "本站实时同步",
                    ),
                )
            }
        } catch (e: Exception) {
            Result.Failed(e.message?.takeIf { it.isNotBlank() } ?: "网络异常")
        }
    }

    /** 比较 x.y.z 形式的版本号；带后缀（如 -showcase）只比较数字段。 */
    private fun isNewer(remote: String, current: String): Boolean {
        fun parts(v: String): List<Int> =
            v.substringBefore('-').split('.').mapNotNull { segment ->
                segment.filter { it.isDigit() }.toIntOrNull()
            }
        val a = parts(remote)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    fun openDownloadPage(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(DOWNLOAD_PAGE))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
