package com.dafeiyu.toolsapp.feature.platform.account

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.dafeiyu.toolsapp.ui.design.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.dafeiyu.toolsapp.ui.design.Scaffold
import androidx.compose.material3.Tab
import com.dafeiyu.toolsapp.ui.design.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dafeiyu.toolsapp.ui.design.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.R
import com.dafeiyu.toolsapp.feature.recommend.ui.RemoteThumb
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import com.dafeiyu.toolsapp.feature.platform.RNet
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.text.writeClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginRegisterScreen(onDone: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var register by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf(AccountKit.username(context)) }
    var password by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var invite by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun submit() {
        val name = username.trim()
        if (!AccountKit.validUsername(name)) {
            error = AccountKit.USERNAME_RULE
            return
        }
        if (password.length < 6) {
            error = "密码至少 6 位"
            return
        }
        scope.launch {
            loading = true
            error = ""
            val result = withContext(Dispatchers.IO) {
                if (register) {
                    RNet.postJson(AccountKit.REGISTER, AccountKit.registerBody(name, password, email.trim(), invite.trim()))
                } else {
                    RNet.postJson(AccountKit.LOGIN, AccountKit.loginBody(name, password))
                }
            }
            loading = false
            result.onSuccess { body ->
                val token = AccountKit.extractToken(body)
                if (token != null) {
                    AccountKit.saveSession(context, token, name)
                    toast(context, if (register) AccountKit.REGISTER_DONE else AccountKit.LOGIN_DONE)
                    onDone()
                } else {
                    error = AccountKit.extractMessage(body).ifBlank { AccountKit.AUTH_FAIL }
                }
            }.onFailure {
                error = AccountKit.extractMessage(it.message.orEmpty()).ifBlank { AccountKit.AUTH_FAIL }
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(if (register) AccountKit.REGISTER_TITLE else AccountKit.LOGIN_TITLE) }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (register) AccountKit.REGISTER_SUB else AccountKit.LOGIN_SUB,
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("用户名") },
                supportingText = { Text(AccountKit.USERNAME_RULE) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("密码") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            if (register) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("邮箱（可选）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = invite,
                    onValueChange = { invite = it },
                    label = { Text("邀请码（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(onClick = { submit() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
                Text(if (loading) RNet.LOADING else if (register) "注册" else "登录")
            }
            TextButton(onClick = { register = !register; error = "" }, modifier = Modifier.fillMaxWidth()) {
                Text(if (register) "已有账号？去登录" else "没有账号？创建账号")
            }
        }
    }
}

@Composable
private fun LoginRequired(onLogin: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(AccountKit.NEED_LOGIN, style = MaterialTheme.typography.titleMedium)
        Button(onClick = onLogin) { Text("去登录") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onLogin: () -> Unit = {}, onNavigate: (String) -> Unit = {}) {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    val loggedIn = AccountKit.token(context).isNotBlank()

    LaunchedEffect(Unit) {
        if (!loggedIn) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val result = withContext(Dispatchers.IO) {
            AccountKit.fetchRaw(AccountKit.PROFILE, AccountKit.authHeaders(context))
        }
        loading = false
        result.onSuccess { rows = AccountKit.parseRows(it) }.onFailure { error = AccountKit.FAIL }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("个人主页") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!loggedIn) {
                LoginRequired(onLogin)
                return@Column
            }
            Text("当前账号：${AccountKit.username(context)}", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = false, onClick = { onNavigate("Membership") }, label = { Text("会员") })
                FilterChip(selected = false, onClick = { onNavigate("PointsDetail") }, label = { Text("点数") })
                FilterChip(selected = false, onClick = { onNavigate("InviteFriends") }, label = { Text("邀请") })
                FilterChip(selected = false, onClick = { onNavigate("AccountNotifications") }, label = { Text("通知") })
            }
            if (loading) CircularProgressIndicator()
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            rows.forEach { row ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(row.title, style = MaterialTheme.typography.titleSmall)
                        if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
                        if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (!loading && error.isBlank() && rows.isEmpty()) Text(AccountKit.EMPTY)
            OutlinedButton(onClick = { AccountKit.logout(context); onLogin() }, modifier = Modifier.fillMaxWidth()) {
                Text("退出登录")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembershipScreen() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var plans by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var privileges by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(tab) {
        loading = true
        error = ""
        val result = withContext(Dispatchers.IO) {
            if (tab == 0) AccountKit.fetchRows(AccountKit.MEMBERSHIP_PLANS, AccountKit.authHeaders(context))
            else AccountKit.fetchRows(AccountKit.MEMBERSHIP_PRIVILEGES, AccountKit.authHeaders(context))
        }
        loading = false
        result.onSuccess { if (tab == 0) plans = it else privileges = it }.onFailure { error = AccountKit.FAIL }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("大肥鱼会员") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("会员方案") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("会员权益") })
            }
            if (loading) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                item {
                    Text(
                        "目前没有会员专属功能，核心服务对所有人开放。未来若有开发成本很高的新能力，可能会作为会员权益，并保证物超所值。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                items(if (tab == 0) plans else privileges) { row ->
                    Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(row.title, style = MaterialTheme.typography.titleSmall)
                            if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
                            if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonateScreen() {
    val context = LocalContext.current
    Scaffold(topBar = { TopAppBar(title = { Text("捐赠支持") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("通过 QQ 捐赠", style = MaterialTheme.typography.titleMedium)
            Text("截屏后打开 QQ 扫一扫即可。感谢支持，这会直接用于大肥鱼的开发与维护。", style = MaterialTheme.typography.bodySmall)
            RemoteThumb("https://api.dafeiyu-app.vip/i/app_assets/donate/qq_pay.webp", Modifier.fillMaxWidth().height(220.dp))
            TextButton(onClick = { toast(context, "请截屏后打开 QQ 扫一扫") }) { Text("打开 QQ") }
            Text("通过微信捐赠", style = MaterialTheme.typography.titleMedium)
            Text("截屏后打开微信扫一扫即可。感谢支持，这会直接用于大肥鱼的开发与维护。", style = MaterialTheme.typography.bodySmall)
            RemoteThumb("https://api.dafeiyu-app.vip/i/app_assets/donate/wechat_pay.webp", Modifier.fillMaxWidth().height(220.dp))
            TextButton(onClick = { toast(context, "请截屏后打开微信扫一扫") }) { Text("打开微信扫一扫") }
            Text("通过支付宝捐赠", style = MaterialTheme.typography.titleMedium)
            Text("截屏后打开支付宝扫一扫，或点下方按钮直达。感谢支持。", style = MaterialTheme.typography.bodySmall)
            RemoteThumb("https://api.dafeiyu-app.vip/i/app_assets/donate/alipay.webp", Modifier.fillMaxWidth().height(220.dp))
            TextButton(onClick = { openLink(context, "https://qr.alipay.com/") }) { Text("直达捐赠") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountRowsScreen(
    title: String,
    url: String,
    needAuth: Boolean,
    emptyText: String,
    footer: String = "",
    onLogin: () -> Unit = {},
    actionLabel: String = "",
    onAction: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    val loggedIn = AccountKit.token(context).isNotBlank()

    LaunchedEffect(Unit) {
        if (needAuth && !loggedIn) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val result = withContext(Dispatchers.IO) {
            AccountKit.fetchRows(url, AccountKit.authHeaders(context))
        }
        loading = false
        result.onSuccess { rows = it }.onFailure { error = AccountKit.FAIL }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(title) }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (needAuth && !loggedIn) {
                LoginRequired(onLogin)
                return@Column
            }
            if (loading) CircularProgressIndicator()
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            if (!loading && error.isBlank() && rows.isEmpty()) Text(emptyText, style = MaterialTheme.typography.bodySmall)
            if (actionLabel.isNotBlank() && onAction != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
            rows.forEach { row ->
                Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(row.title, style = MaterialTheme.typography.titleSmall)
                        if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
                        if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.labelSmall)
                        if (row.link.startsWith("http")) {
                            Text(
                                "查看",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { openLink(context, row.link) },
                            )
                        }
                    }
                }
            }
            if (footer.isNotBlank()) Text(footer, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
fun PointsDetailScreen(onLogin: () -> Unit = {}) {
    val context = LocalContext.current
    var summary by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var ledger by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    val loggedIn = AccountKit.token(context).isNotBlank()

    LaunchedEffect(Unit) {
        if (!loggedIn) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val headers = AccountKit.authHeaders(context)
        val s = withContext(Dispatchers.IO) { AccountKit.fetchRows(AccountKit.OVERVIEW, headers) }
        val l = withContext(Dispatchers.IO) { AccountKit.fetchRows(AccountKit.POINTS_LEDGER, headers) }
        loading = false
        s.onSuccess { summary = it }.onFailure { error = AccountKit.FAIL }
        l.onSuccess { ledger = it }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("点数明细") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (!loggedIn) {
                LoginRequired(onLogin)
                return@Column
            }
            Text("签到、活动与管理员调整明细", style = MaterialTheme.typography.bodySmall)
            if (loading) CircularProgressIndicator()
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            summary.forEach { row ->
                Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(row.title, style = MaterialTheme.typography.titleSmall)
                        if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (ledger.isNotEmpty()) Text("明细记录", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            ledger.take(30).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(row.title, style = MaterialTheme.typography.bodyMedium)
                        if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.labelSmall)
                    }
                    if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun PointsLeaderboardScreen(onLogin: () -> Unit = {}) {
    AccountRowsScreen(
        title = "点数排行榜",
        url = AccountKit.POINTS_LEADERBOARD,
        needAuth = false,
        emptyText = "榜单暂无数据",
        footer = "登录后查看你的名次。",
        onLogin = onLogin,
    )
}

@Composable
fun PointsLedgerScreen(onLogin: () -> Unit = {}) {
    AccountRowsScreen(
        title = "点数流水",
        url = AccountKit.POINTS_LEDGER,
        needAuth = true,
        emptyText = "暂无点数记录",
        onLogin = onLogin,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaFeiYuLevelsScreen(onLogin: () -> Unit = {}) {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    val loggedIn = AccountKit.token(context).isNotBlank()

    LaunchedEffect(Unit) {
        if (loggedIn) {
            rows = withContext(Dispatchers.IO) {
                AccountKit.fetchRows(AccountKit.OVERVIEW, AccountKit.authHeaders(context)).getOrDefault(emptyList())
            }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("大肥鱼等级") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!loggedIn) {
                LoginRequired(onLogin)
                return@Column
            }
            rows.forEach { row ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(row.title, style = MaterialTheme.typography.titleSmall)
                        if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text("等级与成长目标", style = MaterialTheme.typography.titleMedium)
            (1..10).forEach { level ->
                val need = level * level * 50
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Lv.$level", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(0.3f))
                        Text("累计 $need 经验", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (rows.isEmpty()) Text(AccountKit.EMPTY, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InviteFriendsScreen(onLogin: () -> Unit = {}) {
    val context = LocalContext.current
    var info by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var code by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    val loggedIn = AccountKit.token(context).isNotBlank()

    LaunchedEffect(Unit) {
        if (!loggedIn) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val result = withContext(Dispatchers.IO) { AccountKit.fetchRaw(AccountKit.INVITE_INFO, AccountKit.authHeaders(context)) }
        loading = false
        result.onSuccess { body ->
            info = AccountKit.parseRows(body)
            code = runCatching {
                val root = org.json.JSONObject(body)
                root.optString("inviteCode").ifBlank {
                    root.optJSONObject("data")?.optString("inviteCode").orEmpty()
                }
            }.getOrDefault("")
        }.onFailure { error = AccountKit.FAIL }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("邀请好友") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!loggedIn) {
                LoginRequired(onLogin)
                return@Column
            }
            if (loading) CircularProgressIndicator()
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            if (code.isNotBlank()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("我的邀请码", style = MaterialTheme.typography.labelMedium)
                        Text(code, style = MaterialTheme.typography.headlineSmall)
                        TextButton(onClick = { writeClipboardText(context, code); toast(context, "邀请码已复制") }) {
                            Text("复制邀请码")
                        }
                    }
                }
            }
            info.forEach { row ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(row.title, style = MaterialTheme.typography.titleSmall)
                        if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
                        if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountNotificationsScreen(onLogin: () -> Unit = {}) {
    val context = LocalContext.current
    var category by remember { mutableIntStateOf(0) }
    val categories = listOf("全部", "系统", "互动", "审核")
    var rows by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val loggedIn = AccountKit.token(context).isNotBlank()
    val scope = rememberCoroutineScope()

    suspend fun load() {
        loading = true
        error = ""
        val cat = if (category == 0) "" else categories[category]
        val result = withContext(Dispatchers.IO) {
            AccountKit.fetchRows(AccountKit.NOTIFICATIONS + RNet.encode(cat), AccountKit.authHeaders(context))
        }
        loading = false
        result.onSuccess { rows = it }.onFailure { error = AccountKit.FAIL }
    }

    LaunchedEffect(category, loggedIn) {
        if (loggedIn) load() else loading = false
    }

    Scaffold(topBar = { TopAppBar(title = { Text("消息通知") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            if (!loggedIn) {
                LoginRequired(onLogin)
                return@Column
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEachIndexed { i, c ->
                    FilterChip(selected = i == category, onClick = { category = i }, label = { Text(c) })
                }
            }
            TextButton(onClick = {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        RNet.postEmpty(AccountKit.NOTIFICATIONS_READ_ALL, AccountKit.authHeaders(context))
                    }
                    result.onSuccess { toast(context, "已全部标为已读"); load() }
                }
            }) { Text("全部标为已读") }
            if (loading) CircularProgressIndicator(Modifier.padding(16.dp))
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                items(rows) { row ->
                    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(row.title, style = MaterialTheme.typography.titleSmall)
                            if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
                            if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarModerationScreen() {
    var tab by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<AccountKit.Row>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(tab) {
        loading = true
        error = ""
        val url = if (tab == 0) AccountKit.MODERATION_AVATARS else AccountKit.MODERATION_COVERS
        val result = withContext(Dispatchers.IO) { AccountKit.fetchRows(url) }
        loading = false
        result.onSuccess { rows = it }.onFailure { error = AccountKit.FAIL }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("头像与封面审核") }) }) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("头像") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("封面") })
            }
            if (loading) CircularProgressIndicator(Modifier.padding(16.dp))
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                items(rows) { row ->
                    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (row.link.startsWith("http")) RemoteThumb(row.link, Modifier.height(64.dp).fillMaxWidth(0.25f))
                            Column(Modifier.weight(1f)) {
                                Text(row.title, style = MaterialTheme.typography.titleSmall)
                                if (row.subtitle.isNotBlank()) Text(row.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                if (row.body.isNotBlank()) Text(row.body, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributorScreen() {
    AccountRowsScreen(
        title = "贡献者",
        url = AccountKit.CONTRIBUTORS,
        needAuth = false,
        emptyText = "暂无贡献者信息",
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfringementScreen() {
    val context = LocalContext.current
    Scaffold(topBar = { TopAppBar(title = { Text("内容侵权及违规处理") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RemoteThumb(
                "https://api.dafeiyu-app.vip/i/app_assets/banners/banner_infringement_v5.webp",
                Modifier.fillMaxWidth().height(150.dp),
            )
            Text("如果侵犯了您的权益请点击此处", style = MaterialTheme.typography.titleMedium)
            Text(
                "大肥鱼工具箱仅聚合公开接口与第三方站点内容，不存储版权资源。若你认为某处内容侵犯了你的权益，请准备权属证明与具体页面链接，通过应用内反馈渠道联系我们，我们会在核实后尽快处理。",
                style = MaterialTheme.typography.bodySmall,
            )
            Text("处理流程", style = MaterialTheme.typography.titleSmall)
            Text("1. 提交权属证明与链接\n2. 人工核实内容来源\n3. 下架或替换相关入口\n4. 回复处理结果", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { openLink(context, "https://api.dafeiyu-app.vip") }) { Text("访问大肥鱼官网") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataCardScreen() {
    val context = LocalContext.current
    Scaffold(topBar = { TopAppBar(title = { Text("大肥鱼流量卡") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RemoteThumb(
                "https://api.dafeiyu-app.vip/i/app_assets/banners/banner_data_card_v2.webp",
                Modifier.fillMaxWidth().height(170.dp),
            )
            Text("移动 / 电信 / 联通 / 广电官方授权", style = MaterialTheme.typography.titleMedium)
            Text("0 元下单领取", style = MaterialTheme.typography.headlineSmall)
            Text(
                "流量卡由运营商官方授权渠道发货，下单与实名激活均在运营商页面完成。大肥鱼仅提供入口展示，不参与资费与售后。",
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = { toast(context, "请在应用内入口打开下单页面") }) { Text("了解详情") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficialGroupsScreen() {
    val context = LocalContext.current
    Scaffold(topBar = { TopAppBar(title = { Text("加入官群") }) }) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Card(Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(R.drawable.dafeiyu_qq_group),
                    contentDescription = "大肥鱼工具箱 QQ 群二维码",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("大肥鱼工具箱 · 官方交流群", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "群号 2154077025",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    writeClipboardText(context, "2154077025")
                    toast(context, "群号已复制")
                }) { Text("复制群号") }
                Button(onClick = {
                    val ok = runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("mqqapi://card/show_pslcard?src_type=internal&version=1&uin=2154077025&card_type=group&source=qrcode"),
                            ),
                        )
                    }.isSuccess
                    if (!ok) toast(context, "未安装 QQ，请在 QQ 中搜索群号 2154077025")
                }) { Text("打开 QQ 加群") }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "扫码或搜索群号即可加入；反馈问题、催更、一起摸鱼。加群请遵守群规，谨防第三方交易与诱导。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
