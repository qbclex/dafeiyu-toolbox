package com.dafeiyu.toolsapp.feature.system.cookie

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * 屏入口 `z9d.g`。标题来自 `aq1` 的 `s6c.b("Cookie 管理")`。
 *
 * 可确认的是清除确认弹窗、状态文案与 `zx5.w` 删除后 toast「已清除」。
 */
@Composable
fun CookieScreen() {
    val context = LocalContext.current
    val io = remember(context) { CookieIo(SharedCookieBackend(context)) }
    var accounts by remember { mutableStateOf<List<SiteCookieAccount>?>(null) }
    var confirmTarget by remember { mutableStateOf<SiteCookieAccount?>(null) }

    LaunchedEffect(Unit) { accounts = io.load() }

    Scaffold(topBar = { TopAppBar(title = { Text(CookieCopy.TITLE) }) }) { inner ->
        val loaded = accounts
        if (loaded == null) {
            Row(
                Modifier.fillMaxSize().padding(inner).padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(CookieCopy.LOADING)
            }
            return@Scaffold
        }

        val account = CookieAccounts.findBilibili(loaded)
        Column(Modifier.fillMaxSize().padding(inner).padding(16.dp)) {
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
                    TextButton(onClick = { confirmTarget = account }) { Text(CookieCopy.CLEAR_CONFIRM) }
                }
            }
        }
    }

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
}

private class SharedCookieBackend(context: Context) : CookieBackend {
    private val prefs = context.getSharedPreferences("site_cookies", Context.MODE_PRIVATE)
    override fun read(): String? = prefs.getString("accounts", null)
    override fun write(raw: String) {
        prefs.edit().putString("accounts", raw).apply()
    }
}
