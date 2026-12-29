package com.dafeiyu.toolsapp.feature.system.cookie

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.ui.design.Scaffold
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import com.dafeiyu.toolsapp.ui.shell.AppCard
import com.dafeiyu.toolsapp.ui.shell.Feedback

/**
 * 通用 Cookie 管理页（设置 → 通用 → Cookie 管理）。
 *
 * 分两块：
 *  - 站点登录态（哔哩哔哩）：影视解析高清清晰度需要的登录 Cookie；
 *  - 内嵌网页 Cookie：工具箱内用 WebView 打开的各站点留下的 Cookie，
 *    支持「是否允许保存」开关、按域名清除、全部清除。
 */
@Composable
fun CookieScreen() {
    val context = LocalContext.current
    val io = remember(context) { CookieIo(SharedCookieBackend(context)) }
    var accounts by remember { mutableStateOf<List<SiteCookieAccount>?>(null) }
    var confirmTarget by remember { mutableStateOf<SiteCookieAccount?>(null) }

    var domains by remember { mutableStateOf<List<WebCookieStore.DomainEntry>>(emptyList()) }
    var accepting by remember { mutableStateOf(WebCookieStore.isAccepting()) }
    var confirmDomain by remember { mutableStateOf<String?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { accounts = io.load() }
    LaunchedEffect(refreshTick) { domains = WebCookieStore.domains(context) }

    Scaffold(topBar = { TopAppBar(title = { Text(CookieCopy.TITLE) }) }) { inner ->
        val loaded = accounts
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))

            // -------------------------------------------------------- 站点登录态（B 站）
            AppCard(Modifier.fillMaxWidth(), corner = 14.dp) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text("站点登录态", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    if (loaded == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.padding(end = 10.dp))
                            Text(CookieCopy.LOADING)
                        }
                    } else {
                        val account = CookieAccounts.findBilibili(loaded)
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    account?.displayName ?: SiteCookieAccount.BILIBILI_NAME,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    CookieStatus.of(account),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (account != null) {
                                TextButton(onClick = { confirmTarget = account }) {
                                    Text(CookieCopy.CLEAR_CONFIRM)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // -------------------------------------------------------- 内嵌网页 Cookie
            AppCard(Modifier.fillMaxWidth(), corner = 14.dp) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("允许网站保存 Cookie", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "关闭后，内嵌网页登录态与偏好将不再被记住",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = accepting,
                            onCheckedChange = { next ->
                                accepting = next
                                WebCookieStore.setAccepting(next)
                                Feedback.toggle(context, next)
                            },
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (domains.isEmpty()) "暂无内嵌网页访问记录" else "内嵌网页已访问 ${domains.size} 个站点",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (domains.isNotEmpty()) {
                            TextButton(onClick = { confirmClearAll = true }) {
                                Text("清除全部", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    if (domains.isNotEmpty()) {
                        domains.forEach { entry ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { confirmDomain = entry.domain }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.domain,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                    Text(
                                        if (entry.cookieCount > 0) "${entry.cookieCount} 条 Cookie" else "无 Cookie",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "清除",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "清除 Cookie 后，需要重新登录对应站点；清除全部会一并删除各站点的本地存储数据。",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    // 清除 B 站登录态
    val target = confirmTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { confirmTarget = null },
            title = { Text(CookieCopy.CLEAR_DIALOG_TITLE) },
            text = { Text(CookieCopy.clearDialogBody(target.displayName)) },
            confirmButton = {
                TextButton(onClick = {
                    accounts = io.clear(target.siteId)
                    confirmTarget = null
                    Toast.makeText(context, CookieCopy.CLEARED, Toast.LENGTH_SHORT).show()
                }) { Text(CookieCopy.CLEAR_CONFIRM) }
            },
            dismissButton = {
                TextButton(onClick = { confirmTarget = null }) { Text(CookieCopy.CLEAR_CANCEL) }
            },
        )
    }

    // 清除单个域名 Cookie
    val domain = confirmDomain
    if (domain != null) {
        AlertDialog(
            onDismissRequest = { confirmDomain = null },
            title = { Text("清除站点 Cookie") },
            text = { Text("确定清除「$domain」的 Cookie？该站点可能需要重新登录。") },
            confirmButton = {
                TextButton(onClick = {
                    WebCookieStore.clearDomain(context, domain)
                    confirmDomain = null
                    refreshTick += 1
                    Feedback.done(context)
                    Toast.makeText(context, "已清除 $domain 的 Cookie", Toast.LENGTH_SHORT).show()
                }) { Text("清除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDomain = null }) { Text("取消") }
            },
        )
    }

    // 清除全部
    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("清除全部 Cookie") },
            text = { Text("将清除所有内嵌网页的 Cookie 与站点数据，各站点登录状态会丢失。") },
            confirmButton = {
                TextButton(onClick = {
                    WebCookieStore.clearAll(context)
                    confirmClearAll = false
                    refreshTick += 1
                    Feedback.done(context)
                    Toast.makeText(context, "已清除全部 Cookie 与站点数据", Toast.LENGTH_SHORT).show()
                }) { Text("全部清除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text("取消") }
            },
        )
    }
}

private class SharedCookieBackend(context: Context) : CookieBackend {
    private val prefs = context.getSharedPreferences("site_cookies", Context.MODE_PRIVATE)
    override fun read(): String? = prefs.getString("accounts", null)
    override fun write(raw: String) {
        prefs.edit().putString("accounts", raw).apply()
    }
}
