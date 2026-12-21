package com.dafeiyu.toolsapp

import android.app.Application
import android.content.Context

class DaFeiYuApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = this
    }

    companion object {
        @Volatile
        lateinit var appContext: Context
            private set
    }
}
