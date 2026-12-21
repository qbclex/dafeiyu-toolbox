package io.legado.app.ui.association

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

/** 外链确认 Activity 精简兼容层：直接用系统浏览器打开链接。 */
class OpenUrlConfirmActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent?.getStringExtra("uri")
        if (!uri.isNullOrBlank()) {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(uri)))
            }.onFailure {
                Toast.makeText(this, "无法打开链接", Toast.LENGTH_SHORT).show()
            }
        }
        finish()
    }
}
