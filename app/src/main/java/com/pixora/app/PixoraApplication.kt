package com.pixora.app

import android.app.Application

class PixoraApplication : Application() {
    lateinit var appContainer: PixoraAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = PixoraAppContainer(this)
    }

    override fun onTerminate() {
        if (::appContainer.isInitialized) {
            appContainer.soundEffectManager.release()
        }
        super.onTerminate()
    }
}
