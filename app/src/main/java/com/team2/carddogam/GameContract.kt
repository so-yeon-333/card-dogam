package com.team2.carddogam

import android.content.Context
import android.content.Intent

object GameContract {
    const val EXTRA_GAME_ID = "com.team2.carddogam.EXTRA_GAME_ID"
    const val EXTRA_QUERY = "com.team2.carddogam.EXTRA_QUERY"

    fun createIntent(context: Context, gameId: String = "pokemon", query: String? = null): Intent {
        return Intent(context, GameActivity::class.java).apply {
            putExtra(EXTRA_GAME_ID, gameId)
            if (!query.isNullOrBlank()) {
                putExtra(EXTRA_QUERY, query)
            }
        }
    }
}
