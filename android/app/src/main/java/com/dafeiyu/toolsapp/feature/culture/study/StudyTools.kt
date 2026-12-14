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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private const val ZZU_PACKAGE = "com.zzupocket.app"
private const val RUNSHOT_URL = "https://runshot-f4qks7a912u.qoder.zone/"

@Composable
fun ZzuPocketScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var installed by remember { mutableStateOf(isInstalled(context, ZZU_PACKAGE)) }
    var busy by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf("") }

    SettingsPage(
        title = "ZZUPocket 完整版",
        subtitle = "郑大助手 · 内置官方 0.38.0 · 账号由学校统一认证",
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
                            if (installed) "已安装 · 可直接打开" else "未安装 · 可从内置安装包安装",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                ActionButton("打开 ZZUPocket", FishColors.Blue) {
                    val intent = context.packageManager.getLaunchIntentForPackage(ZZU_PACKAGE)
                    if (intent != null) {
                        context.startActivity(intent)
                    } else {
                        tip = "还没有安装 ZZUPocket，请先点下面的安装按钮。"
                    }
                }
                Spacer(Modifier.height(10.dp))
                ActionButton(
                    if (busy) "正在准备安装包…" else "安装内置 0.38.0",
                    FishColors.Green,
                ) {
                    if (busy) return@ActionButton
                    busy = true
                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val dir = File(context.cacheDir, "update").apply { mkdirs() }
                            val out = File(dir, "zzupocket_0.38.0.apk")
                            context.assets.open("zzupocket/ZZUPocket-0.38.0.apk").use { input ->
                                out.outputStream().use { output -> input.copyTo(output) }
                            }
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                out,
                            )
                            val intent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                                data = uri
                                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                                putExtra(Intent.EXTRA_RETURN_RESULT, false)
                            }
                            withContext(Dispatchers.Main) {
                                busy = false
                                runCatching { context.startActivity(intent) }
                                    .onFailure { tip = "当前系统不允许直接安装，请在文件管理中打开安装包。" }
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                busy = false
                                tip = "安装包准备失败：${e.message ?: "未知错误"}"
                            }
                        }
                    }
                }
                if (tip.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(tip, fontSize = 12.sp, color = FishColors.Orange)
                }
            }
        }
        SettingsGroup {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text("功能说明", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "校园卡、实时电费、课表与成绩等功能由 ZZUPocket 官方提供，账号由学校统一身份认证；本工具箱不保存你的密码。",
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text("开源地址：github.com/3beuml/ZZUPocket（MIT）", fontSize = 11.sp, color = FishColors.Blue)
            }
        }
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
        scrollable = false,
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
            ActionButton("刷新页面", FishColors.Green, Modifier.weight(1f)) {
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
