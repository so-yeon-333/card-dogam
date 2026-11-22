package com.team2.carddogam

import android.content.Context
import android.content.Intent

object CardDetailContract {
    const val EXTRA_CARD_ID = "com.team2.carddogam.extra.CARD_DETAIL_CARD_ID"

    fun createIntent(context: Context, cardId: String): Intent {
        return Intent(context, CardDetailActivity::class.java).apply {
            putExtra(EXTRA_CARD_ID, cardId)
        }
    }
}
