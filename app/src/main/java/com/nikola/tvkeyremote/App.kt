package com.nikola.tvkeyremote

import android.app.Application
import com.nikola.tvkeyremote.data.MappingRepository

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        MappingRepository.init(this)
    }
}
