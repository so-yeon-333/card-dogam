package com.team2.carddogam

import android.app.Application

class CardDogamApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCheckSetup.install()
    }
}
