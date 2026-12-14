package com.dafeiyu.toolsapp.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.feature.news.NewsNet
import com.dafeiyu.toolsapp.feature.recommend.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * 小屋的 Star 门槛。
 *
 * 门牌号通过公开接口领取，不要求账号登录：
 *   GET /repos/{owner}/{repo}/stargazers?per_page=100&page=N
 * 带 star+json 头能拿到 starred_at，列表按时间升序，找到自己的位置就是「第几位」。
 * 只读公开数据、不需要任何权限，也不上传任何东西。
 */
object StarGate {
    const val OWNER = "qbclex"
    const val REPO = "dafeiyu-toolbox"
    const val REPO_URL = "https://github.com/$OWNER/$REPO"
    const val STAR_URL = REPO_URL

    sealed interface Check {
        /** 已 star，serial 是按 star 时间排下来的位次（从 1 开始）。 */
        data class Starred(val serial: Int) : Check

        /** 查到了这个用户，但仓库的 star 列表里没有他。 */
        data object NotStarred : Check

        /** 用户名不存在（或 API 说没有这个人）。 */
        data object NoSuchUser : Check

        /** 网络不通 / 被限流，无法判断。 */
        data object Unavailable : Check
    }

    fun normalize(login: String): String = login.trim().removePrefix("@").trim()

    /** 阻塞调用，请在 IO 线程使用。最多翻 10 页（1000 个 star）。 */
    fun check(login: String): Check {
        val name = normalize(login)
        if (name.isEmpty()) return Check.NoSuchUser
        val headers = mapOf(
            "Accept" to "application/vnd.github.star+json",
            "X-GitHub-Api-Version" to "2022-11-28",
        )
        val user = NewsNet.get("https://api.github.com/users/$name", headers)
        if (user.isFailure) return Check.Unavailable
        if (user.getOrNull()?.contains("\"login\"") != true) return Check.NoSuchUser

        for (page in 1..10) {
            val res = NewsNet.get(
                "https://api.github.com/repos/$OWNER/$REPO/stargazers?per_page=100&page=$page",
                headers,
            )
            val body = res.getOrNull() ?: return Check.Unavailable
            val arr = runCatching { JSONArray(body) }.getOrNull() ?: return Check.Unavailable
            if (arr.length() == 0) break
            for (i in 0 until arr.length()) {
                val who = arr.optJSONObject(i)?.optJSONObject("user")?.optString("login").orEmpty()
                if (who.equals(name, ignoreCase = true)) {
                    return Check.Starred((page - 1) * 100 + i + 1)
                }
            }
            if (arr.length() < 100) break
        }
        return Check.NotStarred
    }
}

/**
 * 未验证时的门槛页：说清楚为什么、给两步操作、验证通过后把编号交给调用方。
 */
@Composable
fun StarGateScreen(
    onBack: () -> Unit,
    onGranted: (login: String, serial: Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var login by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }

    SettingsPage(
        title = "肥鱼小屋",
        subtitle = "这间屋子只留给点过 Star 的人",
        onBack = onBack,
    ) {
        // 门牌示意：和屋里墙上挂的是同一块
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth().height(196.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(196.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = androidx.compose.ui.graphics.Color(0xFF2A231B),
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 8.dp,
                    ) {
                        Column(
                            Modifier.padding(horizontal = 26.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "NO. — — — —",
                                color = androidx.compose.ui.graphics.Color(0xFFE6C98A),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "STAR · 鲸屿",
                                color = androidx.compose.ui.graphics.Color(0xFFB79A63),
                                fontSize = 9.sp,
                                letterSpacing = 3.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "点了 Star，这块牌子才会写上你的号",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SettingsGroupTitle("怎么开通")
        SettingsGroup {
            StepRow(1, "打开仓库点 Star", "右上角的 Star 按钮，点成黄星就行，之后可以取消")
            SettingsDivider()
            StepRow(2, "填 GitHub 用户名", "只读公开的 star 列表来核对，不登录、不上传、不存 token")
            SettingsDivider()
            StepRow(3, "验证并领编号", "编号按 star 时间排位，钉在屋里墙上")
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { openLink(context, StarGate.STAR_URL) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("去 GitHub 点亮 Star")
        }

        Spacer(Modifier.height(14.dp))
        SettingsGroupTitle("验证")
        SettingsGroup {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                OutlinedTextField(
                    value = login,
                    onValueChange = {
                        login = it
                        failed = false
                        message = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("GitHub 用户名，例如 qbclex", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    isError = failed,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        enabled = !checking && login.isNotBlank(),
                        onClick = {
                            checking = true
                            message = ""
                            failed = false
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { StarGate.check(login) }
                                checking = false
                                when (result) {
                                    is StarGate.Check.Starred -> {
                                        val name = StarGate.normalize(login)
                                        ShellPrefs.setWhaleNo(context, result.serial)
                                        ShellPrefs.setStarLogin(context, name)
                                        ShellPrefs.setStarAt(context, System.currentTimeMillis())
                                        Feedback.done(context)
                                        onGranted(name, result.serial)
                                    }
                                    StarGate.Check.NotStarred -> {
                                        failed = true
                                        message = "这个账号还没给仓库点 Star。点完再来，列表可能要等十几秒刷新。"
                                        Feedback.error(context)
                                    }
                                    StarGate.Check.NoSuchUser -> {
                                        failed = true
                                        message = "没找到这个 GitHub 用户，检查一下拼写。"
                                        Feedback.error(context)
                                    }
                                    StarGate.Check.Unavailable -> {
                                        failed = true
                                        message = "网络不通或 GitHub 限流了，过一会儿再试。"
                                        Feedback.error(context)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        if (checking) {
                            CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (checking) "正在核对…" else "验证并领编号")
                    }
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                "验证只读 GitHub 公开数据；编号与用户名都只存本机",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StepRow(index: Int, title: String, subtitle: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(FishColors.Orange.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$index", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FishColors.Orange)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Icon(
            Icons.Rounded.Star,
            contentDescription = null,
            tint = FishColors.Orange.copy(alpha = 0.5f),
            modifier = Modifier.size(14.dp),
        )
    }
}
