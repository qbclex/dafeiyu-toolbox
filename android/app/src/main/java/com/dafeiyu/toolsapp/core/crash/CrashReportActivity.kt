package com.dafeiyu.toolsapp.core.crash

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class CrashReportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent?.getStringExtra("log").orEmpty()
        setContentView(TextView(this).apply {
            this.text = text
            textSize = 12f
        })
    }
}
