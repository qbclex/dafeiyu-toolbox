package com.dafeiyu.toolsapp.feature.culture.novel

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.dafeiyu.toolsapp.MainActivity

/** 接收网站「一键导入」的 legado:// / yuedu:// 深链，并转交主界面小说工具。 */
class NovelImportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val req = NovelImportBridge.parse(intent)
        if (req == null) {
            finish()
            return
        }
        if (!req.supported) {
            Toast.makeText(this, "大肥鱼工具箱暂不支持导入${req.typeName}", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val src = req.src
        if (src.isNullOrBlank()) {
            Toast.makeText(this, "导入链接缺少 src 参数", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val kind = if (req.typeName == "订阅源") "rss" else "book"
        NovelImportBridge.offer(src, kind)
        val next = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            putExtra("start_route", "Novel")
            putExtra("novel_import_url", src)
            putExtra("novel_import_kind", kind)
        }
        startActivity(next)
        finish()
    }
}