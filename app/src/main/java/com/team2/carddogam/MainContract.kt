package com.team2.carddogam

import android.content.Context
import android.content.Intent

object MainContract {
    const val EXTRA_TAB = "com.team2.carddogam.extra.TAB"
    const val TAB_HOME = "home"
    const val TAB_COLLECTION = "collection"
    const val TAB_PET = "pet"
    const val EXTRA_QUERY = "com.team2.carddogam.extra.QUERY"

    fun createIntent(context: Context, tab: String = TAB_HOME, query: String? = null): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TAB, tab)
            if (!query.isNullOrBlank()) {
                putExtra(EXTRA_QUERY, query)
            }
        }
    }
}
