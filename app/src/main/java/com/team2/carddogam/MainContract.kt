package com.team2.carddogam

import android.content.Context
import android.content.Intent

object MainContract {
    const val EXTRA_TAB = "com.team2.carddogam.extra.TAB"
    const val TAB_HOME = "home"
    const val TAB_COLLECTION = "collection"
    const val TAB_PET = "pet"
    const val EXTRA_QUERY = "com.team2.carddogam.extra.QUERY"
    const val EXTRA_SCREEN = "com.team2.carddogam.extra.SCREEN"
    const val SCREEN_ADD_CARD = "add_card"
    const val SCREEN_CARD_DETAIL = "card_detail"
    const val SCREEN_PENDING_REVIEW = "pending_review"
    const val EXTRA_PENDING_ID = "com.team2.carddogam.extra.PENDING_ID"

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
