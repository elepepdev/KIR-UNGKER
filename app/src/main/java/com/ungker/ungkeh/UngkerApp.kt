package com.ungker.ungkeh

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

class UngkerApp : Application() {
    // SharedPreferences hanya memegang pendengar secara lemah, jadi harus disimpan di sini
    private val pendengar = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "reading_sessions" || key == "app_language" || key?.startsWith("sholat_") == true) perbaruiWidget(this)
        if (key == "sholat_lat" || key == "sholat_lng" || key == "sholat_city_name") perbaruiJadwal(this)
    }

    // Service, receiver, dan layar kunci bisa hidup tanpa MainActivity
    override fun onCreate() {
        super.onCreate()
        LocaleManager.init(this)
        getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(pendengar)
        // Dipanggil juga saat mulai, bila internet sudah tersambung
        (getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager).registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, kemampuan: NetworkCapabilities) = perbaruiJadwal(this@UngkerApp)
        })
        perbaruiWidget(this) // alarmnya hilang bila aplikasi dihentikan paksa
    }
}
