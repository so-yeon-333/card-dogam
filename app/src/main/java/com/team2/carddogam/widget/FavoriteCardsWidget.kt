package com.team2.carddogam.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.team2.carddogam.R
import com.team2.carddogam.ReviewActivity

// Home screen widget that shows the user's favourite cards in a swipeable stack.
class FavoriteCardsWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_favorite_cards)

        // The stack gets its cards from FavoriteCardsWidgetService.
        val serviceIntent = Intent(context, FavoriteCardsWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            // A unique data Uri so every widget gets its own list.
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        @Suppress("DEPRECATION")
        views.setRemoteAdapter(R.id.widgetStack, serviceIntent)
        views.setEmptyView(R.id.widgetStack, R.id.widgetEmpty)

        val emptyText = if (Firebase.auth.currentUser == null) {
            R.string.widget_signed_out
        } else {
            R.string.widget_no_favorites
        }
        views.setTextViewText(R.id.widgetEmpty, context.getString(emptyText))

        // Tapping a card opens it in Review. Each item adds its card id
        // (ReviewContract.EXTRA_CARD_ID) as a fill-in intent.
        val openCardIntent = Intent(context, ReviewActivity::class.java)
        val openCardPendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            openCardIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        views.setPendingIntentTemplate(R.id.widgetStack, openCardPendingIntent)

        // Tapping the empty message opens the app.
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launchIntent ->
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetEmpty, openAppPendingIntent)
        }

        manager.updateAppWidget(appWidgetId, views)
    }

    companion object {
        // Call after favourites change so every widget reloads its cards.
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FavoriteCardsWidget::class.java)
            val appWidgetIds = manager.getAppWidgetIds(component)
            if (appWidgetIds.isEmpty()) {
                return
            }
            // Redraw the widget (empty text may change after sign-in / sign-out) and reload the list.
            val updateIntent = Intent(context, FavoriteCardsWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
            }
            context.sendBroadcast(updateIntent)
            @Suppress("DEPRECATION")
            manager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widgetStack)
        }
    }
}
