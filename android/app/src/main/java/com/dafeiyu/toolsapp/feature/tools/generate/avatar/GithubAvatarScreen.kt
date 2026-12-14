package com.dafeiyu.toolsapp.feature.tools.generate.avatar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dafeiyu.toolsapp.feature.text.toast
import com.dafeiyu.toolsapp.feature.tools.generate.GenPixels
import com.dafeiyu.toolsapp.feature.tools.generate.GenPreview
import com.dafeiyu.toolsapp.feature.tools.generate.GenScaffold
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenImage
import com.dafeiyu.toolsapp.feature.tools.generate.saveGenSvg
import kotlin.random.Random

/** Github 头像生成 —— `zfd`。 */
@Composable
fun GithubAvatarScreen() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("dafeiyu") }
    var monster by remember { mutableStateOf(false) }
    var transparent by remember { mutableStateOf(false) }
    var corner by remember { mutableStateOf(0.18f) }
    var size by remember { mutableStateOf(512f) }
    var salt by remember { mutableStateOf(0) }

    val seed = remember(text, salt) { GenPixels.hashSeed(text.ifBlank { "dafeiyu" }) + salt }
    val image = remember(seed, monster, transparent, corner, size) {
        if (text.isBlank()) null
        else AvatarKit.render(seed, size.toInt(), corner, transparent, monster)
    }
    val name = remember(text, salt) { "avatar_${text.ifBlank { "dafeiyu" }}_${salt}.png" }

    GenScaffold(AvatarKit.TITLE) {
        GenPreview(image, Modifier.fillMaxWidth().padding(vertical = 8.dp), contentDescription = "头像预览")
        if (image == null) Text(AvatarKit.EMPTY)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(24) },
            label = { Text("文字种子") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { salt = Random.nextInt(100000) }) { Text(AvatarKit.RANDOM) }
            FilterChip(selected = !monster, onClick = { monster = false }, label = { Text(AvatarKit.IDENTICON) })
            FilterChip(selected = monster, onClick = { monster = true }, label = { Text(AvatarKit.MONSTER) })
        }
        Text(if (monster) AvatarKit.MONSTER_NOTE + "文字" else AvatarKit.NOTE + text, style = MaterialTheme.typography.labelSmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(AvatarKit.TRANSPARENT, style = MaterialTheme.typography.bodySmall)
            Switch(checked = transparent, onCheckedChange = { transparent = it })
        }
        if (!transparent) Text(AvatarKit.OPAQUE_NOTE, style = MaterialTheme.typography.labelSmall)
        Text("${AvatarKit.CORNER}：${"%.2f".format(corner)}", style = MaterialTheme.typography.bodySmall)
        Slider(value = corner, onValueChange = { corner = it }, valueRange = 0f..0.5f)
        Text("输出尺寸：${size.toInt()} px", style = MaterialTheme.typography.bodySmall)
        Slider(value = size, onValueChange = { size = it }, valueRange = 128f..1024f, steps = 6)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val img = image ?: return@Button
                    toast(context, if (saveGenImage(context, img, name)) "已导出 PNG" else "导出失败")
                },
                enabled = image != null,
                modifier = Modifier.weight(1f),
            ) { Text(AvatarKit.PNG) }
            Button(
                onClick = {
                    val svg = AvatarKit.svg(seed, size.toInt(), corner)
                    toast(context, if (saveGenSvg(context, name.replace(".png", ".svg"), svg)) "已导出 SVG" else "导出失败")
                },
                enabled = image != null,
                modifier = Modifier.weight(1f),
            ) { Text(AvatarKit.SVG) }
        }
    }
}
