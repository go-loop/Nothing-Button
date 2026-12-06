package com.nothingbutton.app

import android.app.Application

class ButtonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}
