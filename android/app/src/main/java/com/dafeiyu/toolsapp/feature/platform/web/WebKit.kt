package com.dafeiyu.toolsapp.feature.platform.web

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.dafeiyu.toolsapp.ui.design.BackCircleButton
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import com.dafeiyu.toolsapp.ui.shell.AppCard
import com.dafeiyu.toolsapp.ui.shell.Feedback
import com.dafeiyu.toolsapp.ui.shell.FishColors
import kotlinx.coroutines.delay

/** 一个可在工具箱内内嵌打开的站点/网页入口。 */
data class WebSite(
    val name: String,
    val desc: String,
    val url: String,
    val tag: String = "全部",
)

/**
 * 内嵌网页主体：WebView 在应用内打开，不跳默认浏览器。
 * [onBack] 非空时顶栏返回键回到上一级（如站点列表）；为空时用系统返回键。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewBody(title: String, url: String, onBack: (() -> Unit)? = null) {
    var progress by remember { mutableStateOf(0) }
    var ready by remember { mutableStateOf(false) }
    var overlayVisible by remember { mutableStateOf(true) }

    LaunchedEffect(ready) {
        if (ready) {
            delay(3_000)
            overlayVisible = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = if (onBack != null) {
                    { BackCircleButton(onClick = onBack) }
                } else null,
            )
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                        settings.setSupportMultipleWindows(false)
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(
                                view: WebView?,
                                url: String?,
                                favicon: android.graphics.Bitmap?,
                            ) {
                                // 记录访问过的域名，供「设置 → Cookie 管理」按站点查看/清除
                                url?.let { com.dafeiyu.toolsapp.feature.system.cookie.WebCookieStore.record(context, it) }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                progress = 100
                                ready = true
                            }
                        }
                        loadUrl(url)
                    }
                },
                update = { },
            )
            if (overlayVisible) {
                Column(
                    Modifier.fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    Text("内嵌网页模式 · 内容由站点实时提供", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "站点响应较慢时请稍候，页面载入后会自动显示完整内容",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (progress < 100) {
                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        }
    }
}

/**
 * 站点聚合页骨架：标签筛选 + 两列站点卡片，点击后内嵌打开。
 * 用于学习资源、网盘搜索、网页小游戏、壁纸网站、网页工具等「网页入口」类工具。
 */
@Composable
fun SiteHubScreen(
    title: String,
    subtitle: String,
    sites: List<WebSite>,
    onBack: () -> Unit,
    accent: androidx.compose.ui.graphics.Color = FishColors.Blue,
) {
    var current by remember { mutableStateOf<WebSite?>(null) }
    val cur = current
    if (cur != null) {
        WebViewBody(title = cur.name, url = cur.url, onBack = { current = null })
        return
    }

    val context = LocalContext.current
    var tag by remember { mutableStateOf("全部") }
    val tags = listOf("全部") + sites.map { it.tag }.distinct()

    Scaffold(
        topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { BackCircleButton(onClick = onBack) }) },
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tags.forEach { t ->
                    val active = t == tag
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable {
                            tag = t
                            Feedback.tap(context)
                        },
                    ) {
                        Text(
                            t,
                            fontSize = 12.sp,
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val shown = sites.filter { tag == "全部" || it.tag == tag }
                items(shown.size) { i ->
                    val site = shown[i]
                    AppCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            Feedback.tap(context)
                            current = site
                        },
                        corner = 14.dp,
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(8.dp).clip(CircleShape).background(accent),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    site.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    site.desc,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                site.tag,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
