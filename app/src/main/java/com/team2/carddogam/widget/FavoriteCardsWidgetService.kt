package com.team2.carddogam.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.team2.carddogam.CardDetailContract
import com.team2.carddogam.R
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.data.SavedCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

// Gives the widget's grid one view per favourite card (newest 4 only).
class FavoriteCardsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return FavoriteCardsFactory(applicationContext)
    }
}

private class FavoriteCardsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private val repository = CardRepository(context)
    private var cards: List<SavedCard> = emptyList()

    override fun onCreate() = Unit

    // Android calls this on a background thread, so waiting here is allowed.
    override fun onDataSetChanged() {
        cards = runBlocking { loadFavoriteCards() }
    }

    private suspend fun loadFavoriteCards(): List<SavedCard> {
        return try {
            withTimeoutOrNull(LOAD_TIMEOUT_MS) {
                withContext(Dispatchers.IO) { repository.getFavoriteCards("pokemon").take(MAX_CARDS) }
            } ?: cards // On timeout keep showing the old list.
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed to load favourite cards", e)
            cards
        }
    }

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_favorite_card_item)
        val card = cards.getOrNull(position) ?: return views

        val displayName = card.nameEn?.takeIf { it.isNotBlank() } ?: card.nameKo ?: ""
        // No text on the widget, so the name is read out by TalkBack instead.
        views.setContentDescription(R.id.widgetCardImage, displayName)

        val bitmap = loadSmallBitmap(card.imagePath)
        if (bitmap != null) {
            views.setImageViewBitmap(R.id.widgetCardImage, bitmap)
        }

        // Added to the template intent from FavoriteCardsWidget: opens this card.
        val fillInIntent = Intent().putExtra(CardDetailContract.EXTRA_CARD_ID, card.id)
        views.setOnClickFillInIntent(R.id.widgetCardItem, fillInIntent)
        return views
    }

    // Widgets have a small memory limit, so the image is scaled down while decoding.
    private fun loadSmallBitmap(imagePath: String): Bitmap? {
        if (imagePath.isBlank() || !File(imagePath).exists()) {
            return null
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(imagePath, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = WidgetImageSize.sampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_SIZE_PX)
        }
        return BitmapFactory.decodeFile(imagePath, options)
    }

    override fun getCount(): Int = cards.size

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = false

    override fun onDestroy() {
        cards = emptyList()
    }

    companion object {
        private const val TAG = "FavoriteCardsWidget"
        private const val LOAD_TIMEOUT_MS = 10_000L
        private const val MAX_IMAGE_SIZE_PX = 300
        private const val MAX_CARDS = 4
    }
}
