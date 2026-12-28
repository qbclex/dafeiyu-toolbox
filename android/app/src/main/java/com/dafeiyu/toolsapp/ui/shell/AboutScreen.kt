package com.dafeiyu.toolsapp.ui.shell

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.toolsapp.navigation.FeatureCatalog

private const val REPO_URL = "https://github.com/qbclex/dafeiyu-toolbox"

/**
 * 关于页：版本信息、鲸鱼娘形象署名、开源参考与使用声明统一收在这里，
 * 设置首页底部不再堆大段版权文字。
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val versionName = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    }
    val groupCount = remember {
        FeatureCatalog.groups.count { group -> FeatureCatalog.entries.any { it.group == group } }
    }

    SettingsPage(
        title = "关于大肥鱼工具箱",
        subtitle = "版本信息、形象署名与使用声明",
        onBack = onBack,
    ) {
        SettingsGroup {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedWhaleGirlFace(size = 64.dp, corner = 20.dp, bubbles = false)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("大肥鱼工具箱", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "量大管饱 · 一站式摸鱼工具集",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "v$versionName · ${FeatureCatalog.entries.size} 个工具 · $groupCount 个分类",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SettingsGroupTitle("素材与形象")
        SettingsGroup {
            AboutTextBlock(
                title = "鲸鱼娘形象",
                body = "上善无形「溟月」· 二创 ZipZipPipe · 修复 QYQCAMIAO，以 CC BY-NC-SA 4.0 授权使用。",
            )
            SettingsDivider()
            AboutTextBlock(
                title = "开源参考",
                body = "主题配色、功能图标样式与全局背景纹理参考开源项目 dsh-Go 的同类设置；界面风格里的液态玻璃参考了社区 AndroidLiquidGlass / Haze 的玻璃层次做法。其余第三方依赖与随包资源的许可证见「开源许可」。",
            )
        }

        SettingsGroupTitle("使用声明")
        SettingsGroup {
            AboutTextBlock(
                title = "仅供学习与个人使用",
                body = "本应用不用于任何商业用途。工具数据来自公开接口，请遵守各平台的服务条款；内容版权归原作者与平台所有。",
            )
        }

        SettingsGroupTitle("项目")
        SettingsGroup {
            SettingsRow(
                icon = Icons.Rounded.Code,
                tint = FishColors.Blue,
                title = "GitHub 仓库",
                subtitle = "qbclex/dafeiyu-toolbox · 点击复制仓库地址",
                trailingText = "复制",
                onClick = {
                    Feedback.tap(context)
                    clipboard.setText(AnnotatedString(REPO_URL))
                    Toast.makeText(context, "已复制仓库地址", Toast.LENGTH_SHORT).show()
                },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Favorite,
                tint = FishColors.Red,
                title = "遇到问题？",
                subtitle = "帮助中心有常见问题；也可以在官群里反馈",
                onClick = onBack,
            )
        }

        Spacer(Modifier.height(14.dp))
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().padding(bottom = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "大肥鱼出品 · 摸鱼也要讲基本法",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AboutTextBlock(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(3.dp))
        Text(
            body,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}