package com.dyno.navi_noti

import android.app.Application
import android.content.Context
import com.dyno.navi_noti.di.AppContainer

/// Application giữ AppContainer: mọi thành phần (Activity, Service, Receiver) dùng chung một bộ instance
class NaviNotiApp : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.syncAppLanguageFromSystem()
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as NaviNotiApp).container
