package com.reolinktv.app

import android.app.Application
import com.reolinktv.app.di.AppContainer

class ReolinkTvApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        container = AppContainer(this)

        super.onCreate()
    }
}
