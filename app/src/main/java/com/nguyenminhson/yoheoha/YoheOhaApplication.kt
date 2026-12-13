package com.nguyenminhson.yoheoha

import android.app.Application
import com.nguyenminhson.yoheoha.di.AppContainer

class YoheOhaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
