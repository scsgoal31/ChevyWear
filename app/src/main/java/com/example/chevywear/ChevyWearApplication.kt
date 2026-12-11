package com.example.chevywear

import android.app.Application
import com.example.chevywear.di.AppContainer

class ChevyWearApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
