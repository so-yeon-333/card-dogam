package com.team2.carddogam

import android.content.Context
import android.content.Intent
import android.net.Uri

object ReviewContract {
    const val EXTRA_IMAGE_URI = "com.team2.carddogam.extra.REVIEW_IMAGE_URI"
    const val EXTRA_CATEGORY = "com.team2.carddogam.extra.REVIEW_CATEGORY"
    const val EXTRA_RAW_JSON = "com.team2.carddogam.extra.REVIEW_RAW_JSON"
    const val EXTRA_CARD_ID = "com.team2.carddogam.extra.REVIEW_CARD_ID"

    fun createIntent(
        context: Context,
        imageUri: Uri,
        category: String,
        rawJson: String
    ): Intent = Intent(context, ReviewActivity::class.java).apply {
        putExtra(EXTRA_IMAGE_URI, imageUri)
        putExtra(EXTRA_CATEGORY, category)
        putExtra(EXTRA_RAW_JSON, rawJson)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    // Opens an already saved card. Review loads it with CardRepository.getCard(cardId).
    fun createIntentForSaved(context: Context, cardId: String): Intent =
        Intent(context, ReviewActivity::class.java).apply {
            putExtra(EXTRA_CARD_ID, cardId)
        }
}
