package com.team2.carddogam

import android.app.Application
import com.team2.carddogam.data.TranslationRecovery

class CardDogamApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCheckSetup.install()
        TranslationRecovery.reader = GeminiPendingReader
    }
}
