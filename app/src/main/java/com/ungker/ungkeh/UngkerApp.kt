package com.ungker.ungkeh

import android.app.Application

class UngkerApp : Application() {
    // Service, receiver, dan layar kunci bisa hidup tanpa MainActivity
    override fun onCreate() {
        super.onCreate()
        LocaleManager.init(this)
    }
}
