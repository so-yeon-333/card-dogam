package com.team2.carddogam

import android.content.Context
import android.content.Intent

object LoginContract {
    const val EXTRA_FROM_HOME = "com.team2.carddogam.extra.FROM_HOME"

    fun createIntent(context: Context): Intent {
        return Intent(context, LoginActivity::class.java).apply {
            putExtra(EXTRA_FROM_HOME, true)
        }
    }
}
