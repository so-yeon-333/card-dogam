package com.team2.carddogam

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import android.util.Log

class ScanCardTileService : TileService() {

    override fun onClick() {
        super.onClick()

        val intent = Intent(this, AddCardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        val launchAction = Runnable {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) { // API 34+
                val pendingIntent = PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                try {
                    startActivityAndCollapse(pendingIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start activity from QS tile with PendingIntent", e)
                }
            } else {
                @Suppress("DEPRECATION")
                try {
                    startActivityAndCollapse(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start activity from QS tile", e)
                }
            }
        }

        if (isLocked) {
            unlockAndRun(launchAction)
        } else {
            launchAction.run()
        }
    }

    companion object {
        private const val TAG = "ScanCardTileService"
    }
}
