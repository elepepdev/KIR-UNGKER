package com.ungker.ungkeh

import android.app.Application
import android.content.Context
import android.content.SharedPreferences

class UngkerApp : Application() {
    // SharedPreferences hanya memegang pendengar secara lemah, jadi harus disimpan di sini
    private val pendengar = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "reading_sessions" || key == "app_language" || key?.startsWith("sholat_") == true) perbaruiWidget(this)
    }

    // Service, receiver, dan layar kunci bisa hidup tanpa MainActivity
    override fun onCreate() {
        super.onCreate()
        LocaleManager.init(this)
        getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(pendengar)
        perbaruiWidget(this) // alarmnya hilang bila aplikasi dihentikan paksa
    }
}
