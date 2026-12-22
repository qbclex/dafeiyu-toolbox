package com.dafeiyu.toolsapp.feature.system.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.dafeiyu.toolsapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.time.LocalDate

/**
 * 工具箱版本检查与应用内更新：从国内下载站同步 GitHub 最新发布版本。
 * 检查走接口，下载走下载站中转端点，App 不直接依赖 GitHub 的可达性。
 */
object AppUpdate {
    /**
     * 后台下载的可观察状态。下载在 [UpdateDownloadService] 中进行，
     * 弹窗关闭或切换工具都不影响，UI 通过这里同步进度与失败原因。
     */
    object BackgroundDownload {
        val active = MutableStateFlow(false)
        val progress = MutableStateFlow(0f)
        val error = MutableStateFlow<String?>(null)
        /** 下载完成后不自动拉起系统安装器，统一由应用内弹窗提示；这里保留字段仅为兼容旧 UI。 */
        val autoInstall = MutableStateFlow(false)
        /** 下载完成待用户在应用内确认的版本；MainActivity 收集后弹窗。 */
        val completed = MutableStateFlow<Info?>(null)
    }

    /** 用户看到的下载页（备用入口：当应用内下载不可用时可手动打开）。 */
    const val DOWNLOAD_PAGE =
        "https://via-it-to-download.app.workbuddy.host/?sharecode=7UVTPGOSX7"

    /** 版本信息接口：返回 tag / name / size / publishedAt / url。 */
    private const val RELEASE_API =
        "https://via-it-to-download.app.workbuddy.host/api/release?sharecode=7UVTPGOSX7&app=toolbox"

    /**
     * 应用内下载的国内中转端点。站点会把 GitHub 最新正式包同步到自己的服务器，
     * 国内直连速度远好于 github release，且支持 Range。
     */
    private const val APK_DOWNLOAD =
        "https://via-it-to-download.app.workbuddy.host/download?app=toolbox&sharecode=7UVTPGOSX7"

    private const val PREFS = "dafeiyu_update"
    private const val KEY_LAST_CHECK_DAY = "last_check_day"
    private const val APK_DIR = "update"

    /** 下载站偶发 502/超时：单个地址/整轮失败后的重试次数与等待间隔。 */
    private const val CHECK_TRIES = 3
    private const val DOWNLOAD_ROUNDS = 3
    private val CHECK_BACKOFF_MS = longArrayOf(900L, 2200L)
    private val DOWNLOAD_BACKOFF_MS = longArrayOf(1200L, 3000L)

    data class Info(
        val version: String,
        val name: String,
        val size: Long,
        val publishedAt: String,
        val source: String,
        /** 首选下载地址（国内中转）。 */
        val downloadUrl: String = APK_DOWNLOAD,
        /** 兜底下载地址（接口返回的 GitHub 直链）。 */
        val fallbackUrl: String = "",
    )

    sealed interface Result {
        data object UpToDate : Result
        data class Available(val info: Info) : Result
        data class Failed(val message: String) : Result
    }

    /** 应用内下载安装的结果。 */
    sealed interface InstallResult {
        /** 已拉起系统安装器，调用方可关闭弹窗。 */
        data object InstallStarted : InstallResult
        /** 只下载到已完成，不跳系统安装器；由应用内弹窗提示，用户确认后再安装。 */
        data object Downloaded : InstallResult
        data class Failed(val message: String) : InstallResult
    }

    /** 今天是否还没有在后台自动检查过。检查前先落盘，失败也不重复请求。 */
    fun shouldCheckToday(context: Context): Boolean {
        val today = LocalDate.now().toString()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_CHECK_DAY, null) == today) return false
        prefs.edit().putString(KEY_LAST_CHECK_DAY, today).apply()
        return true
    }

    /**
     * 每天首次打开时用：未检查过且确有新版才返回信息。
     * 只有真正拿到结果（已最新/有新版本）才记为今天已检查；下载站偶发 502 等失败时不落盘，
     * 下次打开应用会自动再试，不会因为一次失败就整天收不到更新提示。
     */
    suspend fun checkIfDue(context: Context): Info? {
        val today = LocalDate.now().toString()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_CHECK_DAY, null) == today) return null
        return when (val result = check(context)) {
            is Result.Available -> {
                prefs.edit().putString(KEY_LAST_CHECK_DAY, today).apply()
                result.info
            }
            is Result.UpToDate -> {
                prefs.edit().putString(KEY_LAST_CHECK_DAY, today).apply()
                null
            }
            is Result.Failed -> null
        }
    }

    /** 主动检查（设置页按钮），也不改变「今天已检查」的既有记录。失败自动重试。 */
    suspend fun check(context: Context): Result = withContext(Dispatchers.IO) {
        try {
            val body = retryIo(CHECK_TRIES) { requestReleaseBody() }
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
                        fallbackUrl = json.optString("url").orEmpty(),
                    ),
                )
            }
        } catch (e: HttpStatusException) {
            Result.Failed(friendlyHttpError(e.code))
        } catch (e: Exception) {
            Result.Failed(e.message?.takeIf { it.isNotBlank() } ?: "网络异常")
        }
    }

    private fun requestReleaseBody(): String {
        val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 dafeiyu-toolbox")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw HttpStatusException(code)
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /**
     * 应用内更新：下载新版 APK 到应用私有缓存，完成后经 FileProvider 拉起系统安装器。
     * 全程在 App 内完成，不跳转浏览器。下载先后尝试国内中转、接口返回的直链兜底。
     *
     * 下载站偶发 502/连接中断时：单个地址临时失败立刻换下一个地址；
     * 所有地址一轮都失败则等待后重试整轮；重建连接时用 Range 从已下载的断点续传，
     * 不会因为一次 502 就把几十 MB 的安装包从头再下一遍。
     *
     * @param onProgress 下载进度 0f..1f，用于通知与弹窗进度条。
     * @param isCancelled 后台下载被用户取消时返回 true，用于中止下载循环。
     * @param autoInstall 已废弃：无论取值如何都不自动拉起系统安装器，下载完只返回 Downloaded，
     * 由调用方在应用内弹窗提示，用户点「立即安装」时才调用 [installDownloaded]。
     */
    suspend fun downloadAndInstall(
        context: Context,
        info: Info,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean = { false },
        autoInstall: Boolean = true,
    ): InstallResult = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, APK_DIR).apply { if (!exists()) mkdirs() }
        val fileName = info.name.ifBlank { "dafeiyu-toolbox-${info.version}.apk" }
            .substringAfterLast('/').ifBlank { "update.apk" }
        val apk = File(dir, fileName)
        val tmp = File(dir, "$fileName.downloading")

        val urls = linkedSetOf(info.downloadUrl, info.fallbackUrl).filter { it.isNotBlank() }
        if (urls.isEmpty()) {
            return@withContext InstallResult.Failed("下载地址不可用")
        }

        var lastError = ""
        var downloaded = false
        var round = 0
        while (!downloaded && round < DOWNLOAD_ROUNDS) {
            round++
            var retryableFailed = false
            for (url in urls) {
                if (isCancelled()) {
                    runCatching { if (tmp.exists()) tmp.delete() }
                    return@withContext InstallResult.Failed("下载已取消")
                }
                try {
                    fetchInto(url, tmp, info, onProgress, isCancelled)
                    downloaded = true
                    break
                } catch (e: DownloadCancelled) {
                    // 用户取消：删掉未下载完的临时文件，不留下半截安装包
                    runCatching { if (tmp.exists()) tmp.delete() }
                    return@withContext InstallResult.Failed("下载已取消")
                } catch (e: RetryableDownloadException) {
                    lastError = e.message?.takeIf { it.isNotBlank() } ?: "网络异常"
                    retryableFailed = true
                } catch (e: Exception) {
                    lastError = e.message?.takeIf { it.isNotBlank() } ?: "网络异常"
                }
            }
            if (!downloaded && round < DOWNLOAD_ROUNDS) {
                // 只有临时性失败（5xx/超时/断流）才等一会儿重试整轮，404 这类直接放弃
                if (!retryableFailed) break
                val wait = DOWNLOAD_BACKOFF_MS[minOf(round - 1, DOWNLOAD_BACKOFF_MS.size - 1)]
                if (!sleepCancellable(wait, isCancelled)) {
                    runCatching { if (tmp.exists()) tmp.delete() }
                    return@withContext InstallResult.Failed("下载已取消")
                }
            }
        }
        if (!downloaded) {
            val reason = lastError.ifBlank { "网络异常" }
            return@withContext InstallResult.Failed("下载失败：$reason，已自动重试仍未成功，请稍后再试。")
        }

        if (apk.exists() && !apk.delete()) {
            return@withContext InstallResult.Failed("下载失败：旧安装包无法覆盖")
        }
        if (!tmp.renameTo(apk)) {
            return@withContext InstallResult.Failed("下载失败：安装包写入失败")
        }
        onProgress(1f)

        // 下载完成只报告结果：不自动跳系统安装器，由应用内弹窗让用户自己决定何时安装。
        return@withContext InstallResult.Downloaded
    }

    /**
     * 单次下载尝试，支持在已有 `.downloading` 文件基础上用 Range 续传。
     * 成功返回时 [tmp] 已完整写入并通过体积校验；临时性失败抛 [RetryableDownloadException]，
     * 不可恢复的地址/类型错误抛普通异常。中断的临时文件保留，供下一轮续传。
     */
    private fun fetchInto(
        url: String,
        tmp: File,
        info: Info,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean,
    ) {
        var offset = if (tmp.exists()) tmp.length() else 0L
        if (info.size > 0 && offset > info.size) {
            tmp.delete()
            offset = 0L
        }
        if (info.size > 0 && offset == info.size && offset > 0) {
            // 上一轮其实已经下完，只是还没来得及改名
            onProgress(1f)
            return
        }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 20000
            readTimeout = 30000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0 dafeiyu-toolbox")
            setRequestProperty("Accept", "application/vnd.android.package-archive,*/*")
            if (offset > 0) setRequestProperty("Range", "bytes=$offset-")
        }
        try {
            connection.connect()
            val code = connection.responseCode
            when {
                code == 416 -> {
                    // Range 已越界：说明本地残留文件不可用，删除后从头下载
                    tmp.delete()
                    throw RetryableDownloadException("下载断点失效")
                }
                code !in 200..299 -> {
                    val error = friendlyHttpError(code)
                    if (isTransientHttp(code)) {
                        throw RetryableDownloadException(error)
                    }
                    throw DownloadFatalException(error)
                }
            }
            var startOffset = offset
            if (offset > 0 && code == 200) {
                // 站点忽略了 Range，只能从头写
                startOffset = 0L
            } else if (offset > 0 && code == 206) {
                val total = parseContentRangeTotal(connection.getHeaderField("Content-Range"))
                if (info.size > 0 && total > 0 && total != info.size) {
                    tmp.delete()
                    throw RetryableDownloadException("安装包已更新，正在重新下载")
                }
            }
            val total = when {
                info.size > 0 -> info.size
                connection.contentLengthLong > 0 -> startOffset + connection.contentLengthLong
                else -> -1L
            }
            if (total > 0 && startOffset > 0) {
                onProgress((startOffset.toFloat() / total).coerceIn(0f, 0.99f))
            }
            connection.inputStream.use { input ->
                FileOutputStream(tmp, startOffset > 0).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var done = startOffset
                    while (true) {
                        if (isCancelled()) throw DownloadCancelled()
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        done += read
                        if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 0.99f))
                    }
                }
            }
        } catch (e: DownloadCancelled) {
            throw e
        } catch (e: RetryableDownloadException) {
            throw e
        } catch (e: DownloadFatalException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw RetryableDownloadException("连接下载站超时")
        } catch (e: UnknownHostException) {
            throw RetryableDownloadException("网络不可用")
        } catch (e: IOException) {
            throw RetryableDownloadException("下载连接中断")
        } finally {
            connection.disconnect()
        }
        // 完整性校验：中转端点失败时可能返回 JSON 错误页，用最小体积与声明体积双重校验
        val length = tmp.length()
        if (length < 1024 * 1024) {
            tmp.delete()
            throw RetryableDownloadException("下载内容异常")
        }
        if (info.size > 0 && length < info.size) {
            // 流提前结束：保留已下载部分，下一轮 Range 续传
            throw RetryableDownloadException("下载未完成（$length / ${info.size}）")
        }
        if (info.size > 0 && length != info.size) {
            tmp.delete()
            throw RetryableDownloadException("安装包大小不符（$length / ${info.size}）")
        }
    }

    /** 把已下载好的安装包交给系统安装器；供后台下载完成通知调用。 */
    fun installDownloaded(context: Context, info: Info): InstallResult {
        val dir = File(context.cacheDir, APK_DIR)
        val fileName = info.name.ifBlank { "dafeiyu-toolbox-${info.version}.apk" }
            .substringAfterLast('/').ifBlank { "update.apk" }
        val apk = File(dir, fileName)
        if (!apk.exists() || apk.length() < 1024 * 1024) {
            return InstallResult.Failed("安装包不存在或已损坏，请重新下载。")
        }
        val uri: Uri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        } catch (e: Exception) {
            return InstallResult.Failed(
                "安装包授权失败：${e.message ?: "未知错误"}，请重试。"
            )
        }
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(install) }.isFailure) {
            InstallResult.Failed("无法启动系统安装器，请检查是否允许安装未知来源应用。")
        } else {
            InstallResult.InstallStarted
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

    /** 取消下载时清理掉所有未完成的临时安装包（界面「取消下载」调用）。 */
    fun discardPartialDownloads(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, APK_DIR)
            dir.listFiles()?.filter { it.name.endsWith(".downloading") }?.forEach { it.delete() }
        }
    }

    /** 备用：手动打开下载页（仅当应用内下载持续失败时作为兜底展示）。 */
    fun openDownloadPage(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(DOWNLOAD_PAGE))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    // ---- 失败分类、重试与文案 ----

    private class DownloadCancelled : Exception()

    private class RetryableDownloadException(message: String) : Exception(message)

    private class DownloadFatalException(message: String) : Exception(message)

    private class HttpStatusException(val code: Int) : IOException("HTTP $code") {
        val retryable: Boolean
            get() = isTransientHttp(code)
    }

    private fun isTransientHttp(code: Int): Boolean =
        code == 408 || code == 425 || code == 429 || code in 500..599

    private fun friendlyHttpError(code: Int): String = when {
        code == 408 -> "连接下载站超时（408）"
        code == 429 -> "请求过于频繁（429）"
        code in 500..599 -> "下载站暂时繁忙（HTTP $code）"
        else -> "下载站返回 $code"
    }

    /** 对版本接口这类小请求做自动重试：仅 5xx/超时/断网等临时性错误重试。 */
    private fun retryIo(times: Int, block: () -> String): String {
        var last: IOException? = null
        for (i in 0 until times) {
            try {
                return block()
            } catch (e: IOException) {
                val retryable = e !is HttpStatusException || e.retryable
                last = e
                if (!retryable || i == times - 1) throw e
                Thread.sleep(CHECK_BACKOFF_MS[minOf(i, CHECK_BACKOFF_MS.size - 1)])
            }
        }
        throw last ?: IOException("网络异常")
    }

    /** 可被「取消下载」打断的等待；返回 false 表示等待期间被取消。 */
    private fun sleepCancellable(ms: Long, isCancelled: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            if (isCancelled()) return false
            try {
                Thread.sleep(100)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
        }
        return !isCancelled()
    }

    private fun parseContentRangeTotal(header: String?): Long {
        val slash = header?.lastIndexOf('/') ?: return -1L
        if (slash < 0) return -1L
        return header.substring(slash + 1).trim().toLongOrNull() ?: -1L
    }
}
