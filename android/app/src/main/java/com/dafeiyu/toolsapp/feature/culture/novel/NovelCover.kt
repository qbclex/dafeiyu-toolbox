package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * 小说封面解析：
 * sm.cn 热榜偶尔会给出张冠李戴的第三方封面（如把盗版站的错图挂在经典书上）。
 * 对 sm.cn 代理 URL 先还原原始地址，可信官方图床直接用；
 * 来源可疑或无法确认时，用起点搜索按「书名 + 作者」校验后取官方封面，取不到宁可留渐变占位也不显示错图。
 */
object NovelCoverKit {
    private const val PREFS = "novel_cover_resolve_v1"
    private const val UA =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memory = ConcurrentHashMap<String, String>()

    /** 已知可靠的官方/大厂封面图床（域名后缀匹配）。 */
    private val trustedHosts = listOf(
        "yuewen.com", "qidian.com", "myqcloud.com", "qimiao.com", "byteimg.com",
        "11222.cn", "hongxiu.com", "zongheng.com", "ciweimao.com", "jjwxc.net",
        "17k.com", "motie.com", "shuqi.com", "qq.com", "zjcdn.com", "kuaikanmanhua.com",
    )

    /** 已知会挂错图/盗版图床：即使不在白名单也要明确排除。 */
    private val blockedHosts = listOf("latu.cc", "zimgs.cn")

    /** 从 sm.cn 的 `s2.zimgs.cn/ims?...&key=<base64>` 代理链接还原真实图片地址。 */
    fun decodeOriginal(icon: String): String {
        if (icon.isBlank()) return ""
        val key = runCatching { Uri.parse(icon).getQueryParameter("key") }.getOrNull()
        if (!key.isNullOrBlank()) {
            val decoded = runCatching {
                String(Base64.decode(key, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
            }.getOrNull()
            if (!decoded.isNullOrBlank() && decoded.startsWith("http", true)) return decoded
        }
        return icon
    }

    private fun hostOf(url: String): String =
        runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")

    private fun isTrusted(icon: String): Boolean {
        val host = hostOf(decodeOriginal(icon))
        if (host.isBlank()) return false
        if (blockedHosts.any { host == it || host.endsWith(".$it") || host.contains(it) }) return false
        return trustedHosts.any { host == it || host.endsWith(".$it") }
    }

    /** 立即可确定的封面；null 表示需要异步校验/解析。 */
    fun quick(icon: String): String? = when {
        icon.isBlank() -> ""
        isTrusted(icon) -> icon
        else -> null
    }

    suspend fun resolve(context: Context, title: String, author: String, icon: String): String {
        if (icon.isBlank()) return ""
        if (isTrusted(icon)) return icon
        val key = "$title|$author"
        memory[key]?.let { return it }
        val prefs = context.getSharedPreferences(PREFS, 0)
        prefs.getString(key, null)?.let {
            memory[key] = it
            return it
        }
        val resolved = withContext(Dispatchers.IO) {
            val qidian = qidianCover(title, author)
            // 只有可信图床才回退到 sm.cn 原图；可疑图床取不到可靠封面就留空显示占位图
            if (qidian.isNotBlank()) qidian else ""
        }
        memory[key] = resolved
        prefs.edit().putString(key, resolved).apply()
        return resolved
    }

    private fun normalize(raw: String): String =
        raw.replace(Regex("<[^>]+>"), "")
            .replace(Regex("[\\s\\u3000]+"), "")
            .replace(Regex("[：:，,。.！!？?、（）()《》<>“”\"'·\\-—_]"), "")
            .lowercase()

    /** 起点移动端搜索按书名前缀 + 作者核验，返回官方封面 URL；无可靠匹配返回空串。 */
    private fun qidianCover(title: String, author: String): String = runCatching {
        val url = "https://m.qidian.com/search?kw=" + URLEncoder.encode(title, "UTF-8")
        val html = client.newCall(
            Request.Builder().url(url).header("User-Agent", UA).build()
        ).execute().use { resp ->
            if (!resp.isSuccessful) return@use ""
            resp.body?.string().orEmpty()
        }
        if (html.isBlank() || !html.contains("qdbimg")) return ""
        val nTitle = normalize(title)
        val nAuthor = normalize(author)
        if (nTitle.isBlank()) return ""
        // 每个搜索结果以 data-index="N" 开头
        html.split("data-index=\"").drop(1).forEach { block ->
            val nameHtml = Regex("<h2[^>]*>([\\s\\S]*?)</h2>").find(block)
                ?.groupValues?.get(1) ?: return@forEach
            val name = normalize(nameHtml)
            val cover = Regex("data-src=\"(//bookcover\\.yuewen\\.com/qdbimg/[^\"]+)\"")
                .find(block)?.groupValues?.get(1)
                ?.let { "https:$it" } ?: return@forEach
            val text = normalize(block)
            val nameOk = name == nTitle || (name.startsWith(nTitle) && name.length <= nTitle.length + 8)
            val authorOk = nAuthor.isBlank() || text.contains(nAuthor)
            if (nameOk && authorOk) return cover
        }
        ""
    }.getOrDefault("")

    fun coverGradient(title: String): Brush {
        val palettes = listOf(
            listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A)),
            listOf(Color(0xFF8B5CF6), Color(0xFF4C1D95)),
            listOf(Color(0xFFF97316), Color(0xFF9A3412)),
            listOf(Color(0xFF10B981), Color(0xFF065F46)),
            listOf(Color(0xFFEC4899), Color(0xFF831843)),
            listOf(Color(0xFF06B6D4), Color(0xFF164E63)),
        )
        return Brush.linearGradient(palettes[(title.hashCode() and 0x7fffffff) % palettes.size])
    }
}

/** 封面组件：支持 sm.cn 代理图校验、可疑封面回退渐变占位，避免热榜封面张冠李戴。 */
@Composable
fun NovelCoverImage(
    cover: String,
    title: String,
    author: String,
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp,
) {
    val context = LocalContext.current
    val quick = remember(cover) { NovelCoverKit.quick(cover) }
    var resolved by remember(cover, title, author) { mutableStateOf(quick) }
    LaunchedEffect(cover, title, author) {
        if (resolved == null) resolved = NovelCoverKit.resolve(context, title, author, cover)
    }
    Box(modifier.clip(RoundedCornerShape(corner)), contentAlignment = Alignment.Center) {
        val shown = resolved
        if (!shown.isNullOrBlank()) {
            RemoteThumb(shown, Modifier.fillMaxSize())
        } else {
            Box(
                Modifier.fillMaxSize().background(NovelCoverKit.coverGradient(title)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    title.trim().take(1).ifBlank { "书" },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
        }
    }
}

/** 热门推荐内置封面（assets/novel_covers 下打包的离线封面，避免网络失败变成纯色块）。 */
@Composable
fun AssetNovelCover(
    assetName: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val bitmap = remember(assetName) {
        runCatching {
            context.assets.open("novel_covers/$assetName").use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}