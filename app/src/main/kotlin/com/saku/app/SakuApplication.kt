package com.saku.app

import android.app.Application
import com.saku.app.data.DefaultDataRepository

class SakuApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        DefaultDataRepository.initialize(this)
    }
}
