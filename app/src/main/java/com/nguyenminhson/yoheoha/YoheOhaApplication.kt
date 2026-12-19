package com.nguyenminhson.yoheoha

import android.app.Application
import com.nguyenminhson.yoheoha.di.AppContainer
import com.nguyenminhson.yoheoha.notification.TaskNotificationHelper

class YoheOhaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        TaskNotificationHelper.createNotificationChannels(this)
        container = AppContainer(this)
    }
}
