package com.team2.carddogam

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class NotificationResult {
    SUCCESS,
    DUPLICATE,
    PERMISSION_DENIED,
    NOTIFICATIONS_DISABLED,
    INVALID_INPUT,
    DISPATCH_FAILED
}

class NotificationHelper(private val context: Context) {

    private val notificationManager = NotificationManagerCompat.from(context)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @SuppressLint("MissingPermission")
    suspend fun showTranslationCompletedNotification(
        userId: String?,
        taskId: String?,
        pendingIntent: PendingIntent?
    ): NotificationResult = mutex.withLock {
        if (userId.isNullOrBlank() || taskId.isNullOrBlank() || pendingIntent == null) {
            Log.w(TAG, "Invalid input: userId=$userId, taskId=$taskId, pendingIntent=$pendingIntent")
            return NotificationResult.INVALID_INPUT
        }

        // 1. Check API 33+ runtime permission for POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.w(TAG, "POST_NOTIFICATIONS permission denied")
                return NotificationResult.PERMISSION_DENIED
            }
        }

        // 2. Check if notifications are enabled for the app
        if (!notificationManager.areNotificationsEnabled()) {
            Log.w(TAG, "Notifications are disabled for this app")
            return NotificationResult.NOTIFICATIONS_DISABLED
        }

        // 3. Check if specific notification channel is disabled (Oreo+)
        val channelId = CHANNEL_ID
        val channel = notificationManager.getNotificationChannel(channelId)
        if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
            Log.w(TAG, "Notification channel $channelId is disabled/blocked")
            return NotificationResult.NOTIFICATIONS_DISABLED
        }

        // 4. Check duplicate notification status in SharedPreferences (persistent across app restarts)
        val storageKey = getStorageKey(userId, taskId)
        if (prefs.getBoolean(storageKey, false)) {
            Log.d(TAG, "Duplicate notification attempt blocked for userId=$userId, taskId=$taskId")
            return NotificationResult.DUPLICATE
        }

        // 5. Create channel if needed
        createNotificationChannelIfNeeded()

        // 6. Build and dispatch notification using notify(tag, id)
        val title = context.getString(R.string.notification_title)
        val text = context.getString(R.string.notification_text)
        val smallIcon = android.R.drawable.ic_menu_upload

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notificationId = taskId.hashCode()

        try {
            // Using notify(tag, id) with collision-free storageKey as tag
            notificationManager.notify(storageKey, notificationId, notification)
            // Save persistent dispatch record only after successful dispatch
            prefs.edit().putBoolean(storageKey, true).apply()
            Log.d(TAG, "Successfully dispatched translation notification for userId=$userId, taskId=$taskId (tag=$storageKey)")
            return NotificationResult.SUCCESS
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed to dispatch notification for userId=$userId, taskId=$taskId", e)
            return NotificationResult.DISPATCH_FAILED
        }
    }

    private fun createNotificationChannelIfNeeded() {
        val name = context.getString(R.string.notification_channel_name)
        val descriptionText = context.getString(R.string.notification_channel_description)
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
            description = descriptionText
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.createNotificationChannel(channel)
    }

    suspend fun isNotificationAlreadySent(userId: String, taskId: String): Boolean = mutex.withLock {
        if (userId.isBlank() || taskId.isBlank()) return false
        val storageKey = getStorageKey(userId, taskId)
        return prefs.getBoolean(storageKey, false)
    }

    suspend fun clearNotificationRecord(userId: String, taskId: String) = mutex.withLock {
        if (userId.isBlank() || taskId.isBlank()) return
        val storageKey = getStorageKey(userId, taskId)
        prefs.edit().remove(storageKey).apply()
    }

    private fun getStorageKey(userId: String, taskId: String): String {
        return NotificationHelper.getStorageKey(userId, taskId)
    }

    companion object {
        private const val TAG = "NotificationHelper"
        const val CHANNEL_ID = "translation_completed_channel"
        private const val PREFS_NAME = "card_dogam_notifications"
        private val mutex = Mutex()

        /**
         * Length-prefixed collision-free storage key / notification tag generator.
         * Guarantees that combinations like (user="user_a", task="task") and (user="user", task="a_task")
         * produce distinct keys ("u_6_user_a_t_4_task" vs "u_4_user_t_6_a_task").
         */
        fun getStorageKey(userId: String, taskId: String): String {
            return "u_${userId.length}_${userId}_t_${taskId.length}_${taskId}"
        }

        fun getPendingReviewUriString(userId: String, pendingId: String): String {
            val encodedUser = java.net.URLEncoder.encode(userId, "UTF-8").replace("+", "%20")
            val encodedTask = java.net.URLEncoder.encode(pendingId, "UTF-8").replace("+", "%20")
            return "carddogam://pending/$encodedUser/$encodedTask"
        }

        fun createPendingReviewUri(userId: String, pendingId: String): android.net.Uri {
            return android.net.Uri.parse(getPendingReviewUriString(userId, pendingId))
        }
    }
}
