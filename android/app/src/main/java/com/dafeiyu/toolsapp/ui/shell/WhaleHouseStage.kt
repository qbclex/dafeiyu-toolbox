package com.dafeiyu.toolsapp.ui.shell

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File

/**
 * 肥鱼小屋的 3D 场景承载：把 assets/whale_house/ 里那份离线 Three.js 场景
 * （index.html + 本地 GLB 角色）塞进 WebView，用 Compose 包一层。
 *
 * 场景自己不联网、不需要任何权限；编号通过 ?no= 与 Android.getResidentNumber() 双通道写入，
 * 镜头 / 昼夜 / 动作走 WhaleHouse.* 的 JS 接口。
 */
@Composable
fun WhaleHouseStage(
    residentNo: Int,
    view: String,
    night: Boolean,
    modifier: Modifier = Modifier,
    card: Boolean = true,
    active: Boolean = true,
    petSignal: Int = 0,
    onReady: () -> Unit = {},
    onPet: () -> Unit = {},
) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    val latestOnReady by rememberUpdatedState(onReady)
    val latestOnPet by rememberUpdatedState(onPet)
    val bridge = remember { WhaleSceneBridge(context.applicationContext) }

    // 编号 / 镜头 / 昼夜：WebView 一旦就绪就立刻对齐，之后随 Compose 状态联动
    LaunchedEffect(ready, residentNo, view, night) {
        bridge.residentNo = residentNo.coerceAtLeast(1)
        bridge.view = view
        bridge.night = night
        if (ready) bridge.syncAll()
    }
    LaunchedEffect(ready, petSignal) {
        if (ready && petSignal > 0) bridge.js("WhaleHouse.setAnimation('pet')")
    }
    LaunchedEffect(ready, active) {
        if (ready) bridge.js(if (active) "WhaleHouse.resume()" else "WhaleHouse.pause()")
    }
    DisposableEffect(bridge) {
        bridge.onReady = {
            ready = true
            latestOnReady()
        }
        bridge.onPetEvent = { latestOnPet() }
        onDispose {
            bridge.onReady = null
            bridge.onPetEvent = null
        }
    }

    Box(modifier.background(Color(0xFF0E2230))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx -> bridge.create(ctx, residentNo, view, night, card) },
            onRelease = { web ->
                bridge.onReady = null
                bridge.onPetEvent = null
                bridge.web = null
                bridge.ready = false
                web.removeJavascriptInterface("Android")
                (web.parent as? ViewGroup)?.removeView(web)
                web.destroy()
            },
        )
        if (!ready) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFFC8A45C),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        "正在搭建鲸屋…",
                        color = Color(0xFFC8A45C),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/** WebView + JS 桥。跨重组复用，就绪前把待写入的编号/镜头缓存下来，就绪后一次性对齐。 */
internal class WhaleSceneBridge(private val appContext: Context) {

    @Volatile var web: WebView? = null
    @Volatile var ready: Boolean = false
    @Volatile var residentNo: Int = 1
    var view: String = "overview"
    var night: Boolean = false
    var onReady: (() -> Unit)? = null
    /** 场景里点中角色/饭碗时回调（JS 直接调 Android.onPet） */
    var onPetEvent: (() -> Unit)? = null

    fun js(code: String) {
        web?.evaluateJavascript(code, null)
    }

    fun syncAll() {
        if (!ready) return
        js("WhaleHouse.setResidentNumber($residentNo)")
        js("WhaleHouse.setView('${view.replace("'", "")}')")
        js("WhaleHouse.setDayNight('${if (night) "night" else "day"}')")
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun create(
        ctx: Context,
        no: Int,
        view: String,
        night: Boolean,
        card: Boolean,
    ): WebView = WebView(ctx).apply {
        setBackgroundColor(AndroidColor.parseColor("#0E2230"))
        overScrollMode = View.OVER_SCROLL_NEVER
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            // file:// 下要读同目录的 GLB 与贴图；跨域仍禁止
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = true
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            // 场景自己处理单指拖动与双指缩放，别让 WebView 抢走手势
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = false
            loadWithOverviewMode = false
        }
        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(m: android.webkit.ConsoleMessage): Boolean {
                // 场景的 JS 报错只走 console，转发到 logcat 方便排障
                Log.d("WhaleScene", "${m.message()} @ ${m.sourceId()}:${m.lineNumber()}")
                return true
            }
        }
        // 白名单：只放行本地 assets 场景，任何外链一律拦下
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val url = r.url?.toString().orEmpty()
                return !url.startsWith("file:///android_asset/whale_house/")
            }
        }
        addJavascriptInterface(this@WhaleSceneBridge, "Android")
        this@WhaleSceneBridge.web = this
        this@WhaleSceneBridge.ready = false
        this@WhaleSceneBridge.residentNo = no.coerceAtLeast(1)
        this@WhaleSceneBridge.view = view
        this@WhaleSceneBridge.night = night
        loadUrl(sceneUrl(no, view, night, card))
    }

    private fun sceneUrl(no: Int, view: String, night: Boolean, card: Boolean): String {
        val sb = StringBuilder("file:///android_asset/whale_house/index.html")
        sb.append("?no=").append(no.coerceAtLeast(1))
        sb.append("&view=").append(view)
        sb.append("&mode=").append(if (night) "night" else "day")
        sb.append(if (card) "&chrome=card" else "&chrome=full")
        return sb.toString()
    }

    @JavascriptInterface
    fun getResidentNumber(): Int = residentNo

    @JavascriptInterface
    fun onSceneReady() {
        ready = true
        web?.post {
            syncAll()
            onReady?.invoke()
        }
    }

    /** 场景里点到了她或那碗饭：撒娇动作由 JS 播，记账与台词交回 Compose。 */
    @JavascriptInterface
    fun onPet() {
        web?.post { onPetEvent?.invoke() }
    }

    /** 场景右上角相机：dataUrl 形如 data:image/png;base64,... */
    @JavascriptInterface
    fun onCapture(dataUrl: String) {
        if (!dataUrl.startsWith("data:image/png;base64,")) return
        web?.post { saveShot(dataUrl) }
    }

    private fun saveShot(dataUrl: String) {
        val bytes = runCatching {
            Base64.decode(dataUrl.substringAfter("base64,"), Base64.DEFAULT)
        }.getOrNull() ?: return
        if (bytes.isEmpty()) return

        val name = "鲸屋居民_${residentNo}_${System.currentTimeMillis()}.png"
        // Android 10+ 免存储权限直接进相册；更低版本退回应用私有目录
        val inGallery = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/大肥鱼工具箱")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = appContext.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            com.dafeiyu.toolsapp.feature.system.download.DownloadCenter.record(appContext, uri, name, "鲸鱼小屋")
            true
        }.getOrDefault(false)

        if (!inGallery) {
            val base = appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: appContext.filesDir
            val dir = File(base, "鲸屋")
            runCatching {
                dir.mkdirs()
                File(dir, name).writeBytes(bytes)
            }
        }
        Toast.makeText(
            appContext,
            if (inGallery) "截图已存入相册 · 大肥鱼工具箱" else "截图已存入应用目录",
            Toast.LENGTH_SHORT,
        ).show()
    }
}
