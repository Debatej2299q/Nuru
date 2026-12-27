package com.nuru.app

import android.app.Application
import com.nuru.app.core.AppContainer
import com.nuru.app.core.DefaultAppContainer

class NuruApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
