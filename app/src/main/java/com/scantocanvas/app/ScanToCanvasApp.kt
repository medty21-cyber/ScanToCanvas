package com.scantocanvas.app

import android.app.Application
import com.scantocanvas.app.di.AppContainer

class ScanToCanvasApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

fun Application.container(): AppContainer = (this as ScanToCanvasApp).container
