package com.dafeiyu.toolsapp.feature.platform.login

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.games.SiteWebBody
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.platform.RNet
import com.dafeiyu.toolsapp.feature.text.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Composable
fun BiliLoginScreen() {
    SiteWebBody("哔哩哔哩登录", "https://passport.bilibili.com/login")
}

private const val GITHUB_PREFS = "github_oauth"
private const val GITHUB_CLIENT = "client_id"
private const val GITHUB_TOKEN = "access_token"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GithubLoginScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(GITHUB_PREFS, Context.MODE_PRIVATE) }
    var clientId by remember { mutableStateOf(prefs.getString(GITHUB_CLIENT, "").orEmpty()) }
    var userCode by remember { mutableStateOf("") }
    var deviceCode by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val storedToken = prefs.getString(GITHUB_TOKEN, "").orEmpty()

    fun begin() {
        val id = clientId.trim()
        if (id.isBlank()) {
            status = "请填写 GitHub OAuth Client ID"
            return
        }
        scope.launch {
            loading = true
            status = ""
            val result = withContext(Dispatchers.IO) {
                RNet.postForm(
                    "https://github.com/login/device/code",
                    mapOf("client_id" to id, "scope" to "read:user user:email"),
                    mapOf("Accept" to "application/json"),
                )
            }
            loading = false
            result.onSuccess { body ->
                runCatching {
                    val json = JSONObject(body)
                    deviceCode = json.optString("device_code")
                    userCode = json.optString("user_code")
                }
                prefs.edit().putString(GITHUB_CLIENT, id).apply()
                status = "请打开授权页并输入下方代码"
            }.onFailure { status = "无法发起授权，请确认 Client ID 与 Device Flow 配置" }
        }
    }

    fun poll() {
        if (deviceCode.isBlank()) {
            status = "请先发起设备授权"
            return
        }
        scope.launch {
            loading = true
            val result = withContext(Dispatchers.IO) {
                RNet.postForm(
                    "https://github.com/login/oauth/access_token",
                    mapOf(
                        "client_id" to clientId.trim(),
                        "device_code" to deviceCode,
                        "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                    ),
                    mapOf("Accept" to "application/json"),
                )
            }
            loading = false
            result.onSuccess { body ->
                val token = runCatching { JSONObject(body).optString("access_token") }.getOrDefault("")
                if (token.isNotBlank()) {
                    prefs.edit().putString(GITHUB_TOKEN, token).apply()
                    status = "GitHub 账号已加密保存在本机"
                    toast(context, "授权成功")
                } else {
                    status = "尚未完成授权，请在浏览器确认后重试"
                }
            }.onFailure { status = "获取令牌失败，请稍后重试" }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("GitHub 登录") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("使用 GitHub Device Flow 授权，令牌仅保存在本机。", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = clientId,
                onValueChange = { clientId = it },
                label = { Text("OAuth Client ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Button(onClick = { begin() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text("发起设备授权") }
            if (userCode.isNotBlank()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("授权代码", style = MaterialTheme.typography.labelMedium)
                        Text(userCode, style = MaterialTheme.typography.headlineSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { openLink(context, "https://github.com/login/device") }) { Text("打开授权页") }
                            Button(onClick = { poll() }, enabled = !loading) { Text("我已授权") }
                        }
                    }
                }
            }
            if (loading) CircularProgressIndicator()
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
            if (storedToken.isNotBlank()) {
                Text("已保存 GitHub 令牌：${storedToken.take(6)}…", style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = {
                    prefs.edit().remove(GITHUB_TOKEN).apply()
                    toast(context, "已清除 GitHub 令牌")
                }) { Text("清除令牌") }
            }
            Text(
                "OAuth 应用未配置 Device Flow，或 Client ID 配置无效时，授权会失败。请确认你的 GitHub OAuth 应用已启用 Device Flow。",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
