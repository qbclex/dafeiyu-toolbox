package com.dafeiyu.toolsapp.feature.culture.study

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.dafeiyu.toolsapp.ui.shell.FishColors
import com.dafeiyu.toolsapp.ui.shell.SettingsGroup
import com.dafeiyu.toolsapp.ui.shell.SettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// ZZUPocket 是开源项目（github.com/3beuml/ZZUPocket，MIT），安装包来自其官方发布版本。
// 之前把官方 0.38.0 安装包内置在 assets 里，等于让所有用户都为不用的功能付体积；
// 现改为按需下载：只有选择使用时才拉取安装包并安装，不用的人不占空间。
// 下载源托管在 WorkBuddy 网页（国内可访问），不走 GitHub，避免国内网络连不上；
// 链接需带 sharecode 才能访问，故此处为完整地址。
private const val ZZU_PACKAGE = "com.zzupocket.app"
private const val ZZU_APK_URL =
    "https://zzupocket-download-95204.app.workbuddy.host/download?sharecode=7UVTPGOSX7"
private const val ZZU_APK_NAME = "ZZUPocket.apk"
private const val RUNSHOT_URL = "https://runshot-f4qks7a912u.qoder.zone/"

@Composable
fun ZzuPocketScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var installed by remember { mutableStateOf(isInstalled(context, ZZU_PACKAGE)) }
    var askUse by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(-1f) }
    var tip by remember { mutableStateOf("") }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // 已安装的用户：进来只为跳转，不做任何下载/安装动作。
    LaunchedEffect(installed) {
        if (installed) {
            openZzu(context)
            onBack()
        }
    }

    if (installed) return

    SettingsPage(
        title = "ZZUPocket",
        subtitle = "郑大助手 · 开源项目 · 按需下载",
        onBack = onBack,
    ) {
        SettingsGroup {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = FishColors.Blue.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            Icons.Rounded.School,
                            contentDescription = null,
                            tint = FishColors.Blue,
                            modifier = Modifier.padding(12.dp).size(30.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("ZZUPocket 郑大助手", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "未安装 · 安装包不在工具箱内，选择使用才下载",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "课表、成绩、校园卡、实时电费等由 ZZUPocket 官方提供，账号经学校统一身份认证；本工具箱不保存你的密码。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "为节省容量，安装包默认不内置。只有你点「使用」时才会从国内镜像下载约 7 MB 官方安装包；不用则不下载、不占用空间。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        ActionButton("使用 ZZUPocket", FishColors.Blue) { askUse = true }
        if (busy) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        if (progress >= 0) "正在下载官方安装包 · ${(progress * 100).toInt()}%"
                        else "正在连接下载服务器…",
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (progress >= 0) progress else 0f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(tip, fontSize = 12.sp, color = FishColors.Red, lineHeight = 17.sp)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "开源地址：github.com/3beuml/ZZUPocket（MIT）",
            fontSize = 11.sp,
            color = FishColors.Blue,
            modifier = Modifier.clickable {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/3beuml/ZZUPocket")),
                    )
                }
            },
        )
    }

    if (askUse) {
        AlertDialog(
            onDismissRequest = { askUse = false },
            title = { Text("使用 ZZUPocket？") },
            text = {
                Text(
                    "将从国内镜像下载约 7 MB 官方安装包并安装。不使用请点「暂不使用」，不会下载、不占用空间。",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askUse = false
                    busy = true
                    tip = ""
                    progress = -1f
                    scope.launch {
                        val result = downloadAndInstall(context) { progress = it }
                        busy = false
                        if (result.startsWith("ok")) {
                            onBack()
                        } else {
                            tip = result
                        }
                    }
                }) { Text("使用并下载") }
            },
            dismissButton = {
                TextButton(onClick = { askUse = false }) { Text("暂不使用") }
            },
        )
    }
}

/** 打开用户已安装的 ZZUPocket；打不开时给出提示由调用方处理。 */
private fun openZzu(context: Context): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(ZZU_PACKAGE)
        ?: return false
    return runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

/** 从 WorkBuddy 下载站获取官方最新安装包到应用私有缓存，下载完成后拉起系统安装器。 */
private suspend fun downloadAndInstall(
    context: Context,
    onProgress: (Float) -> Unit,
): String = withContext(Dispatchers.IO) {
    try {
        // FileProvider 只授权 cache/zzu_install/ 子目录，不能直接放 cache 根目录
        val apkDir = File(context.cacheDir, "zzu_install").apply { if (!exists()) mkdirs() }
        val apk = File(apkDir, ZZU_APK_NAME)
        val connection = (URL(ZZU_APK_URL).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 20000
            readTimeout = 30000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0 dafeiyu-toolbox")
        }
        connection.connect()
        if (connection.responseCode !in 200..299) {
            return@withContext "下载失败（HTTP ${connection.responseCode}），请检查网络后重试。"
        }
        val total = connection.contentLength
        connection.inputStream.use { input ->
            apk.outputStream().use { out ->
                val buffer = ByteArray(16 * 1024)
                var read: Int
                var done = 0L
                while (input.read(buffer).also { read = it } != -1) {
                    out.write(buffer, 0, read)
                    done += read
                    if (total > 0) onProgress(done.toFloat() / total)
                }
            }
        }
        connection.disconnect()
        if (apk.length() < 1024 * 1024) {
            return@withContext "下载内容异常，请稍后重试。"
        }
        val uri: Uri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        } catch (e: Exception) {
            return@withContext "安装包授权失败：${e.message ?: "未知错误"}，请重试。"
        }
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(install) }.isFailure) {
            "无法启动系统安装器，请检查是否允许安装未知来源应用。"
        } else {
            "ok"
        }
    } catch (e: Exception) {
        "下载失败：${e.message ?: "网络异常"}，请检查网络后重试。"
    }
}

@Composable
fun RunShotScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refreshKey by remember { mutableStateOf(0) }
    SettingsPage(
        title = "RUNSHOT 跑步截图",
        subtitle = RUNSHOT_URL,
        onBack = onBack,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ActionButton("在浏览器打开", FishColors.Blue, Modifier.weight(1f)) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RUNSHOT_URL)))
                }.onFailure { }
            }
            ActionButton("刷新页面", FishColors.Green, modifier = Modifier.weight(1f)) {
                refreshKey += 1
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(RUNSHOT_URL)
                    }
                },
                update = { webView ->
                    if (refreshKey > 0) webView.reload()
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "页面内容由 RUNSHOT 站点提供，需要联网使用。",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun isInstalled(context: Context, packageName: String): Boolean = runCatching {
    context.packageManager.getPackageInfo(packageName, 0) != null
}.getOrDefault(false)

@Composable
private fun ActionButton(
    text: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = tint,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text,
            color = androidx.compose.ui.graphics.Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(vertical = 11.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
