package com.racerush.app

import android.app.Application
import com.racerush.app.core.di.AppContainer
import com.racerush.app.core.notifications.SystemNotifier

/** Clase Application: punto de arranque donde se crea el contenedor de dependencias. */
class RaceRushApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        SystemNotifier.createChannel(this)
        container = AppContainer(this)
    }
}
