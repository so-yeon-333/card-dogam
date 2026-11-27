package com.team2.carddogam.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.util.Log

// Starts the card sync and the pending translation retry when the app is opened
// and when the internet comes back while it is open.
// MainActivity calls start() in onStart and stop() in onStop, so nothing runs in the background.
object AppOnlineTriggers {
    private const val TAG = "AppOnlineTriggers"

    private var callback: ConnectivityManager.NetworkCallback? = null

    fun start(context: Context) {
        if (callback != null) return
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return

        // onAvailable is also called right away when the phone is already online,
        // so this covers "app opened" as well as "connection came back".
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                CardSync.requestSync(appContext)
                TranslationRecovery.requestRun(appContext)
            }
        }
        try {
            manager.registerDefaultNetworkCallback(networkCallback)
            callback = networkCallback
        } catch (e: RuntimeException) {
            Log.e(TAG, "Failed to watch the network", e)
        }
    }

    fun stop(context: Context) {
        val networkCallback = callback ?: return
        callback = null
        val manager = context.applicationContext.getSystemService(ConnectivityManager::class.java) ?: return
        try {
            manager.unregisterNetworkCallback(networkCallback)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Network callback was not registered", e)
        }
    }
}
