package com.team2.carddogam

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri

object ReadingContract {
    const val EXTRA_IMAGE_URI = "com.team2.carddogam.extra.PROCESSED_IMAGE_URI"

    fun createIntent(
        context: Context,
        targetActivity: Class<out Activity>,
        imageUri: Uri,
    ): Intent = Intent(context, targetActivity).apply {
        putExtra(EXTRA_IMAGE_URI, imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
